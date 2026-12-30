<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>监测报警记录</h1>
        <p>汇总监测点、塔吊与升降机触发的设备报警，支持按报警类型、时间范围、设备名称与处理状态筛选并在线登记处理结果</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag orange plain">报警处置</span>
      </div>
    </div>

    <!-- 筛选条件区域 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field" style="width: 168px">
          <label>报警类型</label>
          <select v-model="filters.alarmType" class="biz-select" data-testid="equip-alarm-type-filter">
            <option value="">请选择报警类型</option>
            <option value="1">监测点报警</option>
            <option value="2">塔吊报警</option>
            <option value="3">升降机报警</option>
          </select>
        </div>
        <div class="biz-field">
          <label>报警时间</label>
          <div class="biz-date-range">
            <input v-model="filters.startDate" type="date" class="biz-input" aria-label="开始日期" data-testid="equip-alarm-start-date" />
            <span class="biz-date-sep">至</span>
            <input v-model="filters.endDate" type="date" class="biz-input" aria-label="结束日期" data-testid="equip-alarm-end-date" />
          </div>
        </div>
        <div class="biz-field" style="width: 178px">
          <label>设备名称</label>
          <input
            v-model.trim="filters.deviceName"
            type="text"
            placeholder="请输入设备名称"
            class="biz-input"
            data-testid="equip-alarm-device-filter"
            @keyup.enter="searchAlarms"
          />
        </div>
        <div class="biz-field" style="width: 156px">
          <label>处理状态</label>
          <select v-model="filters.status" class="biz-select" data-testid="equip-alarm-state-filter">
            <option value="">请选择处理状态</option>
            <option value="0">未处理</option>
            <option value="1">已处理</option>
          </select>
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" data-testid="equip-alarm-search-btn" @click="searchAlarms">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="equip-alarm-reset-btn" @click="resetFilters">重置</button>
        </div>
      </div>
    </section>

    <!-- 数据表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          设备报警记录
          <small>按报警时间倒序排列</small>
        </div>
        <div class="biz-table-meta">
          共 <strong>{{ pagination.total }}</strong> 条 · 本页待处理 <strong class="pending-num">{{ pendingCount }}</strong> 条
        </div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table striped equip-alarm-table" data-testid="equip-alarm-table">
          <thead>
            <tr>
              <th style="width: 48px">序号</th>
              <th style="width: 126px">设备名称</th>
              <th style="width: 104px">报警类型</th>
              <th>报警内容</th>
              <th style="width: 76px">报警值</th>
              <th style="width: 56px">单位</th>
              <th style="width: 92px">报警上限值</th>
              <th style="width: 92px">报警下限值</th>
              <th style="width: 152px">报警时间</th>
              <th style="width: 88px">处理状态</th>
              <th style="width: 64px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && tableData.length === 0">
              <td colspan="11">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>暂无报警记录，请调整筛选条件后重试</div>
                </div>
              </td>
            </tr>
            <tr
              v-for="(alarm, index) in tableData"
              :key="alarm.id"
              :class="{ 'pending-row': alarm.handleState === '0' }"
              :data-testid="`equip-alarm-row-${alarm.id}`"
            >
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td class="strong ellipsis" :title="alarm.deviceName">{{ alarm.deviceName || '--' }}</td>
              <td>
                <span class="alarm-kind" :class="alarm.typeClass">{{ alarm.alarmTypeText }}</span>
              </td>
              <td class="content-cell" :title="alarm.content">{{ alarm.content || '--' }}</td>
              <td class="num value-strong">{{ formatValue(alarm.value) }}</td>
              <td>{{ alarm.unit || '--' }}</td>
              <td class="num">{{ formatValue(alarm.upperLimit) }}</td>
              <td class="num">{{ formatValue(alarm.lowerLimit) }}</td>
              <td class="num time-cell">{{ alarm.time || '--' }}</td>
              <td>
                <span class="state-pill" :class="alarm.handleState === '1' ? 'done' : 'pending'">
                  <i class="state-dot"></i>{{ alarm.status }}
                </span>
              </td>
              <td>
                <button
                  v-if="alarm.handleState !== '1'"
                  type="button"
                  class="biz-btn-link"
                  :data-testid="`equip-alarm-handle-${alarm.id}`"
                  @click="handleAlarm(alarm)"
                >
                  处理
                </button>
                <span v-else class="done-dash">--</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <DataPager
        :current-page="pagination.currentPage"
        :page-size="pagination.pageSize"
        :total="pagination.total"
        :total-pages="pagination.totalPages"
        @change="goToPage"
      />
    </section>

    <!-- 报警处理弹窗 -->
    <el-dialog
      v-model="showHandleModal"
      class="biz-dialog"
      width="640px"
      :close-on-click-modal="false"
      append-to-body
      @closed="resetHandleState"
    >
      <template #header>
        <div>
          <div class="biz-dialog-title">处理报警</div>
          <p class="biz-dialog-sub">登记处理人、处理内容与处理总结，提交后该条报警状态将更新为“已处理”</p>
        </div>
      </template>

      <div v-if="currentAlarm" class="handle-context">
        <div class="context-row">
          <span class="context-label">设备名称</span>
          <span class="context-value">{{ currentAlarm.deviceName || '--' }}</span>
          <span class="alarm-kind" :class="currentAlarm.typeClass" style="margin-left: 6px">{{ currentAlarm.alarmTypeText }}</span>
        </div>
        <div class="context-row">
          <span class="context-label">报警内容</span>
          <span class="context-value">{{ currentAlarm.content || '--' }}</span>
        </div>
        <div class="context-row">
          <span class="context-label">报警值</span>
          <span class="context-value highlight">{{ formatValue(currentAlarm.value) }} {{ currentAlarm.unit || '' }}</span>
          <span class="context-label" style="margin-left: 18px">报警时间</span>
          <span class="context-value">{{ currentAlarm.time || '--' }}</span>
        </div>
      </div>

      <div class="handle-form" data-testid="equip-alarm-form">
        <div class="biz-form-item">
          <label><span class="req">*</span>处理人</label>
          <input
            v-model.trim="handleForm.handleBy"
            type="text"
            placeholder="请输入处理人姓名"
            class="biz-input"
            maxlength="20"
            data-testid="equip-alarm-form-handleBy"
          />
          <p v-if="handleErrors.handleBy" class="biz-inline-error" data-testid="equip-alarm-error-handleBy">{{ handleErrors.handleBy }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>处理内容</label>
          <textarea
            v-model.trim="handleForm.handleMeasures"
            rows="3"
            placeholder="请输入处理内容，如：已通知现场负责人核查支撑体系并安排复测"
            class="biz-textarea"
            maxlength="300"
            data-testid="equip-alarm-form-measures"
          ></textarea>
          <p v-if="handleErrors.handleMeasures" class="biz-inline-error" data-testid="equip-alarm-error-measures">{{ handleErrors.handleMeasures }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>处理总结</label>
          <textarea
            v-model.trim="handleForm.handleConclu"
            rows="3"
            placeholder="请输入处理总结，如：复测数据已恢复至正常范围，设备运行正常"
            class="biz-textarea"
            maxlength="300"
            data-testid="equip-alarm-form-conclu"
          ></textarea>
          <p v-if="handleErrors.handleConclu" class="biz-inline-error" data-testid="equip-alarm-error-conclu">{{ handleErrors.handleConclu }}</p>
        </div>
      </div>

      <template #footer>
        <div class="biz-dialog-footer">
          <button type="button" class="biz-btn biz-btn-ghost" @click="closeHandleModal">取消</button>
          <button
            type="button"
            class="biz-btn biz-btn-primary"
            :disabled="saving"
            data-testid="equip-alarm-form-save"
            @click="saveHandle"
          >
            {{ saving ? '提交中...' : '确定' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import DataPager from '@/components/DataPager.vue'
import { selectAlarmData, updAlertHandleMsg } from '@/api/equipment'

const ALARM_TYPE_MAP = {
  1: { text: '监测点报警', className: 'kind-monitor' },
  2: { text: '塔吊报警', className: 'kind-tower' },
  3: { text: '升降机报警', className: 'kind-lift' }
}

function createEmptyFilters() {
  return {
    alarmType: '',
    startDate: '',
    endDate: '',
    deviceName: '',
    status: ''
  }
}

function createEmptyHandleForm() {
  return {
    id: null,
    handleBy: '',
    handleMeasures: '',
    handleConclu: ''
  }
}

const filters = ref(createEmptyFilters())
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0
})

const tableData = ref([])
const loading = ref(false)
const saving = ref(false)
let requestSeq = 0

const showHandleModal = ref(false)
const currentAlarm = ref(null)
const handleForm = reactive(createEmptyHandleForm())
const handleErrors = reactive({})

const pendingCount = computed(() => tableData.value.filter((item) => item.handleState === '0').length)

function formatValue(value) {
  if (value === null || value === undefined || value === '') return '--'
  return value
}

function isBlank(value) {
  return value === undefined || value === null || String(value).trim() === ''
}

function mapRecord(item) {
  const typeCode = String(item?.monitorAlertType ?? '')
  const typeInfo = ALARM_TYPE_MAP[typeCode] || { text: typeCode || '--', className: 'kind-other' }
  const handleState = String(item?.handleState ?? '0') === '1' ? '1' : '0'
  return {
    id: item?.id,
    deviceName: item?.assetName || '',
    alarmTypeCode: typeCode,
    alarmTypeText: typeInfo.text,
    typeClass: typeInfo.className,
    content: item?.content || '',
    value: item?.monitorData ?? '',
    unit: item?.unit || '',
    upperLimit: item?.upperValue ?? '',
    lowerLimit: item?.lowerValue ?? '',
    time: item?.createTime || '',
    handleState,
    status: handleState === '1' ? '已处理' : '未处理'
  }
}

async function loadAlarmData() {
  const seq = ++requestSeq
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize
    }
    if (filters.value.alarmType !== '') requestData.monitorAlertType = filters.value.alarmType
    if (filters.value.deviceName) requestData.assetName = filters.value.deviceName
    if (filters.value.status !== '') requestData.handleState = filters.value.status
    if (filters.value.startDate) requestData.startTime = `${filters.value.startDate} 00:00:00`
    if (filters.value.endDate) requestData.endTime = `${filters.value.endDate} 23:59:59`

    const response = await selectAlarmData(requestData)
    if (seq !== requestSeq) return

    let records = []
    let total = 0
    if (response && Array.isArray(response.records)) {
      records = response.records
      total = Number(response.total) || 0
    } else if (Array.isArray(response)) {
      records = response
      total = response.length
    }
    tableData.value = records.map(mapRecord)
    pagination.total = total
    pagination.totalPages = Math.ceil(total / pagination.pageSize)
    if (pagination.currentPage > pagination.totalPages && pagination.totalPages > 0) {
      pagination.currentPage = pagination.totalPages
      await loadAlarmData()
    }
  } catch (error) {
    if (seq === requestSeq) {
      tableData.value = []
      pagination.total = 0
      pagination.totalPages = 0
    }
  } finally {
    if (seq === requestSeq) loading.value = false
  }
}

