<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>AI风险识别与处理</h1>
        <p>汇总摄像头 AI 识别触发的安全报警，支持按设备、报警类型与时间范围检索，查看抓拍图像并登记处置结果</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag red plain">AI 风险预警</span>
        <button type="button" class="biz-btn biz-btn-soft" :disabled="loading" @click="loadVideoAIAlerts">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M20 11a8 8 0 1 0-2.3 6.3M20 5v6h-6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          {{ loading ? '刷新中...' : '刷新记录' }}
        </button>
      </div>
    </div>

    <!-- 筛选条件 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field" style="width: 172px">
          <label>设备编号</label>
          <input
            v-model.trim="filters.deviceNumber"
            type="text"
            placeholder="请输入设备编号"
            class="biz-input"
            data-testid="ai-alert-code-filter"
            @keyup.enter="searchDevices"
          />
        </div>
        <div class="biz-field" style="width: 178px">
          <label>报警类型</label>
          <select v-model="filters.alarmType" class="biz-select" data-testid="ai-alert-type-filter">
            <option value="">请选择报警类型</option>
            <option v-for="type in alarmTypes" :key="type.value" :value="type.value">{{ type.label }}</option>
          </select>
        </div>
        <div class="biz-field">
          <label>报警时间</label>
          <div class="biz-date-range">
            <input v-model="filters.startDate" type="date" class="biz-input" aria-label="报警开始日期" data-testid="ai-alert-start-date" />
            <span class="biz-date-sep">至</span>
            <input v-model="filters.endDate" type="date" class="biz-input" aria-label="报警结束日期" data-testid="ai-alert-end-date" />
          </div>
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" data-testid="ai-alert-search-btn" @click="searchDevices">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="ai-alert-reset-btn" @click="resetFilters">重置</button>
        </div>
      </div>
    </section>

    <!-- 报警记录表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          AI 风险报警记录
          <small>按报警时间倒序排列</small>
        </div>
        <div class="biz-table-meta">
          共 <strong>{{ pagination.total }}</strong> 条 · 本页未处理 <strong class="pending-num">{{ pendingCount }}</strong> 条
        </div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table striped ai-alert-table" data-testid="ai-alert-table">
          <thead>
            <tr>
              <th style="width: 40px">序号</th>
              <th style="width: 66px">设备编号</th>
              <th style="width: 124px">设备名称</th>
              <th style="width: 142px">报警时间</th>
              <th style="width: 94px">报警类型</th>
              <th>报警内容</th>
              <th style="width: 86px">处理人</th>
              <th style="width: 142px">处理时间</th>
              <th>处理内容</th>
              <th style="width: 76px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && alerts.length === 0">
              <td colspan="10">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>暂无 AI 风险报警记录，请调整筛选条件后重试</div>
                </div>
              </td>
            </tr>
            <tr
              v-for="(alert, index) in alerts"
              :key="alert.id"
              :class="{ 'pending-row': alert.handleState !== '1' }"
              :data-testid="`ai-alert-row-${alert.id}`"
            >
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td class="mono-cell">{{ alert.code || '--' }}</td>
              <td class="strong ellipsis" :title="alert.assetName">{{ alert.assetName || '--' }}</td>
              <td class="num time-cell">{{ alert.alertTime || '--' }}</td>
              <td>
                <span class="alert-type-tag">{{ getAlarmTypeLabel(alert.alertType) }}</span>
              </td>
              <td class="ellipsis body-cell" :title="alert.alertContent">{{ alert.alertContent || '--' }}</td>
              <td class="ellipsis" :title="alert.handleBy">{{ alert.handleBy || '--' }}</td>
              <td class="num time-cell">{{ alert.handleTime || '--' }}</td>
              <td class="ellipsis body-cell" :title="alert.handleContent">{{ alert.handleContent || '--' }}</td>
              <td>
                <div class="row-actions">
                  <button
                    type="button"
                    class="biz-btn-link"
                    :data-testid="`ai-alert-detail-${alert.id}`"
                    @click="viewDetails(alert)"
                  >详情</button>
                  <button
                    v-if="!alert.handleContent"
                    type="button"
                    class="biz-btn-link handle-link"
                    :data-testid="`ai-alert-handle-${alert.id}`"
                    @click="handleAlert(alert)"
                  >处理</button>
                </div>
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

    <!-- 报警详情弹窗 -->
    <el-dialog
      v-model="showDetailModal"
      class="biz-dialog"
      width="720px"
      append-to-body
      @closed="selectedAlert = null"
    >
      <template #header>
        <div>
          <div class="biz-dialog-title">报警详情</div>
          <p class="biz-dialog-sub">查看设备报警信息与 AI 识别抓拍图像</p>
        </div>
      </template>

      <div v-if="selectedAlert" class="detail-body" data-testid="ai-alert-detail-modal">
        <div class="detail-summary">
          <span class="alert-type-tag">{{ getAlarmTypeLabel(selectedAlert.alertType) }}</span>
          <span class="state-pill" :class="selectedAlert.handleState === '1' ? 'done' : 'pending'">
            <i class="state-dot"></i>{{ selectedAlert.handleState === '1' ? '已处理' : '未处理' }}
          </span>
          <span class="summary-time">{{ selectedAlert.alertTime || '--' }}</span>
        </div>

        <div class="detail-grid">
          <div class="detail-item">
            <label>设备编号</label>
            <div class="readonly-value">{{ selectedAlert.code || '--' }}</div>
          </div>
          <div class="detail-item">
            <label>设备名称</label>
            <div class="readonly-value">{{ selectedAlert.assetName || '--' }}</div>
          </div>
          <div class="detail-item">
            <label>报警时间</label>
            <div class="readonly-value">{{ selectedAlert.alertTime || '--' }}</div>
          </div>
          <div class="detail-item">
            <label>报警类型</label>
            <div class="readonly-value">{{ getAlarmTypeLabel(selectedAlert.alertType) }}</div>
          </div>
          <div class="detail-item span-2">
            <label>报警内容</label>
            <div class="readonly-value">{{ selectedAlert.alertContent || '--' }}</div>
          </div>
          <div class="detail-item span-2">
            <label>识别图像</label>
            <div class="snapshot-box">
              <img
                v-if="!imageFailed"
                :src="resolveAlertImage(selectedAlert)"
                :alt="`${getAlarmTypeLabel(selectedAlert.alertType)}识别图像`"
                class="snapshot-img"
                data-testid="ai-alert-snapshot"
                @error="imageFailed = true"
              />
              <div v-else class="snapshot-fallback">
                <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" stroke-width="1.5">
                  <rect x="3" y="5" width="18" height="14" rx="2" />
                  <path d="m4 16 5-4 4 3 3-2 4 3M8.5 9.5h.01" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
                <span>识别图像加载失败</span>
              </div>
              <div class="snapshot-caption">
                <span>AI 抓拍图像</span>
                <span>{{ selectedAlert.assetCode || selectedAlert.code }} · {{ selectedAlert.locationName || '施工现场' }}</span>
              </div>
            </div>
          </div>
        </div>

        <div v-if="selectedAlert.handleContent" class="handle-record">
          <div class="record-title">处置记录</div>
          <div class="record-row">
            <span class="record-label">处理人</span>
            <span class="record-value">{{ selectedAlert.handleBy || '--' }}</span>
            <span class="record-label" style="margin-left: 18px">处理时间</span>
            <span class="record-value">{{ selectedAlert.handleTime || '--' }}</span>
          </div>
          <div class="record-row">
            <span class="record-label">处理内容</span>
            <span class="record-value">{{ selectedAlert.handleContent }}</span>
          </div>
        </div>
      </div>

      <template #footer>
        <div class="biz-dialog-footer">
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="ai-alert-detail-close" @click="showDetailModal = false">关闭</button>
        </div>
      </template>
    </el-dialog>

    <!-- 报警处理弹窗 -->
    <el-dialog
      v-model="showHandleModal"
      class="biz-dialog"
      width="620px"
      :close-on-click-modal="false"
      append-to-body
      @closed="resetHandleState"
    >
      <template #header>
        <div>
          <div class="biz-dialog-title">处置报警</div>
          <p class="biz-dialog-sub">登记处理人与处理内容，提交后该条报警状态将更新为“已处理”</p>
        </div>
      </template>

      <div v-if="currentAlert" class="handle-context">
        <div class="context-row">
          <span class="context-label">设备名称</span>
          <span class="context-value">{{ currentAlert.assetName || '--' }}</span>
          <span class="alert-type-tag" style="margin-left: 6px">{{ getAlarmTypeLabel(currentAlert.alertType) }}</span>
        </div>
        <div class="context-row">
          <span class="context-label">报警内容</span>
          <span class="context-value">{{ currentAlert.alertContent || '--' }}</span>
        </div>
        <div class="context-row">
          <span class="context-label">报警时间</span>
          <span class="context-value">{{ currentAlert.alertTime || '--' }}</span>
          <span class="context-label" style="margin-left: 18px">设备编号</span>
          <span class="context-value">{{ currentAlert.code || '--' }}</span>
        </div>
      </div>

      <div class="handle-form" data-testid="ai-alert-handle-form">
        <div class="biz-form-item">
          <label><span class="req">*</span>处理人</label>
          <input
            v-model.trim="handleForm.handleBy"
            type="text"
            placeholder="请输入处理人姓名"
            class="biz-input"
            maxlength="20"
            data-testid="ai-alert-form-handleBy"
          />
          <p v-if="handleErrors.handleBy" class="biz-inline-error" data-testid="ai-alert-error-handleBy">{{ handleErrors.handleBy }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>处理内容</label>
          <textarea
            v-model.trim="handleForm.handleContent"
            rows="4"
            placeholder="请输入处理内容，如：已现场叫停作业并督促作业人员规范佩戴安全帽"
            class="biz-textarea"
            maxlength="300"
            data-testid="ai-alert-form-content"
          ></textarea>
          <p v-if="handleErrors.handleContent" class="biz-inline-error" data-testid="ai-alert-error-content">{{ handleErrors.handleContent }}</p>
        </div>
      </div>

      <template #footer>
        <div class="biz-dialog-footer">
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="ai-alert-handle-cancel" @click="closeHandleModal">取消</button>
          <button
            type="button"
            class="biz-btn biz-btn-primary"
            :disabled="saving"
            data-testid="ai-alert-handle-submit"
            @click="submitHandle"
          >
            {{ saving ? '提交中...' : '确认处理' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useStore } from 'vuex'
import DataPager from '@/components/DataPager.vue'
import { selectVideoAIAlert, updVideoAIAlert } from '@/api/video'

const store = useStore()

const alarmTypes = [
  { value: 1, label: '未戴安全帽' },
  { value: 2, label: '未穿安全衣' },
  { value: 3, label: '工作现场抽烟' },
  { value: 4, label: '夜间施工' },
  { value: 5, label: '工作现场明烟' },
  { value: 6, label: '工作现场明火' }
]

function createEmptyFilters() {
  return {
    deviceNumber: '',
    alarmType: '',
    startDate: '',
    endDate: ''
  }
}

function createEmptyHandleForm() {
  return {
    id: null,
    handleBy: '',
    handleContent: ''
  }
}

const filters = ref(createEmptyFilters())
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0
})

