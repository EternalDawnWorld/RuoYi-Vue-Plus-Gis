import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import shp from 'shpjs'
import { iter as iterateZipEntries } from 'but-unzip'
import Feature from 'ol/Feature'
import GeoJSON from 'ol/format/GeoJSON'
import WKT from 'ol/format/WKT'
import GeometryCollection from 'ol/geom/GeometryCollection'
import MultiLineString from 'ol/geom/MultiLineString'
import MultiPoint from 'ol/geom/MultiPoint'
import MultiPolygon from 'ol/geom/MultiPolygon'
import VectorLayer from 'ol/layer/Vector'
import VectorSource from 'ol/source/Vector'
import { Circle as CircleStyle, Fill, Stroke, Style } from 'ol/style'
import { isEmpty } from 'ol/extent'
import { addPlanning, getPlanning } from '@/api/gis/planning'

const geoJsonFormat = new GeoJSON()
const wktFormat = new WKT()
const planningStroke = new Stroke({
  color: '#00d4ff',
  width: 2
})
const planningFill = new Fill({
  color: 'rgba(0, 212, 255, 0.18)'
})
const planningPointStyle = new CircleStyle({
  radius: 5,
  fill: new Fill({
    color: '#ffcc33'
  }),
  stroke: new Stroke({
    color: '#ffffff',
    width: 2
  })
})

function planningLayerStyle(feature) {
  const geometry = feature.getGeometry()
  const geometryType = geometry && geometry.getType()

  return new Style({
    image: geometryType === 'Point' || geometryType === 'MultiPoint' ? planningPointStyle : undefined,
    stroke: geometryType !== 'Point' && geometryType !== 'MultiPoint' ? planningStroke : undefined,
    fill: geometryType === 'Polygon' || geometryType === 'MultiPolygon' ? planningFill : undefined
  })
}

function isZipFile(file) {
  return file && /\.zip$/i.test(file.name)
}

class PlanningZipValidationError extends Error {}

function validateShapefileZip(buffer) {
  const bytes = new Uint8Array(buffer)
  const isZipSignature = bytes.length >= 4 && bytes[0] === 0x50 && bytes[1] === 0x4b

  if (!isZipSignature) {
    throw new PlanningZipValidationError('文件内容不是有效的 ZIP 压缩包')
  }

  let entries = []
  try {
    entries = Array.from(iterateZipEntries(bytes))
  } catch (error) {
    throw new PlanningZipValidationError('ZIP 压缩包已损坏或格式不受支持')
  }

  const shapefileGroups = new Map()
  entries.forEach((entry) => {
    const entryName = String(entry.filename || entry.name || '').replace(/\\/g, '/')
    const lowerName = entryName.toLowerCase()

    if (!entryName || entryName.endsWith('/') || lowerName.includes('__macosx')) {
      return
    }

    const extensionIndex = lowerName.lastIndexOf('.')
    if (extensionIndex < 0) {
      return
    }

    const extension = lowerName.slice(extensionIndex + 1)
    if (!['shp', 'dbf'].includes(extension)) {
      return
    }

    const baseName = lowerName.slice(0, extensionIndex)
    const extensions = shapefileGroups.get(baseName) || new Set()
    extensions.add(extension)
    shapefileGroups.set(baseName, extensions)
  })

  const groups = Array.from(shapefileGroups.values())
  const shpGroups = groups.filter((extensions) => extensions.has('shp'))

  if (!shpGroups.length) {
    throw new PlanningZipValidationError('ZIP 压缩包内未找到 .shp 文件')
  }

  if (shpGroups.some((extensions) => !extensions.has('dbf'))) {
    throw new PlanningZipValidationError('ZIP 压缩包内缺少与 .shp 同名的 .dbf 文件')
  }
}

function normalizeGeoJsonList(result) {
  return Array.isArray(result) ? result : [result]
}

/**
 * 上传后端时保留的坐标小数位，7 位约 1cm 精度，可显著压缩 WKT 体积
 */
const COORDINATE_DECIMALS = 7

const MULTI_GEOMETRY_RULES = [
  { single: 'Polygon', multi: 'MultiPolygon', create: (coordinates) => new MultiPolygon(coordinates) },
  { single: 'LineString', multi: 'MultiLineString', create: (coordinates) => new MultiLineString(coordinates) },
  { single: 'Point', multi: 'MultiPoint', create: (coordinates) => new MultiPoint(coordinates) }
]

/**
 * 把多个要素的几何合并成一个几何：同类型合并为 Multi*，混合类型退化为 GeometryCollection
 */