function validateDateRange() {
  if (filters.value.startDate && filters.value.endDate && filters.value.startDate > filters.value.endDate) {
    ElMessage.warning('开始日期不能晚于结束日期')
    return false
  }
  return true
}

function searchAlarms() {
  if (!validateDateRange()) return
  pagination.currentPage = 1
  loadAlarmData()
}

function resetFilters() {
  filters.value = createEmptyFilters()
  pagination.currentPage = 1
  loadAlarmData()
}

function goToPage(page) {
  if (page < 1 || page > pagination.totalPages) return
  pagination.currentPage = page
  loadAlarmData()
}

function clearHandleErrors() {
  Object.keys(handleErrors).forEach((key) => delete handleErrors[key])
}

// 用户开始填写处理信息后即时清除上一轮校验错误
watch(handleForm, () => {
  if (Object.keys(handleErrors).length) clearHandleErrors()
})

function handleAlarm(alarm) {
  currentAlarm.value = alarm
  clearHandleErrors()
  Object.assign(handleForm, {
    id: alarm.id,
    handleBy: '',
    handleMeasures: '',
    handleConclu: ''
  })
  showHandleModal.value = true
}

function closeHandleModal() {
  showHandleModal.value = false
}

function resetHandleState() {
  currentAlarm.value = null
  Object.assign(handleForm, createEmptyHandleForm())
  clearHandleErrors()
}

