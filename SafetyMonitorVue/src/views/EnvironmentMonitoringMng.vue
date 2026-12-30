<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>环境监测管理</h1>
        <p>选择左侧环境监测点，实时配置并保存预警阈值、报警阈值与设备数据参数</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag green plain">阈值配置</span>
      </div>
    </div>

    <div class="env-config-layout">
      <!-- 左侧：环境监测点列表 -->
      <aside class="biz-card env-list-card">
        <div class="env-list-head">
          <div>
            <h2>环境信息</h2>
            <p>共 {{ envPoints.length }} 个环境监测点</p>
          </div>
          <span class="env-list-count">{{ envPoints.length }}</span>
        </div>
        <div v-loading="loading" class="env-list-body">
          <button
            v-for="item in envPoints"
            :key="item.id"
            type="button"
            class="env-list-item"
            :class="{ active: selectedPosition && selectedPosition.id === item.id }"
            :data-point-id="item.id"
            @click="selectEnvPoint(item)"
          >
            <span class="env-item-icon">
              <svg viewBox="0 0 20 20" fill="none"><path d="M2.5 5.5A1.5 1.5 0 014 4h3.7l1.6 2H16a1.5 1.5 0 011.5 1.5v7A1.5 1.5 0 0116 16H4a1.5 1.5 0 01-1.5-1.5v-9z" fill="currentColor" opacity=".18" /><path d="M2.5 5.5A1.5 1.5 0 014 4h3.7l1.6 2H16a1.5 1.5 0 011.5 1.5v7A1.5 1.5 0 0116 16H4a1.5 1.5 0 01-1.5-1.5v-9z" stroke="currentColor" stroke-width="1.4" stroke-linejoin="round" /></svg>
            </span>
            <span class="env-item-text">
              <span class="env-item-name">{{ item.pointName }}</span>
              <span class="env-item-code">{{ item.pointCode }} · {{ item.unit }}</span>
            </span>
            <span class="env-item-arrow">›</span>
          </button>

          <div v-if="!loading && envPoints.length === 0" class="biz-empty">
            <div class="biz-empty-icon">∅</div>
            <div>暂无环境监测点</div>
          </div>
        </div>
        <div class="env-list-tip">
          <span class="tip-dot"></span>
          点击监测点即可切换右侧配置，未保存的修改会被还原
        </div>
      </aside>

      <!-- 右侧：报警配置表单 -->
      <section class="biz-card env-form-card">
        <div class="env-form-head">
          <div class="env-form-title">
            <span class="head-bar"></span>
            <div>
              <h2>报警配置信息</h2>
              <p v-if="selectedPosition">当前监测点：{{ selectedPosition.pointName }}（{{ selectedPosition.pointCode }}）</p>
              <p v-else>请从左侧选择需要配置的环境监测点</p>
            </div>
          </div>
          <div v-if="selectedPosition" class="env-current-chip">
            <span class="chip-label">设备数据编码</span>
            <strong>{{ form.deviceCode || '--' }}</strong>
          </div>
        </div>

        <div v-if="selectedPosition" class="env-form-body">
          <el-form ref="envFormRef" :model="form" :rules="formRules" label-position="top" hide-required-asterisk @submit.prevent>
            <div class="biz-section-head">
              <span class="biz-section-bar"></span>
              <h3 class="biz-section-title">阈值参数</h3>
              <span class="biz-section-sub">带 * 为必填项，支持 0 与负数阈值</span>
            </div>
            <div class="biz-form-grid">
              <el-form-item prop="warnUpper">
                <template #label><span class="req-label">预警上限阈值</span></template>
                <el-input v-model="form.warnUpper" type="number" placeholder="请输入预警上限阈值">
                  <template #suffix><span class="unit-suffix">{{ form.unit || '单位' }}</span></template>
                </el-input>
              </el-form-item>
              <el-form-item prop="warnLower">
                <template #label><span class="req-label">预警下限阈值</span></template>
                <el-input v-model="form.warnLower" type="number" placeholder="请输入预警下限阈值">
                  <template #suffix><span class="unit-suffix">{{ form.unit || '单位' }}</span></template>
                </el-input>
              </el-form-item>
              <el-form-item prop="alarmUpper">
                <template #label><span class="req-label">报警上限阈值</span></template>
                <el-input v-model="form.alarmUpper" type="number" placeholder="请输入报警上限阈值">
                  <template #suffix><span class="unit-suffix">{{ form.unit || '单位' }}</span></template>
                </el-input>
              </el-form-item>
              <el-form-item prop="alarmLower">
                <template #label><span class="req-label">报警下限阈值</span></template>
                <el-input v-model="form.alarmLower" type="number" placeholder="请输入报警下限阈值">
                  <template #suffix><span class="unit-suffix">{{ form.unit || '单位' }}</span></template>
                </el-input>
              </el-form-item>
            </div>

            <div class="biz-section-head env-second-head">
              <span class="biz-section-bar"></span>
              <h3 class="biz-section-title">数据标识</h3>
              <span class="biz-section-sub">设备采集数据时使用的编码与单位</span>
            </div>
            <div class="biz-form-grid">
              <el-form-item prop="deviceCode">
                <template #label><span class="req-label">设备数据编码</span></template>
                <el-input v-model.trim="form.deviceCode" placeholder="例如：pm25、noise、temp" maxlength="40" />
              </el-form-item>
              <el-form-item prop="unit">
                <template #label><span class="req-label">单位</span></template>
                <el-input v-model.trim="form.unit" placeholder="例如：μg/m³、dB、℃" maxlength="20" />
              </el-form-item>
            </div>

            <div class="env-threshold-preview">
              <span class="preview-label">当前阈值区间</span>
              <div class="preview-track">
                <div class="preview-range">
                  <span class="range-edge warn" :style="previewStyle.warn"></span>
                  <span class="range-edge alarm" :style="previewStyle.alarm"></span>
                </div>
              </div>
              <div class="preview-values">
                <span>预警：{{ displayValue(form.warnLower) }} ~ {{ displayValue(form.warnUpper) }}</span>
                <span>报警：{{ displayValue(form.alarmLower) }} ~ {{ displayValue(form.alarmUpper) }}</span>
                <span class="preview-unit">单位：{{ form.unit || '--' }}</span>
              </div>
            </div>

            <div class="env-form-actions">
              <button type="button" class="biz-btn biz-btn-ghost" :disabled="saving" @click="resetForm">还原为当前值</button>
              <button type="button" class="biz-btn biz-btn-primary env-save-btn" :disabled="saving" data-testid="env-save-btn" @click="saveForm">
                <svg viewBox="0 0 20 20" fill="none"><path d="M4 4h9l3 3v9H4V4z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" /><path d="M7 4v4h6V4M7 16v-4h6v4" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" /></svg>
                {{ saving ? '保存中...' : '保存配置' }}
              </button>
            </div>
          </el-form>
        </div>

        <div v-else class="env-form-empty">
          <div class="biz-empty-icon">⌁</div>
          <p>请选择左侧的环境监测点查看并配置报警阈值</p>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { selectEnvMntData, updMsg } from '@/api/environmentMntPoint'