function mergeGeometries(geometries) {
  if (geometries.length === 1) {
    return geometries[0]
  }

  const types = geometries.map((geometry) => geometry.getType())
  const rule = MULTI_GEOMETRY_RULES.find(({ single, multi }) => types.every((type) => type === single || type === multi))

  if (!rule) {
    return new GeometryCollection(geometries)
  }

  const coordinates = []
  geometries.forEach((geometry) => {
    if (geometry.getType() === rule.single) {
      coordinates.push(geometry.getCoordinates())
    } else {
      coordinates.push(...geometry.getCoordinates())
    }
  })
  return rule.create(coordinates)
}

/**
 * 只保留 XY：PostGIS 的 geometry(Geometry, 4326) 列不接受带 Z 值的几何，
 * 而 PolygonZ / PointZ 类型的 SHP 解析后会带上第三维
 */
function dropZ(coordinates) {
  if (!Array.isArray(coordinates)) {
    return coordinates
  }
  if (typeof coordinates[0] === 'number') {
    return coordinates.slice(0, 2)
  }
  return coordinates.map(dropZ)
}

/**
 * 就地把几何降为二维，同时保证合并成 Multi* 时各要素的坐标维度一致
 */
function toXY(geometry) {
  if (typeof geometry.getLayout !== 'function' || geometry.getLayout() === 'XY') {
    return geometry
  }
  geometry.setCoordinates(dropZ(geometry.getCoordinates()), 'XY')
  return geometry
}

/**
 * mergeGeometries 的逆操作：把合并后的几何拆回单个要素，便于统计要素数量
 */
function splitGeometry(geometry) {
  switch (geometry.getType()) {
    case 'GeometryCollection':
      return geometry.getGeometries().flatMap(splitGeometry)
    case 'MultiPolygon':
      return geometry.getPolygons()
    case 'MultiLineString':
      return geometry.getLineStrings()
    case 'MultiPoint':
      return geometry.getPoints()
    default:
      return [geometry]
  }
}

/**
 * 后端以 EWKT（SRID=4326;...）返回几何，OpenLayers 的 WKT 解析器不认 SRID 前缀
 */
function stripSrid(ewkt) {
  return String(ewkt).replace(/^\s*SRID\s*=\s*\d+\s*;\s*/i, '')
}

