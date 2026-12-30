<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>环境监测报警记录</h1>
        <p>查询环境监测点触发的报警与预警记录，跟踪处理状态并在线登记处理人、处理内容与处理总结</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag orange plain">报警处置</span>
      </div>
    </div>

    <!-- 筛选条件区域 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field" style="width: 170px">
          <label>监测类型</label>
          <select v-model="filters.alertType" class="biz-select" data-testid="alarm-type-filter">
            <option value="">请选择报警类型</option>
            <option value="1">报警</option>
            <option value="0">预警</option>
          </select>
        </div>
        <div class="biz-field">
          <label>报警时间</label>
          <div class="biz-date-range">
            <input v-model="filters.startTime" type="date" class="biz-input" aria-label="开始日期" data-testid="alarm-start-date" />
            <span class="biz-date-sep">至</span>
            <input v-model="filters.endTime" type="date" class="biz-input" aria-label="结束日期" data-testid="alarm-end-date" />
          </div>
        </div>
        <div class="biz-field" style="width: 170px">
          <label>处理状态</label>
          <select v-model="filters.handleState" class="biz-select" data-testid="alarm-state-filter">
            <option value="">请选择处理状态</option>
            <option value="0">未处理</option>
            <option value="1">已处理</option>
          </select>
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" data-testid="alarm-search-btn" @click="searchAlarms">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="alarm-reset-btn" @click="resetFilters">重置</button>
        </div>
      </div>
    </section>

    <!-- 数据表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          环境报警记录
          <small>仅展示环境监测类报警（monitorAlertType = 4）</small>
        </div>
        <div class="biz-table-meta">
          共 <strong>{{ pagination.total }}</strong> 条 · 待处理 <strong class="pending-num">{{ pendingCount }}</strong> 条
        </div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table striped alarm-table" data-testid="alarm-table">
          <thead>
            <tr>
              <th style="width: 56px">序号</th>
              <th style="width: 86px">监测类型</th>
              <th>报警内容</th>
              <th style="width: 78px">报警值</th>
              <th style="width: 74px">单位</th>
              <th style="width: 94px">报警上限值</th>
              <th style="width: 94px">报警下限值</th>
              <th style="width: 164px">报警时间</th>
              <th style="width: 98px">处理状态</th>
              <th style="width: 66px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && tableData.length === 0">
              <td colspan="10">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>暂无报警记录，请调整筛选条件后重试</div>
                </div>
              </td>
            </tr>
            <tr v-for="(alarm, index) in tableData" :key="alarm.id" :class="{ 'pending-row': alarm.handleState == '0' }">
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td>
                <span class="alarm-kind" :class="alarm.alarmType == '1' ? 'kind-alarm' : 'kind-warn'">
                  {{ alarm.alarmType == '1' ? '报警' : '预警' }}
                </span>
              </td>
              <td class="content-cell" :title="alarm.content">{{ alarm.content || '--' }}</td>
              <td class="num value-strong">{{ alarm.monitorData ?? '--' }}</td>
              <td>{{ alarm.unit || '--' }}</td>
              <td class="num">{{ formatValue(alarm.alarmUpper) }}</td>
              <td class="num">{{ formatValue(alarm.alarmLower) }}</td>
              <td class="num time-cell">{{ alarm.createTime || '--' }}</td>
              <td>
                <span class="state-pill" :class="alarm.handleState == '0' ? 'pending' : 'done'">
                  <i class="state-dot"></i>{{ alarm.handleState == '0' ? '未处理' : '已处理' }}
                </span>
              </td>
              <td>
                <button type="button" class="biz-btn-link" @click="handleAlarm(alarm)">处理</button>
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
          <p class="biz-dialog-sub">登记处理人、处理措施与处理结论，提交后该条报警状态将更新为“已处理”</p>
        </div>
      </template>

      <div v-if="currentAlarm" class="handle-context">
        <div class="context-row">
          <span class="context-label">报警内容</span>
          <span class="context-value">{{ currentAlarm.content || '--' }}</span>
        </div>
        <div class="context-row">
          <span class="context-label">报警值</span>
          <span class="context-value highlight">{{ currentAlarm.monitorData ?? '--' }} {{ currentAlarm.unit || '' }}</span>
          <span class="context-label" style="margin-left: 18px">报警时间</span>
          <span class="context-value">{{ currentAlarm.createTime || '--' }}</span>
        </div>
      </div>

      <div class="handle-form">
        <div class="biz-form-item">
          <label><span class="req">*</span>处理人</label>
          <input
            v-model.trim="handleForm.handleBy"
            type="text"
            placeholder="请输入处理人姓名"
            class="biz-input"
            maxlength="20"
            data-testid="alarm-form-handleBy"
          />
          <p v-if="handleErrors.handleBy" class="biz-inline-error">{{ handleErrors.handleBy }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>处理内容</label>
          <textarea
            v-model.trim="handleForm.handleMeasures"
            rows="3"
            placeholder="请输入处理内容，如：已开启喷淋降尘并通知现场负责人复核"
            class="biz-textarea"
            maxlength="300"
            data-testid="alarm-form-measures"
          ></textarea>
          <p v-if="handleErrors.handleMeasures" class="biz-inline-error">{{ handleErrors.handleMeasures }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>处理总结</label>
          <textarea
            v-model.trim="handleForm.handleConclu"
            rows="3"
            placeholder="请输入处理总结，如：PM10 浓度已回落至阈值范围内，现场恢复正常"
            class="biz-textarea"
            maxlength="300"
            data-testid="alarm-form-conclu"
          ></textarea>
          <p v-if="handleErrors.handleConclu" class="biz-inline-error">{{ handleErrors.handleConclu }}</p>
        </div>
      </div>

      <template #footer>
        <div class="biz-dialog-footer">
          <button type="button" class="biz-btn biz-btn-ghost" @click="closeHandleModal">取消</button>
          <button type="button" class="biz-btn biz-btn-primary" :disabled="saving" data-testid="alarm-form-save" @click="saveHandle">
            {{ saving ? '提交中...' : '确定' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import DataPager from '@/components/DataPager.vue'
import { selectEnvAlarmRecord, updHandleData } from '@/api/environmentMnt'

function createEmptyFilters() {
  return {
    alertType: '',
    startTime: '',
    endTime: '',
    handleState: ''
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

const showHandleModal = ref(false)
const currentAlarm = ref(null)
const handleForm = reactive(createEmptyHandleForm())
const handleErrors = reactive({})

const pendingCount = computed(() => tableData.value.filter((item) => item.handleState == '0').length)

function formatValue(value) {
  if (value === null || value === undefined || value === '') return '--'
  return value
}

function isBlank(value) {
  return value === undefined || value === null || String(value).trim() === ''
}

async function loadAlarmRecordData() {
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize,
      monitorAlertType: 4
    }
    if (filters.value.alertType !== '') requestData.alertType = filters.value.alertType
    if (filters.value.startTime) requestData.startTime = `${filters.value.startTime} 00:00:00`
    if (filters.value.endTime) requestData.endTime = `${filters.value.endTime} 23:59:59`
    if (filters.value.handleState !== '') requestData.handleState = filters.value.handleState

    const response = await selectEnvAlarmRecord(requestData)
    let records = []
    let total = 0
    if (response && Array.isArray(response.records)) {
      records = response.records
      total = Number(response.total) || 0
    } else if (Array.isArray(response)) {
      records = response
      total = response.length
    }
    tableData.value = records
    pagination.total = total
    pagination.totalPages = Math.ceil(total / pagination.pageSize)
    if (pagination.currentPage > pagination.totalPages && pagination.totalPages > 0) {
      pagination.currentPage = pagination.totalPages
      await loadAlarmRecordData()
    }
  } catch (error) {
    tableData.value = []
    pagination.total = 0
    pagination.totalPages = 0
  } finally {
    loading.value = false
  }
}

function validateDateRange() {
  if (filters.value.startTime && filters.value.endTime && filters.value.startTime > filters.value.endTime) {
    ElMessage.warning('开始日期不能晚于结束日期')
    return false
  }
  return true
}

function searchAlarms() {
  if (!validateDateRange()) return
  pagination.currentPage = 1
  loadAlarmRecordData()
}

function resetFilters() {
  filters.value = createEmptyFilters()
  pagination.currentPage = 1
  loadAlarmRecordData()
}

function goToPage(page) {
  if (page < 1 || page > pagination.totalPages) return
  pagination.currentPage = page
  loadAlarmRecordData()
}

function clearHandleErrors() {
  Object.keys(handleErrors).forEach((key) => delete handleErrors[key])
}

// 用户开始填写处理信息后，即时清除上一轮校验错误提示
watch(handleForm, () => {
  if (Object.keys(handleErrors).length) clearHandleErrors()
})

function handleAlarm(alarm) {
  currentAlarm.value = alarm
  clearHandleErrors()
  Object.assign(handleForm, {
    id: alarm.id,
    handleBy: alarm.handleBy || '',
    handleMeasures: alarm.handleMeasures || '',
    handleConclu: alarm.handleConclu || ''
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
  if (!handleForm.id && handleForm.id !== 0) {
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
      handleConclu: handleForm.handleConclu.trim()
    }
    const response = await updHandleData(payload)
    if (response && response.code === 0) {
      ElMessage.success('报警已处理')
      showHandleModal.value = false
      await loadAlarmRecordData()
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
  loadAlarmRecordData()
})
</script>

<style scoped>
.alarm-table {
  width: 100%;
  min-width: 1060px;
  table-layout: fixed;
}
.alarm-table th,
.alarm-table td {
  padding-left: 10px;
  padding-right: 10px;
}
.pending-num {
  color: #b45309;
}
.alarm-kind {
  display: inline-block;
  padding: 2px 9px;
  border-radius: 6px;
  font-size: 11.5px;
  font-weight: 700;
  white-space: nowrap;
}
.kind-alarm {
  color: #b91c1c;
  background: #feecec;
}
.kind-warn {
  color: #b45309;
  background: #fff3dc;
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
.alarm-table tbody tr.pending-row {
  background: #fffdf7;
}
.alarm-table tbody tr.pending-row:hover {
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