function createEmptyForm() {
  return {
    id: '',
    pointCode: '',
    pointName: '',
    deviceCode: '',
    unit: '',
    warnUpper: '',
    warnLower: '',
    alarmUpper: '',
    alarmLower: ''
  }
}

const envPoints = ref([])
const loading = ref(false)
const saving = ref(false)
const selectedPosition = ref(null)
const envFormRef = ref(null)
const form = reactive(createEmptyForm())

function validateThreshold(label) {
  return (rule, value, callback) => {
    if (value === '' || value === null || value === undefined || String(value).trim() === '') {
      callback(new Error(`请输入${label}`))
      return
    }
    if (Number.isNaN(Number(value))) {
      callback(new Error(`${label}必须为数字`))
      return
    }
    callback()
  }
}

const formRules = {
  warnUpper: [{ validator: validateThreshold('预警上限阈值'), trigger: ['blur', 'change'] }],
  warnLower: [{ validator: validateThreshold('预警下限阈值'), trigger: ['blur', 'change'] }],
  alarmUpper: [{ validator: validateThreshold('报警上限阈值'), trigger: ['blur', 'change'] }],
  alarmLower: [{ validator: validateThreshold('报警下限阈值'), trigger: ['blur', 'change'] }],
  deviceCode: [{ required: true, message: '请输入设备数据编码', trigger: ['blur', 'change'] }],
  unit: [{ required: true, message: '请输入单位', trigger: ['blur', 'change'] }]
}

function displayValue(value) {
  if (value === '' || value === null || value === undefined) return '--'
  return value
}

