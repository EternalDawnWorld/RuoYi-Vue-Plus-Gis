import { ref } from 'vue'
import Feature from 'ol/Feature'
import Draw from 'ol/interaction/Draw'
import VectorLayer from 'ol/layer/Vector'
import Point from 'ol/geom/Point'
import VectorSource from 'ol/source/Vector'
import { fromLonLat } from 'ol/proj'
import { getArea, getLength } from 'ol/sphere'
import { Circle as CircleStyle, Fill, Stroke, Style, Text } from 'ol/style'

const plotTypeOptions = [
  {
    label: '标点',
    value: 'Point'
  },
  {
    label: '标线',
    value: 'LineString'
  },
  {
    label: '标面',
    value: 'Polygon'
  }
]

const toolStroke = new Stroke({
  color: '#ffcc33',
  width: 3
})
const toolFill = new Fill({
  color: 'rgba(255, 204, 51, 0.2)'
})
const toolPointStyle = new CircleStyle({
  radius: 6,
  fill: new Fill({
    color: '#ff4d4f'
  }),
  stroke: new Stroke({
    color: '#ffffff',
    width: 2
  })
})
const toolTextFill = new Fill({
  color: '#ffffff'
})
const toolTextStroke = new Stroke({
  color: '#111111',
  width: 3
})

function getPlotTypeLabel(type) {
  const option = plotTypeOptions.find((item) => item.value === type)
  return option ? option.label : '标绘'
}

function formatLength(geometry) {
  const length = getLength(geometry, {
    projection: 'EPSG:3857'
  })

  return length > 1000 ? `${(length / 1000).toFixed(2)} km` : `${length.toFixed(2)} m`
}

function formatArea(geometry) {
  const area = getArea(geometry, {
    projection: 'EPSG:3857'
  })

  return area > 1000000 ? `${(area / 1000000).toFixed(2)} km²` : `${area.toFixed(2)} m²`
}

function getLabelGeometry(geometry) {
  const geometryType = geometry.getType()

  if (geometryType === 'Polygon') {
    return geometry.getInteriorPoint()
  }

  if (geometryType === 'LineString') {
    return new Point(geometry.getLastCoordinate())
  }

  return geometry
}

function toolLayerStyle(feature) {
  const geometry = feature.getGeometry()
  const geometryType = geometry.getType()
  const styles = [
    new Style({
      image: geometryType === 'Point' ? toolPointStyle : undefined,
      stroke: geometryType !== 'Point' ? toolStroke : undefined,
      fill: geometryType === 'Polygon' ? toolFill : undefined
    })
  ]
  const label = feature.get('toolLabel')

  if (label) {
    styles.push(new Style({
      geometry: getLabelGeometry(geometry),
      text: new Text({
        text: label,
        offsetY: geometryType === 'Polygon' ? 0 : -16,
        font: '12px sans-serif',
        fill: toolTextFill,
        stroke: toolTextStroke
      })
    }))
  }

  return styles
}

export function useMapTools({ getMap, updateCoordinate }) {
  const locateLongitude = ref('114.0579')
  const locateLatitude = ref('22.5431')
  const activeTool = ref('')
  const plotType = ref('Point')
  const toolMessage = ref('')
  const measureResult = ref('')

  let toolLayer = null
  let toolSource = null
  let drawInteraction = null
  let locateFeature = null

  function createToolLayer() {
    toolSource = new VectorSource()
    toolLayer = new VectorLayer({
      source: toolSource,
      style: toolLayerStyle,
      zIndex: 100
    })

    return toolLayer
  }

  function stopActiveTool() {
    const map = getMap()

    if (map && drawInteraction) {
      map.removeInteraction(drawInteraction)
    }

    drawInteraction = null
    activeTool.value = ''
  }

  function createDrawInteraction(type, mode) {
    const map = getMap()

    if (!map || !toolSource) {
      return
    }

    stopActiveTool()
    activeTool.value = mode
    measureResult.value = ''
    toolMessage.value = mode === 'plot' ? `单击地图开始${getPlotTypeLabel(type)}` : '单击地图开始绘制，双击结束'

    drawInteraction = new Draw({
      source: toolSource,
      type
    })

    drawInteraction.on('drawstart', () => {
      measureResult.value = ''
      toolMessage.value = '绘制中，双击结束'
    })

    drawInteraction.on('drawend', (event) => {
      const geometry = event.feature.getGeometry()

      if (mode === 'distance') {
        const result = formatLength(geometry)
        event.feature.set('toolLabel', `距离：${result}`)
        measureResult.value = `距离：${result}`
      } else if (mode === 'area') {
        const result = formatArea(geometry)
        event.feature.set('toolLabel', `面积：${result}`)
        measureResult.value = `面积：${result}`
      } else {
        event.feature.set('toolLabel', getPlotTypeLabel(type))
        toolMessage.value = `已添加${getPlotTypeLabel(type)}，可继续标绘`
      }
    })

    map.addInteraction(drawInteraction)
  }

  function startMeasure(type) {
    if (activeTool.value === type) {
      stopActiveTool()
      toolMessage.value = ''
      return
    }

    createDrawInteraction(type === 'distance' ? 'LineString' : 'Polygon', type)
  }

  function startPlot() {
    if (activeTool.value === 'plot') {
      stopActiveTool()
      toolMessage.value = ''
      return
    }

    createDrawInteraction(plotType.value, 'plot')
  }

  function locateCoordinate() {
    const map = getMap()
    const lon = Number(locateLongitude.value)
    const lat = Number(locateLatitude.value)

    if (!Number.isFinite(lon) || !Number.isFinite(lat) || lon < -180 || lon > 180 || lat < -90 || lat > 90) {
      measureResult.value = ''
      toolMessage.value = '请输入有效经纬度'
      return
    }

    if (!map || !toolSource) {
      return
    }

    const coordinate = fromLonLat([lon, lat])
    const view = map.getView()

    stopActiveTool()

    if (locateFeature) {
      toolSource.removeFeature(locateFeature)
    }

    locateFeature = new Feature({
      geometry: new Point(coordinate)
    })
    locateFeature.set('toolLabel', `定位：${lon.toFixed(6)}, ${lat.toFixed(6)}`)
    toolSource.addFeature(locateFeature)

    view.animate({
      center: coordinate,
      zoom: Math.max(view.getZoom() || 0, 14),
      duration: 500
    })
    updateCoordinate(coordinate)
    measureResult.value = ''
    toolMessage.value = '定位完成'
  }

  function clearGraphics() {
    stopActiveTool()

    if (toolSource) {
      toolSource.clear()
    }

    locateFeature = null
    measureResult.value = ''
    toolMessage.value = '已清除地图工具图形'
  }

  function cleanupMapTools() {
    stopActiveTool()
    toolLayer = null
    toolSource = null
    locateFeature = null
  }

  return {
    locateLongitude,
    locateLatitude,
    activeTool,
    plotType,
    plotTypeOptions,
    toolMessage,
    measureResult,
    createToolLayer,
    stopActiveTool,
    startMeasure,
    startPlot,
    locateCoordinate,
    clearGraphics,
    cleanupMapTools
  }
}
