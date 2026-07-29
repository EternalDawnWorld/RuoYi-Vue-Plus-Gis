<template>
  <div class="app-container home">
    <div ref="mapRef" class="satellite-map"></div>
    <FeatureInfoPopup
      ref="featureInfoPopupRef"
      :visible="featureInfoVisible"
      :title="featureInfoTitle"
      :fields="featureInfoFields"
    />
    <ComputeCenterPlanningControl
      :file-name="planningFileName"
      :loading="planningLoading"
      :submitting="planningSubmitting"
      :feature-count="planningFeatureCount"
      :message="planningMessage"
      @upload="uploadPlanningZip"
      @locate="locatePlanningLayer"
      @analyze="createPlanningTask"
      @clear="clearPlanningLayer"
    />
    <div class="map-tool-wrap ol-control" :class="{ open: toolPanelVisible || layerPanelVisible }">
      <MapToolControl
        :visible="toolPanelVisible"
        :active-tool="activeTool"
        v-model:locate-longitude="locateLongitude"
        v-model:locate-latitude="locateLatitude"
        v-model:plot-type="plotType"
        :plot-type-options="plotTypeOptions"
        :tool-message="toolMessage"
        :measure-result="measureResult"
        @toggle="toggleToolPanel"
        @locate="locateCoordinate"
        @start-measure="startMeasure"
        @start-plot="startPlot"
        @clear="clearGraphics"
      />
      <BusinessLayerControl
        :visible="layerPanelVisible"
        :loading="layerLoading"
        :layers="layerList"
        :selected-layer-ids="selectedBusinessLayerIds"
        @toggle="handleLayerPanelToggle"
        @refresh="fetchLayerList"
        @close="closeLayerPanel"
        @toggle-layer="toggleBusinessLayer"
        @clear="clearBusinessLayers"
      />
    </div>
    <div class="map-footer">
      <div ref="scaleRef" class="scale-holder"></div>
      <div class="map-status ol-control">
        <span>经度：{{ longitude }}</span>
        <span>纬度：{{ latitude }}</span>
        <span>层级：{{ zoomLevel }}</span>
      </div>
    </div>
    <div class="layer-switcher ol-control">
      <button
        v-for="layer in baseLayerOptions"
        :key="layer.value"
        type="button"
        :class="{ active: currentBaseLayer === layer.value }"
        @click="switchBaseLayer(layer.value)"
      >
        <img :src="layer.thumbnail" :alt="layer.label" />
        <span>{{ layer.label }}</span>
      </button>
    </div>
  </div>
</template>

