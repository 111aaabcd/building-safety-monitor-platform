<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>设备上下线记录</h1>
        <p>按设备名称、设备 ID 与监测时间范围检索设备在线、离线及维护状态变更记录，掌握现场设备联网情况</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag blue plain">运行记录</span>
      </div>
    </div>

    <!-- 筛选条件区域 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field" style="width: 220px">
          <label>设备名称</label>
          <input
            v-model.trim="filters.equipmentName"
            type="text"
            placeholder="请输入设备名称"
            class="biz-input"
            data-testid="offline-name-filter"
            @keyup.enter="searchData"
          />
        </div>
        <div class="biz-field" style="width: 190px">
          <label>设备 ID</label>
          <input
            v-model.trim="filters.equipmentId"
            type="text"
            placeholder="请输入设备 ID"
            class="biz-input"
            data-testid="offline-id-filter"
            @keyup.enter="searchData"
          />
        </div>
        <div class="biz-field">
          <label>监测时间</label>
          <div class="biz-date-range">
            <input v-model="filters.startDate" type="date" class="biz-input" aria-label="开始日期" data-testid="offline-start-date" />
            <span class="biz-date-sep">至</span>
            <input v-model="filters.endDate" type="date" class="biz-input" aria-label="结束日期" data-testid="offline-end-date" />
          </div>
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" data-testid="offline-search-btn" @click="searchData">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="offline-reset-btn" @click="resetFilters">重置</button>
        </div>
      </div>
    </section>

    <!-- 数据表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          设备上下线记录
          <small>按监测时间倒序排列</small>
        </div>
        <div class="biz-table-meta">共 <strong>{{ pagination.total }}</strong> 条记录</div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table striped offline-table" data-testid="offline-table">
          <thead>
            <tr>
              <th style="width: 72px">序号</th>
              <th>设备名称</th>
              <th>设备编号</th>
              <th>设备类型</th>
              <th style="width: 190px">监测时间</th>
              <th style="width: 120px">状态</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && tableData.length === 0">
              <td colspan="6">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>暂无设备上下线记录，请调整筛选条件后重试</div>
                </div>
              </td>
            </tr>
            <tr v-for="(item, index) in tableData" :key="item.id ?? index">
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td class="strong">{{ item.equipmentName || '--' }}</td>
              <td class="num">{{ item.equipmentCode || '--' }}</td>
              <td>{{ item.equipmentType || '--' }}</td>
              <td class="num time-cell">{{ item.monitorTime || '--' }}</td>
              <td>
                <span class="state-pill" :class="item.statusClass">
                  <i class="state-dot"></i>{{ item.status }}
                </span>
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import DataPager from '@/components/DataPager.vue'
import { selectOnOffLineData } from '@/api/equipment'

const STATUS_MAP = {
  1: { text: '在线', className: 'online' },
  0: { text: '离线', className: 'offline' },
  2: { text: '维护中', className: 'maintain' }
}

function createEmptyFilters() {
  return {
    equipmentName: '',
    equipmentId: '',
    startDate: '',
    endDate: ''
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
let requestSeq = 0

function mapRecord(item, index) {
  const statusCode = String(item?.status ?? '')
  const statusInfo = STATUS_MAP[statusCode] || { text: '未知', className: 'unknown' }
  return {
    id: item?.id ?? `${pagination.currentPage}-${index}`,
    equipmentName: item?.equipmentName || '',
    equipmentCode: item?.equipmentId || '',
    equipmentType: item?.typeName || '',
    monitorTime: item?.monitorTime || '',
    statusCode,
    status: statusInfo.text,
    statusClass: statusInfo.className
  }
}

async function loadEquipmentData() {
  const seq = ++requestSeq
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize
    }
    if (filters.value.equipmentName) requestData.equipmentName = filters.value.equipmentName
    if (filters.value.equipmentId) requestData.equipmentId = filters.value.equipmentId
    if (filters.value.startDate) requestData.startTime = `${filters.value.startDate} 00:00:00`
    if (filters.value.endDate) requestData.endTime = `${filters.value.endDate} 23:59:59`

    const response = await selectOnOffLineData(requestData)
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
      await loadEquipmentData()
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

function searchData() {
  if (!validateDateRange()) return
  pagination.currentPage = 1
  loadEquipmentData()
}

function resetFilters() {
  filters.value = createEmptyFilters()
  pagination.currentPage = 1
  loadEquipmentData()
}

function goToPage(page) {
  if (page < 1 || page > pagination.totalPages) return
  pagination.currentPage = page
  loadEquipmentData()
}

onMounted(() => {
  loadEquipmentData()
})
</script>

<style scoped>
.offline-table {
  width: 100%;
  min-width: 820px;
}
.offline-table th,
.offline-table td {
  padding-left: 14px;
  padding-right: 14px;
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
.state-pill.online {
  color: #0f8a5f;
  background: #dcfce7;
}
.state-pill.offline {
  color: #b91c1c;
  background: #feecec;
}
.state-pill.maintain {
  color: #a16207;
  background: #fef3c7;
}
.state-pill.unknown {
  color: #64748b;
  background: #eef2f7;
}
</style>