const alerts = ref([])
const loading = ref(false)
const saving = ref(false)
let requestSeq = 0

const showDetailModal = ref(false)
const selectedAlert = ref(null)
const imageFailed = ref(false)

const showHandleModal = ref(false)
const currentAlert = ref(null)
const handleForm = reactive(createEmptyHandleForm())
const handleErrors = reactive({})

const pendingCount = computed(() => alerts.value.filter((item) => item.handleState !== '1').length)

function isBlank(value) {
  return value === undefined || value === null || String(value).trim() === ''
}

function getAlarmTypeLabel(value) {
  const option = alarmTypes.find((item) => String(item.value) === String(value))
  return option ? option.label : '未知类型'
}

function mapAlert(item) {
  const code = item?.assetCode || item?.code || ''
  const hasHandled = !isBlank(item?.handleContent)
  return {
    id: item?.id,
    code,
    assetCode: code,
    assetName: item?.assetName || '',
    locationName: item?.locationName || '',
    alertTime: item?.alertTime || '',
    alertType: item?.alertType,
    alertContent: item?.alertContent || '',
    alertImg: item?.alertImg || '',
    handleState: String(item?.handleState ?? (hasHandled ? '1' : '0')) === '1' ? '1' : '0',
    handleBy: item?.handleBy || '',
    handleTime: item?.handleTime || '',
    handleContent: item?.handleContent || ''
  }
}