<script setup name="Index">
import { nextTick, onActivated, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import OlMap from 'ol/Map'
import View from 'ol/View'
import TileLayer from 'ol/layer/Tile'
import XYZ from 'ol/source/XYZ'
import { defaults as defaultControls, FullScreen, ScaleLine } from 'ol/control'
import { unByKey } from 'ol/Observable'
import { fromLonLat, toLonLat, transformExtent } from 'ol/proj'
import MapToolControl from './index/components/MapToolControl.vue'
import BusinessLayerControl from './index/components/BusinessLayerControl.vue'
import FeatureInfoPopup from './index/components/FeatureInfoPopup.vue'
import ComputeCenterPlanningControl from './index/components/ComputeCenterPlanningControl.vue'
import { useMapTools } from './index/composables/useMapTools'
import { useBusinessLayers } from './index/composables/useBusinessLayers'
import { useWmsFeatureInfo } from './index/composables/useWmsFeatureInfo'
import { useComputeCenterPlanning } from './index/composables/useComputeCenterPlanning'
import 'ol/ol.css'

const mapRef = ref()
const scaleRef = ref()
const featureInfoPopupRef = ref()
const route = useRoute()
const longitude = ref('114.057900')
const latitude = ref('22.543100')
const zoomLevel = ref('10.00')
const toolPanelVisible = ref(false)
const currentBaseLayer = ref('satellite')
let map = null
let baseLayer = null
let annotationLayer = null
let mapEventKeys = []

const osmAttribution = '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank">OpenStreetMap</a> contributors'
const cartoAttribution = '&copy; <a href="https://carto.com/attributions" target="_blank">CARTO</a>'
const baseLayerOptions = [
  {
    label: '卫星',
    value: 'satellite',
    urls: ['https://mt1.google.com/vt/lyrs=s&x={x}&y={y}&z={z}'],
    annotationUrls: [
      'https://a.basemaps.cartocdn.com/light_only_labels/{z}/{x}/{y}.png',
      'https://b.basemaps.cartocdn.com/light_only_labels/{z}/{x}/{y}.png',
      'https://c.basemaps.cartocdn.com/light_only_labels/{z}/{x}/{y}.png',
      'https://d.basemaps.cartocdn.com/light_only_labels/{z}/{x}/{y}.png'
    ],
    annotationAttributions: [osmAttribution, cartoAttribution],
    maxZoom: 20,
    thumbnail: 'https://mt1.google.com/vt/lyrs=s&x=836&y=446&z=10'
  },
  {
    label: '矢量',
    value: 'vector',
    urls: ['https://tile.openstreetmap.org/{z}/{x}/{y}.png'],
    attributions: osmAttribution,
    maxZoom: 19,
    thumbnail: 'https://tile.openstreetmap.org/10/836/446.png'
  }
]
const shenzhenCenter = fromLonLat([114.0579, 22.5431])
const shenzhenExtent = transformExtent([113.75, 22.42, 114.65, 22.9], 'EPSG:4326', 'EPSG:3857')

function getMap() {
  return map
}

function updateCoordinate(coordinate) {
  const [lon, lat] = toLonLat(coordinate)
  longitude.value = lon.toFixed(6)
  latitude.value = lat.toFixed(6)
}

function updateZoom(view) {
  zoomLevel.value = view.getZoom().toFixed(2)
}

let clearFeatureInfoHandler = () => {}
const businessLayers = useBusinessLayers({
  getMap,
  clearFeatureInfo: () => clearFeatureInfoHandler()
})
const featureInfo = useWmsFeatureInfo({
  getMap,
  getBusinessLayers: businessLayers.getBusinessLayers
})
clearFeatureInfoHandler = featureInfo.clearFeatureInfo
const mapTools = useMapTools({
  getMap,
  updateCoordinate
})
const computeCenterPlanning = useComputeCenterPlanning({
  getMap
})

const {
  layerPanelVisible,
  layerLoading,
  layerList,
  selectedBusinessLayerIds,
  fetchLayerList,
  toggleLayerPanel,
  closeLayerPanel,
  toggleBusinessLayer,
  clearBusinessLayers,
  cleanupBusinessLayers
} = businessLayers
const {
  featureInfoVisible,
  featureInfoTitle,
  featureInfoFields,
  setupFeatureInfoOverlay,
  handleFeatureInfoPointerMove,
  cleanupFeatureInfo
} = featureInfo
const {
  locateLongitude,
  locateLatitude,
  activeTool,
  plotType,
  plotTypeOptions,
  toolMessage,
  measureResult,
  createToolLayer,
  startMeasure,
  startPlot,
  locateCoordinate,
  clearGraphics,
  cleanupMapTools
} = mapTools
const {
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
} = computeCenterPlanning

// 记录已处理过的定位请求，避免 mounted / activated 重复触发同一次跳转
let locatedPlanningToken = ''

/** 响应任务列表页「定位」跳转过来的 /index?planningId=xx */
function applyRoutePlanning() {
  const { planningId, _t } = route.query
  const token = `${planningId || ''}:${_t || ''}`

  if (!planningId || token === locatedPlanningToken) {
    return
  }

  locatedPlanningToken = token
  locatePlanningTask(planningId)
}

function createBaseLayerSource(layerType) {
  const layerOption = baseLayerOptions.find((item) => item.value === layerType) || baseLayerOptions[0]

  return new XYZ({
    urls: layerOption.urls,
    attributions: layerOption.attributions,
    maxZoom: layerOption.maxZoom || 20
  })
}

function createAnnotationLayerSource(layerType) {
  const layerOption = baseLayerOptions.find((item) => item.value === layerType)

  if (!layerOption || !layerOption.annotationUrls) {
    return null
  }

  return new XYZ({
    urls: layerOption.annotationUrls,
    attributions: layerOption.annotationAttributions,
    maxZoom: layerOption.maxZoom || 20
  })
}

function toggleToolPanel() {
  toolPanelVisible.value = !toolPanelVisible.value
  if (toolPanelVisible.value) {
    closeLayerPanel()
  }
}

async function handleLayerPanelToggle() {
  const opened = await toggleLayerPanel()
  if (opened) {
    toolPanelVisible.value = false
  }
}

function switchBaseLayer(layerType) {
  if (currentBaseLayer.value === layerType || !baseLayer || !annotationLayer) {
    return
  }

  const annotationSource = createAnnotationLayerSource(layerType)

  baseLayer.setSource(createBaseLayerSource(layerType))
  annotationLayer.setSource(annotationSource)
  annotationLayer.setVisible(Boolean(annotationSource))
  currentBaseLayer.value = layerType
}

onMounted(async () => {
  await nextTick()

  const view = new View({
    center: shenzhenCenter,
    zoom: 10,
    minZoom: 3,
    maxZoom: 20
  })

  baseLayer = new TileLayer({
    source: createBaseLayerSource(currentBaseLayer.value),
    zIndex: 0
  })

  const initialAnnotationSource = createAnnotationLayerSource(currentBaseLayer.value)
  annotationLayer = new TileLayer({
    source: initialAnnotationSource,
    visible: Boolean(initialAnnotationSource),
    zIndex: 1
  })

  map = new OlMap({
    target: mapRef.value,
    layers: [baseLayer, annotationLayer, createPlanningLayer(), createToolLayer()],
    controls: defaultControls({
      zoom: false
    }).extend([
      new ScaleLine({
        target: scaleRef.value
      }),
      new FullScreen()
    ]),
    view
  })

  setupFeatureInfoOverlay(featureInfoPopupRef.value && featureInfoPopupRef.value.getElement())
  updateCoordinate(view.getCenter())
  updateZoom(view)

  mapEventKeys = [
    map.on('pointermove', (event) => {
      updateCoordinate(event.coordinate)
      handleFeatureInfoPointerMove(event)
    }),
    view.on('change:center', () => {
      updateCoordinate(view.getCenter())
    }),
    view.on('change:resolution', () => {
      updateZoom(view)
    })
  ]

  view.fit(shenzhenExtent, {
    padding: [40, 40, 40, 40],
    maxZoom: 11,
    duration: 300
  })

  applyRoutePlanning()
})

// 首页会被 keep-alive 缓存，再次从任务列表定位过来时只会触发 activated
onActivated(() => {
  if (map) {
    applyRoutePlanning()
  }
})

onBeforeUnmount(() => {
  unByKey(mapEventKeys)
  mapEventKeys = []
  cleanupBusinessLayers()
  cleanupFeatureInfo()
  cleanupComputeCenterPlanning()
  cleanupMapTools()

  if (map) {
    map.setTarget(undefined)
    map = null
  }

  baseLayer = null
  annotationLayer = null
})
</script>

<style scoped lang="scss">
.home {
  position: relative;
  width: 100%;
  height: calc(100vh - 84px);
  padding: 0;
  overflow: hidden;
}

.satellite-map {
  width: 100%;
  height: 100%;
  background: #151515;
}

.map-tool-wrap {
  top: 8px;
  right: 48px;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
  padding: 0;
  background-color: transparent;
}

.map-footer {
  position: absolute;
  left: 8px;
  bottom: 8px;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  pointer-events: none;
}

.scale-holder {
  min-width: 96px;

  :deep(.ol-scale-line) {
    position: static;
  }
}

.map-status {
  position: static;
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 24px;
  padding: 2px 5px;
  color: var(--ol-foreground-color);
  font-size: 12px;
  line-height: 18px;
  white-space: nowrap;
  background-color: var(--ol-partial-background-color);
  border-radius: 4px;
}

.layer-switcher {
  right: 8px;
  bottom: 8px;
  z-index: 1;
  display: flex;
  flex-direction: row-reverse;
  gap: 8px;
  padding: 0;
  overflow: visible;
  background-color: transparent;

  button {
    position: relative;
    display: none;
    width: 86px;
    height: 62px;
    margin: 0;
    padding: 0;
    overflow: hidden;
    background-color: var(--ol-background-color);
    border: 2px solid var(--ol-background-color);
    border-radius: 3px;
    box-shadow: 0 1px 5px rgba(0, 0, 0, 0.35);
    cursor: pointer;

    &.active {
      display: block;
      border-color: var(--ol-brand-color);
      order: -1;
    }

    &:hover {
      border-color: var(--ol-brand-color);
    }

    img {
      display: block;
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    span {
      position: absolute;
      left: 0;
      right: 0;
      bottom: 0;
      height: 20px;
      color: #fff;
      font-size: 12px;
      font-weight: normal;
      line-height: 20px;
      text-align: center;
      background: rgba(0, 0, 0, 0.55);
    }
  }

  &:hover button {
    display: block;
  }
}
</style>