// 阈值区间预览：将四个阈值映射到 0% ~ 100%
const previewStyle = computed(() => {
  const values = [form.warnLower, form.warnUpper, form.alarmLower, form.alarmUpper].map((v) => Number(v)).filter((v) => !Number.isNaN(v))
  if (!values.length) return { warn: { left: '0%', width: '0%' }, alarm: { left: '0%', width: '0%' } }
  const min = Math.min(...values)
  const max = Math.max(...values)
  const span = max - min || 1
  const pos = (v) => Math.max(0, Math.min(100, ((Number(v) - min) / span) * 100))
  const clamp = (v) => (Number.isNaN(Number(v)) || v === '' || v === null || v === undefined ? 0 : pos(v))
  const w1 = clamp(form.warnLower)
  const w2 = clamp(form.warnUpper)
  const a1 = clamp(form.alarmLower)
  const a2 = clamp(form.alarmUpper)
  return {
    warn: { left: `${Math.min(w1, w2)}%`, width: `${Math.abs(w2 - w1)}%` },
    alarm: { left: `${Math.min(a1, a2)}%`, width: `${Math.abs(a2 - a1)}%` }
  }
})

function selectEnvPoint(item) {
  selectedPosition.value = item
  Object.assign(form, createEmptyForm(), JSON.parse(JSON.stringify(item)))
  nextTick(() => envFormRef.value?.clearValidate())
}

function resetForm() {
  if (!selectedPosition.value) return
  selectEnvPoint(selectedPosition.value)
}

async function loadEnvData(preferId) {
  loading.value = true
  try {
    const data = await selectEnvMntData()
    envPoints.value = Array.isArray(data) ? data : []
    if (!envPoints.value.length) {
      selectedPosition.value = null
      Object.assign(form, createEmptyForm())
      return
    }
    const targetId = preferId ?? selectedPosition.value?.id
    const target = envPoints.value.find((item) => Number(item.id) === Number(targetId)) || envPoints.value[0]
    selectEnvPoint(target)
  } catch (error) {
    envPoints.value = []
    selectedPosition.value = null
    Object.assign(form, createEmptyForm())
  } finally {
    loading.value = false
  }
}

async function saveForm() {
  if (!envFormRef.value || !selectedPosition.value) return
  try {
    await envFormRef.value.validate()
  } catch (e) {
    ElMessage.warning('请填写所有必填字段')
    return
  }

  // 只提交需要保存的字段
  const requestData = {
    id: form.id,
    deviceCode: form.deviceCode.trim(),
    unit: form.unit.trim(),
    warnUpper: Number(form.warnUpper),
    warnLower: Number(form.warnLower),
    alarmUpper: Number(form.alarmUpper),
    alarmLower: Number(form.alarmLower)
  }

  saving.value = true
  try {
    const response = await updMsg(requestData)
    if (response && response.code === 0) {
      ElMessage.success('报警阈值保存成功')
      await loadEnvData(form.id)
    } else {
      ElMessage.error(response?.msg || '保存失败')
    }
  } catch (error) {
    // HTTP 异常已由请求拦截器统一提示
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadEnvData()
})
</script>