function resolveAlertImage(alert) {
  const raw = String(alert?.alertImg || '').trim()
  if (!raw) return ''
  if (/^(data:|https?:|blob:|\/)/i.test(raw)) return raw
  const host = store.state.imgShowRoad || import.meta.env.VITE_AI_IMAGE_BASE_URL || '192.168.69.94:8068'
  const base = /^https?:\/\//i.test(host) ? host : `http://${host}`
  return `${base.replace(/\/+$/, '')}/ai_image/${raw.replace(/^\/+/, '')}`
}

async function loadVideoAIAlerts() {
  const seq = ++requestSeq
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize
    }
    if (filters.value.deviceNumber) requestData.assetCode = filters.value.deviceNumber
    if (filters.value.alarmType !== '') requestData.alertType = filters.value.alarmType
    if (filters.value.startDate) requestData.startTime = `${filters.value.startDate} 00:00:00`
    if (filters.value.endDate) requestData.endTime = `${filters.value.endDate} 23:59:59`

    const response = await selectVideoAIAlert(requestData)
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
    alerts.value = records.map(mapAlert)
    pagination.total = total
    pagination.totalPages = Math.ceil(total / pagination.pageSize)
    if (pagination.currentPage > pagination.totalPages && pagination.totalPages > 0) {
      pagination.currentPage = pagination.totalPages
      await loadVideoAIAlerts()
    }
  } catch (error) {
    if (seq === requestSeq) {
      alerts.value = []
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

function searchDevices() {
  if (!validateDateRange()) return
  pagination.currentPage = 1
  loadVideoAIAlerts()
}

function resetFilters() {
  filters.value = createEmptyFilters()
  pagination.currentPage = 1
  loadVideoAIAlerts()
}

function goToPage(page) {
  if (page < 1 || page > pagination.totalPages) return
  pagination.currentPage = page
  loadVideoAIAlerts()
}

function viewDetails(alert) {
  selectedAlert.value = { ...alert }
  imageFailed.value = false
  showDetailModal.value = true
}

function clearHandleErrors() {
  Object.keys(handleErrors).forEach((key) => delete handleErrors[key])
}

watch(handleForm, () => {
  if (Object.keys(handleErrors).length) clearHandleErrors()
})

function handleAlert(alert) {
  clearHandleErrors()
  currentAlert.value = alert
  Object.assign(handleForm, {
    id: alert.id,
    handleBy: '',
    handleContent: ''
  })
  showHandleModal.value = true
}

function closeHandleModal() {
  showHandleModal.value = false
}

function resetHandleState() {
  currentAlert.value = null
  Object.assign(handleForm, createEmptyHandleForm())
  clearHandleErrors()
}

function validateHandleForm() {
  clearHandleErrors()
  let valid = true
  if (isBlank(handleForm.handleBy)) {
    handleErrors.handleBy = '处理人不能为空'
    valid = false
  }
  if (isBlank(handleForm.handleContent)) {
    handleErrors.handleContent = '处理内容不能为空'
    valid = false
  }
  return valid
}

async function submitHandle() {
  if (saving.value) return
  if (!validateHandleForm()) {
    ElMessage.warning('请填写完整的处理信息')
    return
  }
  if (handleForm.id === null || handleForm.id === undefined) {
    ElMessage.error('缺少报警记录 ID，无法提交')
    return
  }
  saving.value = true
  try {
    const response = await updVideoAIAlert({
      id: handleForm.id,
      handleBy: handleForm.handleBy.trim(),
      handleContent: handleForm.handleContent.trim()
    })
    if (response && response.code === 0) {
      ElMessage.success('报警已处理')
      showHandleModal.value = false
      await loadVideoAIAlerts()
    } else {
      ElMessage.error(response?.msg || '处理失败')
    }
  } catch (error) {
    // 请求异常已由请求拦截器统一提示
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadVideoAIAlerts()
})
</script>

<style scoped>
.pending-num {
  color: #b45309;
}
.ai-alert-table {
  width: 100%;
  min-width: 1150px;
  table-layout: fixed;
}
.ai-alert-table th,
.ai-alert-table td {
  padding-left: 8px;
  padding-right: 8px;
}
.ai-alert-table th {
  padding-top: 11px;
  padding-bottom: 11px;
  font-size: 12px;
}
.ai-alert-table td {
  padding-top: 9px;
  padding-bottom: 9px;
  font-size: 12.5px;
}
.mono-cell {
  color: #4b6580;
  font-family: Consolas, monospace;
  font-size: 11.5px;
  white-space: nowrap;
}
.ellipsis {
  white-space: normal;
  overflow: visible;
  word-break: break-word;
  overflow-wrap: anywhere;
}
.body-cell {
  color: #2b4762;
}
.time-cell {
  white-space: nowrap;
  color: #5a7189;
  font-variant-numeric: tabular-nums;
  font-size: 12px;
}
.alert-type-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 6px;
  background: #fee2e2;
  color: #b91c1c;
  font-size: 11.5px;
  font-weight: 700;
  line-height: 1.55;
  white-space: nowrap;
}
.ai-alert-table tbody tr.pending-row {
  background: #fffdf7;
}
.ai-alert-table tbody tr.pending-row:hover {
  background: #fff9eb;
}
.row-actions {
  display: flex;
  align-items: center;
  gap: 7px;
  white-space: nowrap;
}
.handle-link {
  color: #0f8a5f;
}
.handle-link:hover {
  color: #0b6e4b;
  background: #ecfdf5;
}

.detail-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.detail-summary {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 10px 13px;
  border: 1px solid #f3dfe0;
  border-radius: 10px;
  background: #fff9f9;
}
.summary-time {
  margin-left: auto;
  color: #8a9db1;
  font-size: 12px;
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
.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 16px;
}
.detail-item {
  min-width: 0;
}
.detail-item.span-2 {
  grid-column: span 2;
}
.detail-item > label {
  display: block;
  margin-bottom: 5px;
  color: #5f7891;
  font-size: 12px;
  font-weight: 600;
}
.readonly-value {
  min-height: 36px;
  padding: 8px 11px;
  border: 1px solid #e1ebf6;
  border-radius: 8px;
  background: #f8fbff;
  color: #24405d;
  font-size: 13px;
  line-height: 1.5;
  word-break: break-all;
}
.snapshot-box {
  overflow: hidden;
  border: 1px solid #dce8f5;
  border-radius: 10px;
  background: #0a1425;
}
.snapshot-img {
  display: block;
  width: 100%;
  height: 260px;
  object-fit: contain;
  background: #060d1a;
}
.snapshot-fallback {
  height: 230px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #7690ae;
  font-size: 12px;
  background: #0d1a2e;
}
.snapshot-caption {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 7px 11px;
  background: #13233a;
  color: #90a9c6;
  font-size: 11px;
}
.handle-record {
  padding: 11px 13px;
  border: 1px solid #e3ecf6;
  border-radius: 10px;
  background: #f8fbff;
}
.record-title {
  margin-bottom: 7px;
  color: #17324f;
  font-size: 12.5px;
  font-weight: 800;
}
.record-row {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 12px;
  line-height: 1.65;
}
.record-row + .record-row {
  margin-top: 4px;
}
.record-label {
  color: #8a9db1;
  white-space: nowrap;
}
.record-value {
  color: #2b4762;
  font-weight: 600;
  word-break: break-all;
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
.handle-form {
  display: flex;
  flex-direction: column;
}
</style>