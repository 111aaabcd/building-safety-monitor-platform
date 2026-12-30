<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>环境监测历史数据</h1>
        <p>按监测点名称与时间范围组合查询历史环境数据，自动标识超出报警上下限的异常监测值</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag blue plain">历史追溯</span>
      </div>
    </div>

    <!-- 筛选条件区域 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field grow" style="max-width: 320px">
          <label>监测点名称</label>
          <input
            v-model.trim="filters.pointName"
            type="text"
            placeholder="请输入监测点名称，如 PM2.5"
            class="biz-input"
            data-testid="history-name-filter"
            @keyup.enter="searchData"
          />
        </div>
        <div class="biz-field">
          <label>监测时间</label>
          <div class="biz-date-range">
            <input v-model="filters.startDate" type="date" class="biz-input" aria-label="开始日期" data-testid="history-start-date" />
            <span class="biz-date-sep">至</span>
            <input v-model="filters.endDate" type="date" class="biz-input" aria-label="结束日期" data-testid="history-end-date" />
          </div>
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" data-testid="history-search-btn" @click="searchData">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="history-reset-btn" @click="resetFilters">重置</button>
        </div>
      </div>
    </section>

    <!-- 数据表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          历史监测数据
          <small>按监测时间倒序排列</small>
        </div>
        <div class="biz-table-meta">共 <strong>{{ pagination.total }}</strong> 条记录</div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table striped history-table" data-testid="history-table">
          <thead>
            <tr>
              <th style="width: 64px">序号</th>
              <th>监测点编号</th>
              <th>监测点名称</th>
              <th>监测值</th>
              <th>单位</th>
              <th>报警上限</th>
              <th>报警下限</th>
              <th>监测时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && monitoringData.length === 0">
              <td colspan="8">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>暂无数据，请调整监测点名称或时间范围后重试</div>
                </div>
              </td>
            </tr>
            <tr v-for="(item, index) in monitoringData" :key="item.id ?? index" :class="{ 'row-alert': isAbnormal(item) }">
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td class="strong">{{ item.monitorPointCode || '--' }}</td>
              <td>{{ item.pointName || '--' }}</td>
              <td :class="getValueColor(item)">
                <span class="value-cell">{{ item.value }}</span>
                <span v-if="isAbnormal(item)" class="over-tag">超限</span>
              </td>
              <td>{{ item.unit || '--' }}</td>
              <td>{{ formatLimit(item.alarmUpper ?? item.upperLimit) }}</td>
              <td>{{ formatLimit(item.alarmLower ?? item.lowerLimit) }}</td>
              <td class="num time-cell">{{ item.monitorTime || '--' }}</td>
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import DataPager from '@/components/DataPager.vue'
import { selectEnvHisData } from '@/api/environmentMnt'

const filters = ref({
  pointName: '',
  startDate: '',
  endDate: ''
})

const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0
})

const monitoringData = ref([])
const loading = ref(false)

function parseNum(value) {
  if (value === '' || value === null || value === undefined) return NaN
  return parseFloat(value)
}

// 根据报警上下限判断监测值是否超限
function isAbnormal(item) {
  const value = parseNum(item.value)
  const upper = parseNum(item.alarmUpper ?? item.upperLimit)
  const lower = parseNum(item.alarmLower ?? item.lowerLimit)
  if (Number.isNaN(value)) return false
  const overUpper = !Number.isNaN(upper) && value > upper
  const belowLower = !Number.isNaN(lower) && value < lower
  return overUpper || belowLower
}

function getValueColor(item) {
  return isAbnormal(item) ? 'danger-text' : 'value-normal'
}

function formatLimit(value) {
  if (value === null || value === undefined || value === '') return '--'
  return value
}

async function loadEnvironmentalHistoryData() {
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize
    }
    if (filters.value.pointName) requestData.monitorPointName = filters.value.pointName
    if (filters.value.startDate) requestData.startTime = `${filters.value.startDate} 00:00:00`
    if (filters.value.endDate) requestData.endTime = `${filters.value.endDate} 23:59:59`

    const response = await selectEnvHisData(requestData)
    let records = []
    let total = 0
    if (response && Array.isArray(response.records)) {
      records = response.records
      total = Number(response.total) || 0
    } else if (Array.isArray(response)) {
      records = response
      total = response.length
    }
    monitoringData.value = records
    pagination.total = total
    pagination.totalPages = Math.ceil(total / pagination.pageSize)
    if (pagination.currentPage > pagination.totalPages && pagination.totalPages > 0) {
      pagination.currentPage = pagination.totalPages
      await loadEnvironmentalHistoryData()
    }
  } catch (error) {
    monitoringData.value = []
    pagination.total = 0
    pagination.totalPages = 0
  } finally {
    loading.value = false
  }
}

function validateDateRange() {
  if (filters.value.startDate && filters.value.endDate && filters.value.startDate > filters.value.endDate) {
    ElMessage.warning('开始日期不能晚于结束日期')
    return false
  }
  return true
}

function searchData() {
  if (!validateDateRange()) return
  pagination.currentPage = 1
  loadEnvironmentalHistoryData()
}

function resetFilters() {
  filters.value = {
    pointName: '',
    startDate: '',
    endDate: ''
  }
  pagination.currentPage = 1
  loadEnvironmentalHistoryData()
}

function goToPage(page) {
  if (page < 1 || page > pagination.totalPages) return
  pagination.currentPage = page
  loadEnvironmentalHistoryData()
}

onMounted(() => {
  loadEnvironmentalHistoryData()
})
</script>

<style scoped>
.history-table {
  min-width: 980px;
}
.value-cell {
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.value-normal {
  color: #1b3957;
}
.over-tag {
  display: inline-block;
  margin-left: 7px;
  padding: 1px 6px;
  border-radius: 5px;
  background: #feecec;
  color: #c81e1e;
  font-size: 10.5px;
  font-weight: 600;
  line-height: 1.6;
  vertical-align: 1px;
}
.history-table tbody tr.row-alert {
  background: #fffafa;
}
.history-table tbody tr.row-alert:hover {
  background: #fff5f5;
}
.time-cell {
  white-space: nowrap;
  color: #5a7189;
}
</style>