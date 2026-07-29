<template>
  <button
    type="button"
    class="tool-toggle"
    :class="{ active: visible }"
    :aria-expanded="visible"
    title="图层列表"
    @click="$emit('toggle')"
  >
    <el-icon><folder-opened /></el-icon>
    <span>图层</span>
  </button>
  <div v-show="visible" class="map-layer-panel">
    <div class="layer-panel-header">
      <span>图层列表</span>
      <div class="layer-panel-actions">
        <button type="button" title="刷新" @click="$emit('refresh')">
          <el-icon><refresh /></el-icon>
        </button>
        <button type="button" title="关闭" @click="$emit('close')">
          <el-icon><close /></el-icon>
        </button>
      </div>
    </div>
    <div v-if="loading" class="layer-state">加载中...</div>
    <div v-else-if="!layers.length" class="layer-state">暂无图层</div>
    <div v-else class="layer-list">
      <label
        v-for="layer in layers"
        :key="layer.id"
        class="layer-item"
        :class="{ active: isSelected(layer.id) }"
        :title="layer.layerName"
      >
        <input
          type="checkbox"
          :checked="isSelected(layer.id)"
          @change="$emit('toggle-layer', layer, $event)"
        />
        <span class="layer-name">{{ layer.layerName }}</span>
      </label>
    </div>
    <button
      v-if="selectedLayerIds.length"
      type="button"
      class="clear-layer-button"
      @click="$emit('clear')"
    >
      清除已选图层
    </button>
  </div>
</template>

<script setup>
const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  loading: {
    type: Boolean,
    default: false
  },
  layers: {
    type: Array,
    default: () => []
  },
  selectedLayerIds: {
    type: Array,
    default: () => []
  }
})

defineEmits([
  'toggle',
  'refresh',
  'close',
  'toggle-layer',
  'clear'
])

function isSelected(layerId) {
  return props.selectedLayerIds.includes(String(layerId))
}
</script>

<style scoped lang="scss">
.tool-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  min-width: 72px;
  height: 32px;
  margin: 0;
  padding: 0 10px;
  color: var(--ol-foreground-color);
  font-size: 12px;
  font-weight: normal;
  line-height: 30px;
  background: var(--ol-background-color);
  border: 1px solid rgba(0, 0, 0, 0.18);
  border-radius: 3px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.25);
  cursor: pointer;

  .el-icon {
    font-size: 15px;
  }

  &:hover,
  &.active {
    color: var(--ol-background-color);
    background: var(--ol-brand-color);
    border-color: var(--ol-brand-color);
  }
}

.map-layer-panel {
  position: absolute;
  top: 40px;
  right: calc(100% + 8px);
  width: min(320px, calc(100vw - 144px));
  max-height: min(420px, calc(100vh - 156px));
  padding: 8px;
  overflow: hidden;
  color: var(--ol-foreground-color);
  background-color: var(--ol-partial-background-color);
  border-radius: 3px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.25);
}

.layer-panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 28px;
  padding: 0 2px 0 6px;
  font-size: 12px;
  font-weight: 600;
}

.layer-panel-actions {
  display: flex;
  align-items: center;
  gap: 4px;

  button {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    margin: 0;
    padding: 0;
    color: var(--ol-foreground-color);
    background: var(--ol-background-color);
    border: 1px solid rgba(0, 0, 0, 0.18);
    border-radius: 3px;
    cursor: pointer;

    &:hover {
      color: var(--ol-background-color);
      background: var(--ol-brand-color);
      border-color: var(--ol-brand-color);
    }
  }
}

.layer-state {
  padding: 18px 8px;
  color: rgba(0, 0, 0, 0.58);
  font-size: 12px;
  line-height: 18px;
  text-align: center;
  background: var(--ol-background-color);
  border-radius: 3px;
}

.layer-list {
  max-height: 316px;
  overflow-y: auto;
}

.layer-item {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  min-height: 36px;
  margin: 0 0 6px;
  padding: 7px 9px;
  color: var(--ol-foreground-color);
  text-align: left;
  background: var(--ol-background-color);
  border: 1px solid rgba(0, 0, 0, 0.18);
  border-radius: 3px;
  cursor: pointer;

  &:last-child {
    margin-bottom: 0;
  }

  &:hover,
  &.active {
    border-color: var(--ol-brand-color);
    box-shadow: inset 3px 0 0 var(--ol-brand-color);
  }

  input {
    flex: none;
    width: 14px;
    height: 14px;
    margin: 0;
    cursor: pointer;
  }
}

.layer-name {
  display: block;
  flex: 1;
  min-width: 0;
  overflow: hidden;
  font-size: 13px;
  font-weight: 600;
  line-height: 18px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.clear-layer-button {
  width: 100%;
  height: 28px;
  margin: 8px 0 0;
  padding: 0;
  color: var(--ol-foreground-color);
  font-size: 12px;
  line-height: 26px;
  background: var(--ol-background-color);
  border: 1px solid rgba(0, 0, 0, 0.18);
  border-radius: 3px;
  cursor: pointer;

  &:hover {
    color: var(--ol-background-color);
    background: var(--ol-brand-color);
    border-color: var(--ol-brand-color);
  }
}
</style>
