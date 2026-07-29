<template>
  <div ref="popupRef" v-show="visible" class="feature-info-popup">
    <div class="feature-info-title">{{ title }}</div>
    <div class="feature-info-table">
      <div v-for="item in fields" :key="item.name" class="feature-info-row">
        <span class="feature-info-key">{{ item.name }}</span>
        <span class="feature-info-value">{{ item.value }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  title: {
    type: String,
    default: ''
  },
  fields: {
    type: Array,
    default: () => []
  }
})

const popupRef = ref()

function getElement() {
  return popupRef.value
}

defineExpose({
  getElement
})
</script>

<style scoped lang="scss">
.feature-info-popup {
  min-width: 220px;
  max-width: min(360px, calc(100vw - 32px));
  max-height: 280px;
  overflow: hidden;
  color: var(--ol-foreground-color, #333);
  font-size: 12px;
  background: var(--ol-background-color, #fff);
  border: 1px solid rgba(0, 0, 0, 0.18);
  border-radius: 3px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.28);
  pointer-events: none;
}

.feature-info-title {
  padding: 7px 9px;
  font-weight: 600;
  line-height: 18px;
  background: var(--ol-partial-background-color, rgba(255, 255, 255, 0.85));
  border-bottom: 1px solid rgba(0, 0, 0, 0.12);
}

.feature-info-table {
  max-height: 232px;
  overflow-y: auto;
}

.feature-info-row {
  display: grid;
  grid-template-columns: minmax(74px, 36%) 1fr;
  min-height: 26px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.08);

  &:last-child {
    border-bottom: none;
  }
}

.feature-info-key,
.feature-info-value {
  min-width: 0;
  padding: 5px 8px;
  overflow-wrap: anywhere;
  line-height: 16px;
}

.feature-info-key {
  color: rgba(0, 0, 0, 0.62);
  background: rgba(0, 0, 0, 0.04);
}

.feature-info-value {
  color: var(--ol-foreground-color, #333);
}
</style>
