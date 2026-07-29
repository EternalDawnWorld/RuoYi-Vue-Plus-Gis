<template>
  <div class="compute-planning-control ol-control" :class="{ collapsed: !visible }">
    <button type="button" class="planning-header" @click="toggleVisible">
      <span>算力中心规划</span>
      <el-icon>
        <arrow-down v-if="visible" />
        <arrow-right v-else />
      </el-icon>
    </button>
    <div v-show="visible" class="planning-body">
      <input
        ref="fileInputRef"
        class="file-input"
        type="file"
        accept=".zip,application/zip,application/x-zip-compressed"
        @change="handleFileChange"
      />
      <div class="upload-row" :class="{ 'has-actions': fileName }">
        <button type="button" class="upload-button" :disabled="loading" @click="openFilePicker">
          {{ loading ? '解析中...' : '上传ZIP' }}
        </button>
        <button
          v-if="fileName"
          type="button"
          class="locate-button"
          :disabled="loading || !featureCount"
          title="定位到规划数据"
          @click="$emit('locate')"
        >
          定位
        </button>
        <button v-if="fileName" type="button" class="clear-button" :disabled="loading" @click="$emit('clear')">
          清除
        </button>
      </div>
      <div v-if="fileName" class="file-name" :title="fileName">{{ fileName }}</div>
      <button
        v-if="fileName"
        type="button"
        class="analyze-button"
        :disabled="loading || submitting || !featureCount"
        @click="$emit('analyze')"
      >
        {{ submitting ? '创建中...' : '分析' }}
      </button>
      <div v-if="featureCount" class="planning-status">要素：{{ featureCount }}</div>
      <div v-if="message" class="planning-message">{{ message }}</div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

defineProps({
  fileName: {
    type: String,
    default: ''
  },
  loading: {
    type: Boolean,
    default: false
  },
  submitting: {
    type: Boolean,
    default: false
  },
  featureCount: {
    type: Number,
    default: 0
  },
  message: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['upload', 'locate', 'analyze', 'clear'])
const visible = ref(true)
const fileInputRef = ref()

function toggleVisible() {
  visible.value = !visible.value
}

function openFilePicker() {
  if (fileInputRef.value) {
    fileInputRef.value.click()
  }
}

function handleFileChange(event) {
  const [file] = event.target.files || []

  if (file) {
    emit('upload', file)
  }

  event.target.value = ''
}
</script>

<style scoped lang="scss">
.compute-planning-control {
  top: 12px;
  left: 12px;
  z-index: 1;
  width: min(312px, calc(100vw - 24px));
  padding: 0;
  overflow: hidden;
  color: #1d1d1f;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(255, 255, 255, 0.64);
  border-radius: 14px;
  box-shadow: 0 18px 45px rgba(0, 0, 0, 0.18), 0 2px 10px rgba(0, 0, 0, 0.08);
  backdrop-filter: blur(18px) saturate(1.2);

  &.collapsed {
    width: 148px;
  }
}

.planning-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  width: 100%;
  height: 42px;
  margin: 0;
  padding: 0 14px;
  color: #1d1d1f;
  font-size: 13px;
  font-weight: 600;
  line-height: 42px;
  text-align: left;
  letter-spacing: 0;
  background: transparent;
  border: 0;
  border-radius: 0;
  cursor: pointer;

  .el-icon {
    flex: none;
    font-size: 14px;
  }

  &:hover {
    background: rgba(0, 0, 0, 0.04);
  }
}

.planning-body {
  padding: 0 12px 12px;
}

.file-input {
  display: none;
}

.upload-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  align-items: center;
  gap: 8px;

  &.has-actions {
    grid-template-columns: minmax(0, 1fr) 58px 58px;
  }
}

.upload-button,
.locate-button,
.clear-button,
.analyze-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 0;
  height: 34px;
  margin: 0;
  padding: 0 14px;
  color: #1d1d1f;
  font-size: 12px;
  font-weight: 600;
  line-height: 34px;
  white-space: nowrap;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 9px;
  cursor: pointer;
  transition: background-color 0.18s ease, border-color 0.18s ease, color 0.18s ease, box-shadow 0.18s ease;

  &:hover:not(:disabled) {
    color: #fff;
    background: #0071e3;
    border-color: #0071e3;
    box-shadow: 0 6px 16px rgba(0, 113, 227, 0.28);
  }

  &:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }
}

.upload-button {
  width: 100%;
}

.locate-button,
.clear-button {
  width: 58px;
  padding: 0;
}

.analyze-button {
  width: 100%;
  margin-top: 8px;
  color: #fff;
  background: #0071e3;
  border-color: #0071e3;

  &:hover:not(:disabled) {
    background: #0062c4;
    border-color: #0062c4;
  }
}

.file-name {
  margin-top: 9px;
  padding: 8px 10px;
  overflow: hidden;
  color: #1d1d1f;
  font-size: 12px;
  font-weight: 500;
  line-height: 17px;
  text-overflow: ellipsis;
  white-space: nowrap;
  background: rgba(255, 255, 255, 0.58);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 9px;
}

.planning-status,
.planning-message {
  margin-top: 7px;
  color: #6e6e73;
  font-size: 12px;
  line-height: 17px;
}
</style>