function saveHandle() {
  if (saving.value) return
  clearHandleErrors()
  const checked = [
    { field: 'handleBy', name: '处理人' },
    { field: 'handleMeasures', name: '处理内容' },
    { field: 'handleConclu', name: '处理总结' }
  ]
  let valid = true
  for (const { field, name } of checked) {
    if (isBlank(handleForm[field])) {
      handleErrors[field] = `${name}不能为空`
      valid = false
    }
  }
  if (!valid) {
    ElMessage.warning('请填写完整的处理信息')
    return
  }
  if (handleForm.id === null || handleForm.id === undefined) {
    ElMessage.error('缺少报警记录 ID，无法提交')
    return
  }
  return submitHandle()
}

async function submitHandle() {
  saving.value = true
  try {
    const payload = {
      id: handleForm.id,
      handleBy: handleForm.handleBy.trim(),
      handleMeasures: handleForm.handleMeasures.trim(),
      handleConclu: handleForm.handleConclu.trim(),
      handleState: '1'
    }
    const response = await updAlertHandleMsg(payload)
    if (response && response.code === 0) {
      ElMessage.success('报警已处理')
      showHandleModal.value = false
      await loadAlarmData()
    } else {
      ElMessage.error(response?.msg || '处理失败')
    }
  } catch (error) {
    // HTTP 异常已由请求拦截器统一提示
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadAlarmData()
})
</script>

