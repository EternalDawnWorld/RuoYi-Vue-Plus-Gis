<template>
  <button
    type="button"
    class="tool-toggle"
    :class="{ active: visible || activeTool }"
    :aria-expanded="visible"
    title="地图工具"
    @click="$emit('toggle')"
  >
    <el-icon><tools /></el-icon>
    <span>工具</span>
  </button>
  <div v-show="visible" class="map-tools-panel">
    <div class="tool-row locate-row">
      <input
        v-model="longitudeModel"
        type="text"
        placeholder="经度"
        @keyup.enter="$emit('locate')"
      />
      <input
        v-model="latitudeModel"
        type="text"
        placeholder="纬度"
        @keyup.enter="$emit('locate')"
      />
      <button type="button" @click="$emit('locate')">定位</button>
    </div>
    <div class="tool-row">
      <button
        type="button"
        :class="{ active: activeTool === 'distance' }"
        @click="$emit('start-measure', 'distance')"
      >
        测距
      </button>
      <button
        type="button"
        :class="{ active: activeTool === 'area' }"
        @click="$emit('start-measure', 'area')"
      >
        测面
      </button>
      <select v-model="plotTypeModel" :disabled="activeTool === 'plot'">
        <option
          v-for="option in plotTypeOptions"
          :key="option.value"
          :value="option.value"
        >
          {{ option.label }}
        </option>
      </select>
      <button
        type="button"
        :class="{ active: activeTool === 'plot' }"
        @click="$emit('start-plot')"
      >
        标绘
      </button>
      <button type="button" @click="$emit('clear')">清除</button>
    </div>
    <div v-if="toolMessage || measureResult" class="tool-message">
      {{ measureResult || toolMessage }}
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  activeTool: {
    type: String,
    default: ''
  },
  locateLongitude: {
    type: String,
    default: ''
  },
  locateLatitude: {
    type: String,
    default: ''
  },
  plotType: {
    type: String,
    default: 'Point'
  },
  plotTypeOptions: {
    type: Array,
    default: () => []
  },
  toolMessage: {
    type: String,
    default: ''
  },
  measureResult: {
    type: String,
    default: ''
  }
})

const emit = defineEmits([
  'toggle',
  'update:locateLongitude',
  'update:locateLatitude',
  'update:plotType',
  'locate',
  'start-measure',
  'start-plot',
  'clear'
])

const longitudeModel = computed({
  get: () => props.locateLongitude,
  set: (value) => emit('update:locateLongitude', value.trim())
})

const latitudeModel = computed({
  get: () => props.locateLatitude,
  set: (value) => emit('update:locateLatitude', value.trim())
})

const plotTypeModel = computed({
  get: () => props.plotType,
  set: (value) => emit('update:plotType', value)
})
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

.map-tools-panel {
  position: absolute;
  top: 0;
  right: calc(100% + 8px);
  width: min(430px, calc(100vw - 144px));
  padding: 8px;
  background-color: var(--ol-partial-background-color);
  border-radius: 3px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.25);
}

.tool-row {
  display: flex;
  align-items: center;
  gap: 6px;

  & + .tool-row {
    margin-top: 6px;
  }

  input,
  select,
  button {
    height: 28px;
    font-size: 12px;
    border: 1px solid rgba(0, 0, 0, 0.18);
    border-radius: 3px;
  }

  input {
    flex: 1;
    min-width: 0;
    padding: 0 8px;
    color: var(--ol-foreground-color);
    background: var(--ol-background-color);
  }

  select {
    width: 68px;
    padding: 0 4px;
    color: var(--ol-foreground-color);
    background: var(--ol-background-color);
  }

  button {
    display: block;
    width: auto;
    min-width: 48px;
    margin: 0;
    padding: 0 10px;
    color: var(--ol-foreground-color);
    font-weight: normal;
    line-height: 26px;
    background: var(--ol-background-color);
    cursor: pointer;

    &:hover,
    &.active {
      color: var(--ol-background-color);
      background: var(--ol-brand-color);
      border-color: var(--ol-brand-color);
    }
  }
}

.locate-row button {
  min-width: 54px;
}

.tool-message {
  margin-top: 6px;
  padding: 5px 6px;
  color: var(--ol-foreground-color);
  font-size: 12px;
  line-height: 18px;
  background: var(--ol-background-color);
  border-radius: 3px;
}
</style>
