<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>自动喷淋记录</h1>
        <p>查询并追溯喷淋设备的启停历史记录，支持按操作类型、设备名称与时间范围组合筛选</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag green plain">运行追溯</span>
      </div>
    </div>

    <!-- 筛选条件区域 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field" style="width: 170px">
          <label>操作类型</label>
          <select v-model="searchForm.operationType" class="biz-select" data-testid="spray-record-type-filter">
            <option value="">请选择</option>
            <option value="0">启动</option>
            <option value="1">停止</option>
          </select>
        </div>
        <div class="biz-field grow" style="max-width: 260px">
          <label>设备名称</label>
          <input
            v-model.trim="searchForm.equipmentName"
            type="text"
            placeholder="请输入设备名称，如 雾炮机"
            class="biz-input"
            data-testid="spray-record-name-filter"
            @keyup.enter="handleSearch"
          />
        </div>
        <div class="biz-field">
          <label>操作时间</label>
          <div class="biz-date-range">
            <input v-model="searchForm.startDate" type="date" class="biz-input" aria-label="开始日期" data-testid="spray-record-start-date" />
            <span class="biz-date-sep">至</span>
            <input v-model="searchForm.endDate" type="date" class="biz-input" aria-label="结束日期" data-testid="spray-record-end-date" />
          </div>
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" data-testid="spray-record-search-btn" @click="handleSearch">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="spray-record-reset-btn" @click="handleReset">重置</button>
        </div>
      </div>
    </section>

    <!-- 数据表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          喷淋操作记录
          <small>按操作时间倒序排列，最新记录在前</small>
        </div>
        <div class="biz-table-meta">共 <strong>{{ pagination.total }}</strong> 条记录</div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table striped spray-record-table" data-testid="spray-record-table">
          <thead>
            <tr>
              <th style="width: 64px">序号</th>
              <th>设备名称</th>
              <th>设备位置</th>
              <th>操作类型</th>
              <th>操作原因</th>
              <th>操作时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && tableData.length === 0">
              <td colspan="6">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>暂无喷淋记录，请调整筛选条件后重试</div>
                </div>
              </td>
            </tr>
            <tr v-for="(item, index) in tableData" :key="item.id ?? index">
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td>
                <span class="cell-main">{{ item.assetName || '--' }}</span>
              </td>
              <td>{{ item.assetLocation || '--' }}</td>
              <td>
                <span class="op-type" :class="item.operationType == '0' ? 'op-start' : 'op-stop'">
                  <i class="op-dot"></i>{{ item.operationType == '0' ? '启动' : '停止' }}
                </span>
              </td>
              <td class="reason-cell">{{ item.operationReason || '--' }}</td>
              <td class="num time-cell">{{ item.operationTime || '--' }}</td>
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
import { selectSprayList } from '@/api/environmentMnt'

const searchForm = ref({
  operationType: '',
  equipmentName: '',
  startDate: '',
  endDate: ''
})

const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0
})

const tableData = ref([])
const loading = ref(false)

async function loadSprayRecordData() {
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize
    }
    if (searchForm.value.operationType !== '') requestData.operationType = searchForm.value.operationType
    if (searchForm.value.equipmentName) requestData.assetName = searchForm.value.equipmentName
    if (searchForm.value.startDate) requestData.startTime = `${searchForm.value.startDate} 00:00:00`
    if (searchForm.value.endDate) requestData.endTime = `${searchForm.value.endDate} 23:59:59`

    const response = await selectSprayList(requestData)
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
      await loadSprayRecordData()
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
  if (searchForm.value.startDate && searchForm.value.endDate && searchForm.value.startDate > searchForm.value.endDate) {
    ElMessage.warning('开始日期不能晚于结束日期')
    return false
  }
  return true
}

function handleSearch() {
  if (!validateDateRange()) return
  pagination.currentPage = 1
  loadSprayRecordData()
}

function handleReset() {
  searchForm.value = {
    operationType: '',
    equipmentName: '',
    startDate: '',
    endDate: ''
  }
  pagination.currentPage = 1
  loadSprayRecordData()
}

function goToPage(page) {
  if (page < 1 || page > pagination.totalPages) return
  pagination.currentPage = page
  loadSprayRecordData()
}

onMounted(() => {
  loadSprayRecordData()
})
</script>

<style scoped>
.spray-record-table {
  min-width: 960px;
}
.op-type {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 700;
  white-space: nowrap;
}
.op-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.op-start {
  color: #0f8a5f;
}
.op-stop {
  color: #dc2626;
}
.reason-cell {
  color: #4d6680;
}
.time-cell {
  white-space: nowrap;
  color: #5a7189;
  font-variant-numeric: tabular-nums;
}
</style>