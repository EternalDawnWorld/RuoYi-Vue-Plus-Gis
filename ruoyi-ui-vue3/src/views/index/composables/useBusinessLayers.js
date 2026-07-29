import { ref } from 'vue'
import TileLayer from 'ol/layer/Tile'
import TileWMS from 'ol/source/TileWMS'
import { ElMessage } from 'element-plus'
import { listLayer } from '@/api/gis/layer'

function getUrlParam(searchParams, name) {
  return searchParams.get(name) || searchParams.get(name.toUpperCase()) || searchParams.get(name.toLowerCase())
}

function parseWmsLayerConfig(layerUrl) {
  const parsedUrl = new URL(layerUrl, window.location.origin)
  const layers = getUrlParam(parsedUrl.searchParams, 'layers')

  if (!layers) {
    return null
  }

  return {
    url: `${parsedUrl.origin}${parsedUrl.pathname}`,
    params: {
      LAYERS: layers,
      STYLES: getUrlParam(parsedUrl.searchParams, 'styles') || '',
      FORMAT: getUrlParam(parsedUrl.searchParams, 'format') || 'image/png',
      VERSION: getUrlParam(parsedUrl.searchParams, 'version') || '1.1.0',
      TRANSPARENT: true,
      TILED: true
    }
  }
}

function getBusinessLayerId(layerId) {
  return String(layerId)
}

export function useBusinessLayers({ getMap, clearFeatureInfo }) {
  const layerPanelVisible = ref(false)
  const layerLoading = ref(false)
  const layerList = ref([])
  const selectedBusinessLayerIds = ref([])

  let businessLayerMap = new Map()

  async function fetchLayerList() {
    layerLoading.value = true
    try {
      const response = await listLayer({
        pageNum: 1,
        pageSize: 100
      })
      layerList.value = response.rows || []
    } finally {
      layerLoading.value = false
    }
  }

  async function toggleLayerPanel() {
    layerPanelVisible.value = !layerPanelVisible.value
    if (layerPanelVisible.value) {
      await fetchLayerList()
    }

    return layerPanelVisible.value
  }

  function closeLayerPanel() {
    layerPanelVisible.value = false
  }

  function isBusinessLayerSelected(layerId) {
    return selectedBusinessLayerIds.value.includes(getBusinessLayerId(layerId))
  }

  function removeBusinessLayer(layerId) {
    const map = getMap()
    const businessLayerId = getBusinessLayerId(layerId)
    const businessLayer = businessLayerMap.get(businessLayerId)

    if (map && businessLayer) {
      map.removeLayer(businessLayer)
    }

    businessLayerMap.delete(businessLayerId)
    selectedBusinessLayerIds.value = selectedBusinessLayerIds.value.filter((id) => id !== businessLayerId)
    clearFeatureInfo()
  }

  function clearBusinessLayers() {
    const map = getMap()

    if (map) {
      businessLayerMap.forEach((businessLayer) => {
        map.removeLayer(businessLayer)
      })
    }

    businessLayerMap.clear()
    selectedBusinessLayerIds.value = []
    clearFeatureInfo()
  }

  function addBusinessLayer(layer) {
    const map = getMap()

    if (!map) {
      return false
    }

    const businessLayerId = getBusinessLayerId(layer.id)

    if (!layer.layerUrl) {
      ElMessage.warning('图层地址不能为空')
      return false
    }

    let wmsConfig = null
    try {
      wmsConfig = parseWmsLayerConfig(layer.layerUrl)
    } catch (error) {
      ElMessage.warning('图层地址格式不正确')
      return false
    }

    if (!wmsConfig) {
      ElMessage.warning('图层地址缺少 WMS layers 参数')
      return false
    }

    if (businessLayerMap.has(businessLayerId)) {
      return true
    }

    const businessLayer = new TileLayer({
      source: new TileWMS({
        url: wmsConfig.url,
        params: wmsConfig.params,
        serverType: 'geoserver'
      }),
      zIndex: 2
    })
    businessLayer.set('layerName', layer.layerName)
    map.addLayer(businessLayer)
    businessLayerMap.set(businessLayerId, businessLayer)
    selectedBusinessLayerIds.value = [...selectedBusinessLayerIds.value, businessLayerId]
    return true
  }

  function toggleBusinessLayer(layer, event) {
    const checked = event.target.checked
    if (checked) {
      const loaded = addBusinessLayer(layer)
      if (!loaded) {
        event.target.checked = false
      }
    } else {
      removeBusinessLayer(layer.id)
    }
  }

  function getBusinessLayers() {
    return Array.from(businessLayerMap.values())
  }

  function cleanupBusinessLayers() {
    clearBusinessLayers()
    businessLayerMap = new Map()
  }

  return {
    layerPanelVisible,
    layerLoading,
    layerList,
    selectedBusinessLayerIds,
    fetchLayerList,
    toggleLayerPanel,
    closeLayerPanel,
    isBusinessLayerSelected,
    toggleBusinessLayer,
    clearBusinessLayers,
    getBusinessLayers,
    cleanupBusinessLayers
  }
}