<style scoped>
.equip-alarm-table {
  width: 100%;
  min-width: 1140px;
  table-layout: fixed;
}
.equip-alarm-table th,
.equip-alarm-table td {
  padding-left: 8px;
  padding-right: 8px;
}
.pending-num {
  color: #b45309;
}
.ellipsis {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.alarm-kind {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 11.5px;
  font-weight: 700;
  white-space: nowrap;
}
.kind-monitor {
  color: #1d4ed8;
  background: #e8f1ff;
}
.kind-tower {
  color: #b45309;
  background: #fff3dc;
}
.kind-lift {
  color: #7c3aed;
  background: #f1ebff;
}
.kind-other {
  color: #64748b;
  background: #eef2f7;
}
.content-cell {
  color: #2b4762;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.value-strong {
  font-weight: 700;
  color: #17324f;
}
.time-cell {
  white-space: nowrap;
  color: #5a7189;
  font-variant-numeric: tabular-nums;
}
.state-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 9px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 700;
  white-space: nowrap;
}
.state-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.state-pill.pending {
  color: #a16207;
  background: #fef3c7;
}
.state-pill.done {
  color: #0f8a5f;
  background: #dcfce7;
}
.done-dash {
  color: #a8b8c9;
}
.equip-alarm-table tbody tr.pending-row {
  background: #fffdf7;
}
.equip-alarm-table tbody tr.pending-row:hover {
  background: #fff9eb;
}

.handle-context {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 18px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f7fafd;
  border: 1px solid #e6eff8;
}
.context-row {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 12.5px;
  line-height: 1.6;
}
.context-label {
  color: #8a9db1;
  white-space: nowrap;
}
.context-value {
  color: #2b4762;
  font-weight: 600;
  word-break: break-all;
}
.context-value.highlight {
  color: #c2410c;
}
.handle-form {
  display: flex;
  flex-direction: column;
}
</style>