export function useComputeCenterPlanning({ getMap }) {
  const planningFileName = ref('')
  const planningLoading = ref(false)
  const planningSubmitting = ref(false)
  const planningFeatureCount = ref(0)
  const planningMessage = ref('')

  let planningLayer = null
  let planningSource = null

  function createPlanningLayer() {
    planningSource = new VectorSource()
    planningLayer = new VectorLayer({
      source: planningSource,
      style: planningLayerStyle,
      zIndex: 20
    })
    planningLayer.set('layerName', '算力中心规划')
    return planningLayer
  }

  function ensurePlanningLayer() {
    const map = getMap()

    if (!map) {
      return null
    }

    if (!planningLayer) {
      map.addLayer(createPlanningLayer())
    } else if (!map.getLayers().getArray().includes(planningLayer)) {
      map.addLayer(planningLayer)
    }

    return planningLayer
  }

  function clearPlanningLayer() {
    if (planningSource) {
      planningSource.clear()
    }

    planningFileName.value = ''
    planningFeatureCount.value = 0
    planningMessage.value = ''
  }

  function fitPlanningLayer() {
    const map = getMap()

    if (!map || !planningSource) {
      return
    }

    const extent = planningSource.getExtent()
    if (isEmpty(extent)) {
      return
    }

    map.getView().fit(extent, {
      padding: [72, 72, 72, 320],
      maxZoom: 16,
      duration: 300
    })
  }

  function locatePlanningLayer() {
    if (!planningSource || !planningSource.getFeatures().length) {
      ElMessage.warning('请先上传有效的 Shapefile ZIP 压缩包')
      return
    }

    fitPlanningLayer()
  }

  async function uploadPlanningZip(file) {
    if (!isZipFile(file)) {
      ElMessage.warning('只能上传 .zip 压缩文件')
      return
    }

    const layer = ensurePlanningLayer()
    if (!layer) {
      ElMessage.warning('地图尚未初始化')
      return
    }

    planningLoading.value = true
    planningMessage.value = ''

    try {
      const buffer = await file.arrayBuffer()
      validateShapefileZip(buffer)
      const result = await shp(buffer)
      const geoJsonList = normalizeGeoJsonList(result)
      const viewProjection = getMap().getView().getProjection()
      const features = geoJsonList.flatMap((geoJson) => {
        const sourceName = geoJson.fileName || file.name.replace(/\.zip$/i, '')
        const parsedFeatures = geoJsonFormat.readFeatures(geoJson, {
          dataProjection: 'EPSG:4326',
          featureProjection: viewProjection
        })
        parsedFeatures.forEach((feature) => {
          feature.set('sourceFileName', sourceName)
        })
        return parsedFeatures
      })

      if (!features.length) {
        throw new PlanningZipValidationError('SHP 文件中未解析到空间要素')
      }

      planningSource.clear()
      planningSource.addFeatures(features)
      planningFileName.value = file.name
      planningFeatureCount.value = features.length
      planningMessage.value = '已加载'
      fitPlanningLayer()
    } catch (error) {
      const errorMessage = error instanceof PlanningZipValidationError
        ? error.message
        : 'Shapefile 解析失败，请检查压缩包内容和坐标系文件'
      planningMessage.value = errorMessage

      if (error instanceof PlanningZipValidationError) {
        ElMessage.warning(errorMessage)
      } else {
        ElMessage.error(errorMessage)
      }
    } finally {
      planningLoading.value = false
    }
  }

  /**
   * 把当前图层里的所有要素合并成一段 EPSG:4326 的 WKT 字符串，用于提交后端分析
   */
  function buildPlanningWkt() {
    const map = getMap()

    if (!map || !planningSource) {
      return ''
    }

    const geometries = planningSource
      .getFeatures()
      .map((feature) => feature.getGeometry())
      .filter(Boolean)
      .map((geometry) => toXY(geometry.clone()))

    if (!geometries.length) {
      return ''
    }

    // 借道 GeoJSON 完成「视图坐标系 -> EPSG:4326」转换并压缩坐标精度，再输出 WKT
    const geoJson = geoJsonFormat.writeGeometryObject(mergeGeometries(geometries), {
      dataProjection: 'EPSG:4326',
      featureProjection: map.getView().getProjection(),
      decimals: COORDINATE_DECIMALS
    })

    return wktFormat.writeGeometry(geoJsonFormat.readGeometry(geoJson))
  }

  async function createPlanningTask() {
    if (!planningSource || !planningSource.getFeatures().length) {
      ElMessage.warning('请先上传有效的 Shapefile ZIP 压缩包')
      return
    }

    let taskName = ''
    try {
      const { value } = await ElMessageBox.prompt('请输入分析任务名称', '创建分析任务', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputPlaceholder: '请输入分析任务名称',
        inputValue: planningFileName.value.replace(/\.zip$/i, ''),
        inputValidator: (input) => {
          const trimmed = (input || '').trim()
          if (!trimmed) {
            return '任务名称不能为空'
          }
          if (trimmed.length > 100) {
            return '任务名称不能超过100个字符'
          }
          return true
        }
      })
      taskName = value.trim()
    } catch (error) {
      // 用户取消输入
      return
    }

    const geom = buildPlanningWkt()
    if (!geom) {
      ElMessage.warning('未获取到有效的空间信息')
      return
    }

    planningSubmitting.value = true
    try {
      await addPlanning({
        taskName,
        geom,
        fileName: planningFileName.value
      })
      planningMessage.value = `分析任务「${taskName}」创建成功，分析结果请在“算力中心规划”菜单查看`
      ElMessage.success('创建成功')
    } catch (error) {
      planningMessage.value = '分析任务创建失败'
    } finally {
      planningSubmitting.value = false
    }
  }

  function cleanupComputeCenterPlanning() {
    const map = getMap()

    if (map && planningLayer) {
      map.removeLayer(planningLayer)
    }

    planningLayer = null
    planningSource = null
  }

  /**
   * 把已保存的规划任务范围渲染到地图并定位过去，供任务列表页跳转使用
   */
  async function locatePlanningTask(planningId) {
    const layer = ensurePlanningLayer()

    if (!layer) {
      ElMessage.warning('地图尚未初始化')
      return
    }

    planningLoading.value = true
    planningMessage.value = ''

    try {
      const { data } = await getPlanning(planningId)

      if (!data || !data.geom) {
        ElMessage.warning('该任务没有空间信息')
        return
      }

      const sourceName = data.fileName || data.taskName
      const geometry = wktFormat.readGeometry(stripSrid(data.geom), {
        dataProjection: 'EPSG:4326',
        featureProjection: getMap().getView().getProjection()
      })
      const features = splitGeometry(geometry).map((part) => {
        const feature = new Feature(part)
        feature.set('sourceFileName', sourceName)
        return feature
      })

      planningSource.clear()
      planningSource.addFeatures(features)
      planningFileName.value = sourceName
      planningFeatureCount.value = features.length
      planningMessage.value = `已定位任务「${data.taskName}」`
      fitPlanningLayer()
    } catch (error) {
      // 接口异常已由 request 拦截器提示，这里只保留面板上的状态
      console.error('规划范围定位失败', error)
      planningMessage.value = '规划范围定位失败'
    } finally {
      planningLoading.value = false
    }
  }

  return {
    planningFileName,
    planningLoading,
    planningSubmitting,
    planningFeatureCount,
    planningMessage,
    createPlanningLayer,
    uploadPlanningZip,
    locatePlanningLayer,
    locatePlanningTask,
    createPlanningTask,
    clearPlanningLayer,
    cleanupComputeCenterPlanning
  }
}
