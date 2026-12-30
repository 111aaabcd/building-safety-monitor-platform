<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>喷淋任务</h1>
        <p>配置喷淋设备的定时与周期执行计划，支持按计划名称、启用状态筛选及任务的新增、编辑与删除</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag green plain">智能调度</span>
      </div>
    </div>

    <!-- 搜索区域 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field" style="width: 260px">
          <label>计划名称</label>
          <input
            v-model.trim="searchForm.planName"
            type="text"
            placeholder="请输入计划名称"
            class="biz-input"
            data-testid="spray-task-name-filter"
            @keyup.enter="handleSearch"
          />
        </div>
        <div class="biz-field" style="width: 190px">
          <label>启用状态</label>
          <select v-model="searchForm.status" class="biz-select" data-testid="spray-task-status-filter">
            <option value="">请选择启停状态</option>
            <option value="0">启动</option>
            <option value="1">停止</option>
          </select>
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" data-testid="spray-task-search-btn" @click="handleSearch">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="spray-task-reset-btn" @click="handleReset">重置</button>
          <button type="button" class="biz-btn biz-btn-primary" data-testid="spray-task-add-btn" @click="openEdit(null)">
            <svg viewBox="0 0 20 20" fill="none"><path d="M10 4.5v11M4.5 10h11" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            新增任务
          </button>
        </div>
      </div>
    </section>

    <!-- 数据表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          喷淋任务列表
          <small>按周期自动执行喷淋 / 雾炮设备</small>
        </div>
        <div class="biz-table-meta">共 <strong>{{ pagination.total }}</strong> 条任务</div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table striped spray-task-table" data-testid="spray-task-table">
          <thead>
            <tr>
              <th style="width: 64px">序号</th>
              <th>任务名称</th>
              <th>启动时间</th>
              <th>喷淋时长(分钟)</th>
              <th>执行周期</th>
              <th>执行周期单位</th>
              <th>启停状态</th>
              <th>下次执行时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && tableData.length === 0">
              <td colspan="9">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>暂无喷淋任务，点击右上角“新增任务”创建定时计划</div>
                </div>
              </td>
            </tr>
            <tr v-for="(item, index) in tableData" :key="item.id">
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td class="strong">{{ item.taskName }}</td>
              <td class="num">{{ formatDisplayTime(item.startTime) }}</td>
              <td class="num">{{ item.duration }}</td>
              <td class="num">{{ item.cycle }}</td>
              <td>{{ getCycleUnitLabel(item.cycleUnit) }}</td>
              <td>
                <span class="biz-tag" :class="item.isEnable === '0' ? 'green' : 'gray'">{{ item.isEnable === '0' ? '启动' : '停止' }}</span>
              </td>
              <td class="num">{{ formatDisplayTime(item.nextTime) }}</td>
              <td>
                <div class="link-actions">
                  <button type="button" class="biz-btn-link" @click="openEdit(item)">修改</button>
                  <button type="button" class="biz-btn-link danger" @click="handleDelete(item)">删除</button>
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

    <!-- 新增 / 编辑弹窗 -->
    <el-dialog
      v-model="showEditModal"
      class="biz-dialog"
      width="760px"
      :close-on-click-modal="false"
      append-to-body
      @closed="handleDialogClosed"
    >
      <template #header>
        <div>
          <div class="biz-dialog-title">
            {{ addFlag ? '新增喷淋任务' : '修改喷淋任务' }}
            <span class="mode-tag">{{ addFlag ? '新增模式' : '编辑模式' }}</span>
          </div>
          <p class="biz-dialog-sub">配置任务名称、启动时间、喷淋时长、执行周期及启停状态，带 * 为必填项</p>
        </div>
      </template>

      <div class="biz-form-grid">
        <div class="biz-form-item">
          <label><span class="req">*</span>任务名称</label>
          <input v-model.trim="editForm.taskName" type="text" class="biz-input" placeholder="请输入任务名称" maxlength="40" data-testid="spray-task-form-name" />
          <p v-if="errors.taskName" class="biz-inline-error">{{ errors.taskName }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>启动时间</label>
          <input v-model="editForm.startTime" type="datetime-local" class="biz-input" data-testid="spray-task-form-start" />
          <p v-if="errors.startTime" class="biz-inline-error">{{ errors.startTime }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>喷淋时长（分钟）</label>
          <input v-model="editForm.duration" type="number" min="1" class="biz-input" placeholder="请输入喷淋时长" data-testid="spray-task-form-duration" />
          <p v-if="errors.duration" class="biz-inline-error">{{ errors.duration }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>执行周期</label>
          <input v-model="editForm.cycle" type="number" min="1" class="biz-input" placeholder="请输入执行周期" data-testid="spray-task-form-cycle" />
          <p v-if="errors.cycle" class="biz-inline-error">{{ errors.cycle }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>执行周期单位</label>
          <select v-model="editForm.cycleUnit" class="biz-select" data-testid="spray-task-form-unit">
            <option value="">请选择周期单位</option>
            <option v-for="unit in cycleUnits" :key="unit.value" :value="unit.value">{{ unit.label }}</option>
          </select>
          <p v-if="errors.cycleUnit" class="biz-inline-error">{{ errors.cycleUnit }}</p>
        </div>
        <div class="biz-form-item">
          <label><span class="req">*</span>启停状态</label>
          <select v-model="editForm.isEnable" class="biz-select" data-testid="spray-task-form-status">
            <option value="">请选择状态</option>
            <option value="0">启动</option>
            <option value="1">停止</option>
          </select>
          <p v-if="errors.isEnable" class="biz-inline-error">{{ errors.isEnable }}</p>
        </div>
        <div class="biz-form-item span-2">
          <label><span class="req">*</span>下次执行时间</label>
          <input v-model="editForm.nextTime" type="datetime-local" class="biz-input" data-testid="spray-task-form-next" />
          <p v-if="errors.nextTime" class="biz-inline-error">{{ errors.nextTime }}</p>
        </div>
      </div>
      <div class="biz-form-tip">
        提示：启用后系统将按“执行周期 + 周期单位”自动计算下次执行时间；喷淋时长到达后自动关闭喷淋设备。
      </div>

      <template #footer>
        <div class="biz-dialog-footer">
          <button type="button" class="biz-btn biz-btn-ghost" @click="closeEditModal">取消</button>
          <button type="button" class="biz-btn biz-btn-primary" :disabled="saving" data-testid="spray-task-form-save" @click="saveEdit">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import DataPager from '@/components/DataPager.vue'
import { selectSprayData, addSprayData, delSprayData } from '@/api/environmentMnt'

const cycleUnits = [
  { value: 'MINUTES', label: '分钟' },
  { value: 'HOURS', label: '时' },
  { value: 'DAYS', label: '天' },
  { value: 'WEEKS', label: '周' },
  { value: 'MONTHS', label: '月' }
]
const cycleUnitMap = cycleUnits.reduce((map, item) => {
  map[item.value] = item.label
  return map
}, {})

function createEmptyForm() {
  return {
    id: null,
    taskName: '',
    startTime: '',
    duration: '',
    cycle: '',
    cycleUnit: '',
    isEnable: '',
    nextTime: ''
  }
}

// 创建/修改标识
const addFlag = ref(false)
const searchForm = ref({ planName: '', status: '' })
const tableData = ref([])
const loading = ref(false)
const saving = ref(false)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0
})

const showEditModal = ref(false)
const editForm = reactive(createEmptyForm())
const errors = reactive({})

function isBlank(value) {
  return value === undefined || value === null || String(value).trim() === ''
}

function getCycleUnitLabel(value) {
  return cycleUnitMap[value] || value || '--'
}

function formatDisplayTime(value) {
  if (!value) return '--'
  return String(value).replace('T', ' ').slice(0, 16)
}

// 服务端时间 "YYYY-MM-DD HH:mm:ss" -> datetime-local "YYYY-MM-DDTHH:mm"
function toLocalInput(value) {
  if (!value) return ''
  const text = String(value).replace(' ', 'T')
  return text.length >= 16 ? text.slice(0, 16) : text
}

// datetime-local "YYYY-MM-DDTHH:mm" -> 服务端时间 "YYYY-MM-DD HH:mm:ss"
function fromLocalInput(value) {
  if (!value) return ''
  let text = String(value).replace(/\//g, '-').replace('T', ' ').trim()
  if (text.length === 16) text += ':00'
  return text
}

function clearErrors() {
  Object.keys(errors).forEach((key) => delete errors[key])
}

// 用户修改任一字段时，即时清除上一轮校验留下的错误提示
watch(editForm, () => {
  if (Object.keys(errors).length) clearErrors()
})

function resetForm() {
  Object.assign(editForm, createEmptyForm())
  clearErrors()
}

async function loadSprayTaskData() {
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize
    }
    if (searchForm.value.planName) requestData.taskName = searchForm.value.planName
    if (searchForm.value.status !== '') requestData.isEnable = searchForm.value.status

    const response = await selectSprayData(requestData)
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
      await loadSprayTaskData()
    }
  } catch (error) {
    tableData.value = []
    pagination.total = 0
    pagination.totalPages = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.currentPage = 1
  loadSprayTaskData()
}

function handleReset() {
  searchForm.value = { planName: '', status: '' }
  pagination.currentPage = 1
  loadSprayTaskData()
}

function goToPage(page) {
  if (page < 1 || page > pagination.totalPages) return
  pagination.currentPage = page
  loadSprayTaskData()
}

function openEdit(item) {
  clearErrors()
  if (item) {
    addFlag.value = false
    Object.assign(editForm, createEmptyForm(), {
      ...JSON.parse(JSON.stringify(item)),
      startTime: toLocalInput(item.startTime),
      nextTime: toLocalInput(item.nextTime)
    })
  } else {
    addFlag.value = true
    Object.assign(editForm, createEmptyForm())
  }
  showEditModal.value = true
}

function closeEditModal() {
  showEditModal.value = false
}

function handleDialogClosed() {
  addFlag.value = false
  resetForm()
}

function validateForm() {
  clearErrors()
  const requiredFields = [
    { field: 'taskName', name: '任务名称' },
    { field: 'startTime', name: '启动时间' },
    { field: 'duration', name: '喷淋时长(分钟)' },
    { field: 'cycle', name: '执行周期' },
    { field: 'cycleUnit', name: '执行周期单位' },
    { field: 'isEnable', name: '启停状态' },
    { field: 'nextTime', name: '下次执行时间' }
  ]
  let valid = true
  for (const { field, name } of requiredFields) {
    if (isBlank(editForm[field])) {
      errors[field] = `${name}不能为空`
      valid = false
    }
  }
  if (!valid) {
    ElMessage.warning('请完善必填项后再保存')
    return false
  }
  if (Number(editForm.duration) <= 0) {
    errors.duration = '喷淋时长必须大于 0'
    ElMessage.warning('喷淋时长必须大于 0')
    return false
  }
  if (Number(editForm.cycle) <= 0) {
    errors.cycle = '执行周期必须大于 0'
    ElMessage.warning('执行周期必须大于 0')
    return false
  }
  return true
}

async function saveEdit() {
  if (!validateForm()) return
  const isAdd = addFlag.value
  const payload = {
    id: isAdd ? null : editForm.id,
    taskName: editForm.taskName.trim(),
    startTime: fromLocalInput(editForm.startTime),
    duration: Number(editForm.duration),
    cycle: Number(editForm.cycle),
    cycleUnit: editForm.cycleUnit,
    isEnable: String(editForm.isEnable),
    nextTime: fromLocalInput(editForm.nextTime)
  }

  saving.value = true
  try {
    const response = await addSprayData(payload)
    if (response && response.code === 0) {
      ElMessage.success(isAdd ? '喷淋任务新增成功' : '喷淋任务修改成功')
      showEditModal.value = false
      if (isAdd) pagination.currentPage = 1
      await loadSprayTaskData()
    } else {
      ElMessage.error(response?.msg || '保存失败')
    }
  } catch (error) {
    // HTTP 异常已由请求拦截器统一提示
  } finally {
    saving.value = false
  }
}

// 任务书要求：直接点击删除调用接口进行删除
async function handleDelete(item) {
  try {
    const response = await delSprayData(item.id)
    if (response && response.code === 0) {
      ElMessage.success('删除成功')
      if (tableData.value.length === 1 && pagination.currentPage > 1) {
        pagination.currentPage -= 1
      }
      await loadSprayTaskData()
    } else {
      ElMessage.error(response?.msg || '删除失败')
    }
  } catch (error) {
    // HTTP 异常已由请求拦截器统一提示
  }
}

onMounted(() => {
  loadSprayTaskData()
})
</script>

<style scoped>
.spray-task-table {
  min-width: 1060px;
}
.spray-task-table td .num {
  white-space: nowrap;
}
.biz-form-item.span-2 {
  grid-column: span 2;
}
@media (max-width: 760px) {
  .biz-form-item.span-2 {
    grid-column: auto;
  }
}
</style>