import { ref } from 'vue'
import Overlay from 'ol/Overlay'

function formatFeatureInfoValue(value) {
  if (value === null || value === undefined) {
    return ''
  }

  if (typeof value === 'object') {
    return JSON.stringify(value)
  }

  return String(value)
}

function isGeometryField(fieldName) {
  return ['geom', 'geometry', 'the_geom', 'shape'].includes(String(fieldName).toLowerCase())
}

function getFeatureProperties(feature) {
  const properties = feature && feature.properties ? feature.properties : null

  if (!properties) {
    return []
  }

  return Object.keys(properties)
    .filter((key) => !isGeometryField(key))
    .map((key) => ({
      name: key,
      value: formatFeatureInfoValue(properties[key])
    }))
}

export function useWmsFeatureInfo({ getMap, getBusinessLayers }) {
  const featureInfoVisible = ref(false)
  const featureInfoTitle = ref('')
  const featureInfoFields = ref([])

  let featureInfoOverlay = null
  let featureInfoTimer = null
  let featureInfoRequestKey = 0

  function setupFeatureInfoOverlay(element) {
    const map = getMap()

    if (!map || !element) {
      return
    }

    featureInfoOverlay = new Overlay({
      element,
      offset: [12, 12],
      positioning: 'top-left',
      stopEvent: false
    })
    map.addOverlay(featureInfoOverlay)
  }

  function clearFeatureInfo() {
    featureInfoRequestKey += 1
    featureInfoVisible.value = false
    featureInfoTitle.value = ''
    featureInfoFields.value = []

    if (featureInfoOverlay) {
      featureInfoOverlay.setPosition(undefined)
    }
  }

  async function queryBusinessLayerFeatureInfo(event) {
    const map = getMap()
    const businessLayers = getBusinessLayers()

    if (!map || !businessLayers.length) {
      clearFeatureInfo()
      return
    }

    const view = map.getView()
    const resolution = view.getResolution()
    const projection = view.getProjection()
    const requestKey = ++featureInfoRequestKey

    for (const businessLayer of businessLayers.slice().reverse()) {
      const source = businessLayer.getSource()
      const layers = source.getParams().LAYERS
      const url = source.getFeatureInfoUrl(event.coordinate, resolution, projection, {
        INFO_FORMAT: 'application/json',
        FEATURE_COUNT: 1,
        QUERY_LAYERS: layers,
        BUFFER: 8
      })

      if (!url) {
        continue
      }

      try {
        const response = await fetch(url)
        if (!response.ok) {
          continue
        }

        const data = await response.json()
        if (requestKey !== featureInfoRequestKey) {
          return
        }

        const feature = data.features && data.features[0]
        const fields = getFeatureProperties(feature)

        if (fields.length) {
          featureInfoTitle.value = businessLayer.get('layerName') || '图层信息'
          featureInfoFields.value = fields
          featureInfoVisible.value = true
          if (featureInfoOverlay) {
            featureInfoOverlay.setPosition(event.coordinate)
          }
          return
        }
      } catch (error) {
        continue
      }
    }

    if (requestKey === featureInfoRequestKey) {
      clearFeatureInfo()
    }
  }

  function handleFeatureInfoPointerMove(event) {
    if (event.dragging) {
      clearFeatureInfo()
      return
    }

    window.clearTimeout(featureInfoTimer)
    featureInfoTimer = window.setTimeout(() => {
      queryBusinessLayerFeatureInfo(event)
    }, 180)
  }

  function cleanupFeatureInfo() {
    window.clearTimeout(featureInfoTimer)
    clearFeatureInfo()
    featureInfoOverlay = null
    featureInfoTimer = null
  }

  return {
    featureInfoVisible,
    featureInfoTitle,
    featureInfoFields,
    setupFeatureInfoOverlay,
    clearFeatureInfo,
    handleFeatureInfoPointerMove,
    cleanupFeatureInfo
  }
}