<style scoped>
.env-config-layout {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}
.env-list-card {
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 520px;
}
.env-list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 16px 18px;
  border-bottom: 1px solid #edf3f9;
}
.env-list-head h2 {
  margin: 0;
  font-size: 15px;
  font-weight: 800;
  color: #17324f;
}
.env-list-head p {
  margin: 4px 0 0;
  font-size: 12px;
  color: #90a3b7;
}
.env-list-count {
  min-width: 28px;
  height: 24px;
  padding: 0 8px;
  display: inline-grid;
  place-items: center;
  border-radius: 999px;
  background: #eaf3ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 700;
}
.env-list-body {
  flex: 1;
  padding: 10px;
  overflow-y: auto;
  max-height: 560px;
}
.env-list-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 11px;
  margin-bottom: 4px;
  border: 1px solid transparent;
  border-radius: 10px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s, box-shadow 0.15s;
}
.env-list-item:hover {
  background: #f4f9ff;
}
.env-list-item.active {
  background: linear-gradient(90deg, #eaf3ff, #f5faff);
  border-color: #cfe2fb;
  box-shadow: 0 8px 18px -16px rgba(37, 99, 235, 0.65);
}
.env-item-icon {
  flex: none;
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  background: #eef4fb;
  color: #7d95ad;
}
.env-item-icon svg {
  width: 17px;
  height: 17px;
}
.env-list-item.active .env-item-icon {
  background: #dbeafe;
  color: #2563eb;
}
.env-item-text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.env-item-name {
  font-size: 13.5px;
  font-weight: 600;
  color: #29445f;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.env-list-item.active .env-item-name {
  color: #1d4ed8;
  font-weight: 700;
}
.env-item-code {
  font-size: 11.5px;
  color: #93a5b9;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.env-item-arrow {
  flex: none;
  font-size: 16px;
  color: #c2d0df;
}
.env-list-item.active .env-item-arrow {
  color: #2563eb;
}
.env-list-tip {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  padding: 11px 14px;
  border-top: 1px solid #edf3f9;
  background: #fbfdff;
  font-size: 11.5px;
  color: #8ea2b7;
  line-height: 1.55;
}
.tip-dot {
  flex: none;
  width: 6px;
  height: 6px;
  margin-top: 5px;
  border-radius: 50%;
  background: #60a5fa;
}

.env-form-card {
  min-height: 520px;
  overflow: hidden;
}
.env-form-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  padding: 17px 20px;
  border-bottom: 1px solid #edf3f9;
  background: linear-gradient(180deg, #fbfdff, #fff);
}
.env-form-title {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}
.head-bar {
  width: 4px;
  height: 18px;
  margin-top: 3px;
  border-radius: 4px;
  background: linear-gradient(180deg, #38bdf8, #2563eb);
}
.env-form-title h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 800;
  color: #17324f;
}
.env-form-title p {
  margin: 5px 0 0;
  font-size: 12.5px;
  color: #879bb0;
}
.env-current-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 11px;
  border-radius: 9px;
  background: #f3f8ff;
  border: 1px solid #e0edfc;
  font-size: 12px;
  color: #6a839c;
}
.env-current-chip strong {
  color: #1d4ed8;
  font-weight: 700;
  font-family: Consolas, Monaco, monospace;
}
.env-form-body {
  padding: 20px 24px 24px;
  max-width: 820px;
}
.env-second-head {
  margin-top: 6px;
}
.req-label::before {
  content: '* ';
  color: #ef4444;
  font-weight: 700;
}
/* 统一由 .req-label 渲染必填星号，隐藏 Element Plus 自动追加的星号，避免出现双星号 */
.env-form-card :deep(.el-form-item.is-required:not(.is-no-asterisk) > .el-form-item__label::before) {
  content: none !important;
  display: none !important;
}
.unit-suffix {
  font-size: 12px;
  color: #93a5b9;
  padding-right: 2px;
}
.env-threshold-preview {
  margin: 4px 0 22px;
  padding: 14px 16px;
  border-radius: 11px;
  background: #f7faff;
  border: 1px solid #e6effa;
}
.preview-label {
  display: block;
  margin-bottom: 9px;
  font-size: 12px;
  font-weight: 600;
  color: #647c95;
}
.preview-track {
  height: 8px;
  border-radius: 999px;
  background: #e6eef8;
  overflow: hidden;
}
.preview-range {
  position: relative;
  height: 100%;
}
.range-edge {
  position: absolute;
  top: 0;
  height: 100%;
  border-radius: 999px;
  min-width: 2px;
}
.range-edge.warn {
  background: linear-gradient(90deg, #5eead4, #22c55e);
}
.range-edge.alarm {
  background: linear-gradient(90deg, #fbbf24, #f87171);
  top: 2px;
  height: 4px;
  opacity: 0.95;
}
.preview-values {
  display: flex;
  align-items: center;
  gap: 18px;
  flex-wrap: wrap;
  margin-top: 10px;
  font-size: 12px;
  color: #5f7891;
}
.preview-unit {
  margin-left: auto;
  color: #8da2b8;
}
.env-form-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-top: 18px;
  border-top: 1px solid #edf3f9;
}
.env-save-btn {
  min-width: 128px;
}
.env-form-empty {
  padding: 90px 20px;
  text-align: center;
  color: #93a5b9;
  font-size: 13px;
}
.env-form-empty p {
  margin: 0;
}

@media (max-width: 960px) {
  .env-config-layout {
    grid-template-columns: minmax(0, 1fr);
  }
  .env-list-card {
    min-height: 0;
  }
  .env-list-body {
    max-height: 280px;
  }
}
</style>