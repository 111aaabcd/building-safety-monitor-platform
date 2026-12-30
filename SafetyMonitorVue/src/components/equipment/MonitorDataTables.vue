<template>
  <div class="monitor-tables">
    <!-- 实时监测数据 -->
    <section class="panel-card">
      <div class="panel-head">
        <span class="bar"></span>
        <h3>实时监测数据</h3>
        <span class="panel-sub">{{ assetName || '当前设备' }}</span>
      </div>
      <div class="table-body">
        <table class="mon-table" data-testid="monitor-table">
          <thead>
            <tr>
              <th>监测项名称</th>
              <th class="col-value">采集值</th>
              <th class="col-unit">单位</th>
              <th class="col-time">监测时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="monitorList.length === 0">
              <td colspan="4">
                <div class="empty-cell">暂无实时监测数据</div>
              </td>
            </tr>
            <tr v-for="item in monitorList" :key="item.id ?? item.name">
              <td class="name-cell" :title="item.name">{{ item.name }}</td>
              <td class="value-cell" :class="`state-${getValueState(item)}`" :data-state="getValueState(item)">
                {{ formatValue(item.value) }}
              </td>
              <td class="unit-cell">{{ item.unit || '--' }}</td>
              <td class="time-cell" :title="item.time">{{ formatClock(item.time, 'second') }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- 沉降数据 -->
    <section class="panel-card settlement-card">
      <div class="panel-head">
        <span class="bar"></span>
        <h3>沉降数据</h3>
        <span class="panel-sub">最近 {{ settlementList.length }} 次采样</span>
      </div>
      <div class="table-body">
        <table class="mon-table settlement-table" data-testid="settlement-table">
          <thead>
            <tr>
              <th>时间</th>
              <th class="col-settlement">沉降量(mm)</th>
              <th class="col-status">状态</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="settlementList.length === 0">
              <td colspan="3">
                <div class="empty-cell">暂无沉降监测数据</div>
              </td>
            </tr>
            <tr v-for="(item, index) in settlementList" :key="item[0] ?? index">
              <td class="time-cell" :title="formatFullTime(item[0])">{{ formatClock(item[0], timeFormat) }}</td>
              <td class="settle-value">{{ formatNumber(item[1]) }}</td>
              <td>
                <span class="status-pill" :class="`status-${settlementState(item[1])}`">
                  <i class="status-dot"></i>{{ getSettlementStatus(item[1]) }}
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<script setup>
import {
  getMonitorValueState,
  getSettlementState,
  getSettlementStatus
} from '@/utils/monitorData'

defineProps({
  monitorList: { type: Array, default: () => [] },
  settlementList: { type: Array, default: () => [] },
  timeFormat: { type: String, default: 'second' },
  assetName: { type: String, default: '' }
})

function pad(n) {
  return String(n).padStart(2, '0')
}

function parseTime(value) {
  if (value === null || value === undefined || value === '') return new Date(NaN)
  if (value instanceof Date) return value
  if (typeof value === 'number') return new Date(value)
  const normalized = String(value).replace(/^(\d{4})-(\d{2})-(\d{2})\s+/, '$1/$2/$3 ')
  return new Date(normalized)
}

function formatClock(value, mode = 'second') {
  const date = parseTime(value)
  if (Number.isNaN(date.getTime())) return '--'
  if (mode === 'minute') return `${pad(date.getHours())}:${pad(date.getMinutes())}`
  return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function formatFullTime(value) {
  const date = parseTime(value)
  if (Number.isNaN(date.getTime())) return '--'
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function formatNumber(value) {
  const num = Number(value)
  return Number.isFinite(num) ? num.toFixed(2) : '--'
}

function formatValue(value) {
  if (value === null || value === undefined || value === '') return '--'
  const num = Number(value)
  if (!Number.isFinite(num)) return String(value)
  return Number.isInteger(num) ? String(num) : num.toFixed(2)
}

// 监测值阈值状态：倾角/位移/轴力等越大越危险；设备电量越低越危险
function getValueState(item) {
  return getMonitorValueState(item)
}

function settlementState(value) {
  return getSettlementState(value)
}

function getSettlementStatusText(value) {
  return getSettlementStatus(value)
}
</script>

<style scoped>
.monitor-tables {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}
.panel-card {
  background: #fff;
  border: 1px solid #e4edf7;
  border-radius: 14px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  overflow: hidden;
  flex: 1;
  min-width: 0;
}
.panel-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 14px 8px;
  border-bottom: 1px solid #eef4fa;
}
.panel-head .bar {
  width: 4px;
  height: 16px;
  border-radius: 4px;
  background: linear-gradient(180deg, #38bdf8, #2563eb);
  flex: none;
}
.panel-head h3 {
  margin: 0;
  font-size: 13.5px;
  font-weight: 700;
  color: #17324f;
  white-space: nowrap;
}
.panel-sub {
  margin-left: auto;
  font-size: 10.5px;
  color: #8b9eb2;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.table-body {
  padding: 2px 12px 6px;
}
.mon-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
}
.mon-table th {
  padding: 6px 4px;
  font-size: 10.5px;
  font-weight: 600;
  color: #8b9eb2;
  text-align: left;
  border-bottom: 1px solid #eaf1f8;
  white-space: nowrap;
}
.mon-table td {
  padding: 6px 4px;
  font-size: 12px;
  color: #2b4762;
  border-bottom: 1px solid #f0f5fa;
  vertical-align: middle;
}
.mon-table tbody tr:last-child td {
  border-bottom: none;
}
.mon-table tbody tr:nth-child(even) {
  background: #f8fbff;
}
.mon-table tbody tr:hover {
  background: #f1f7ff;
}
.mon-table .col-value {
  width: 58px;
  text-align: right;
}
.mon-table .col-unit {
  width: 38px;
  padding-left: 8px;
}
.mon-table .col-time {
  width: 70px;
  text-align: right;
}
.mon-table .col-settlement {
  width: 92px;
  text-align: right;
}
.mon-table .col-status {
  width: 68px;
  text-align: right;
}
.name-cell {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #38536e;
  font-weight: 600;
  padding-right: 8px !important;
}
.value-cell {
  text-align: right;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
  color: #17324f;
}
.value-cell.state-warning {
  color: #d98a00;
}
.value-cell.state-danger {
  color: #dc2626;
}
.unit-cell {
  color: #7c91a7;
  font-size: 11px !important;
  white-space: nowrap;
}
.time-cell {
  text-align: right;
  white-space: nowrap;
  color: #6c8299;
  font-variant-numeric: tabular-nums;
  font-size: 11px !important;
}
.settle-value {
  text-align: right;
  font-weight: 700;
  color: #284665;
  font-variant-numeric: tabular-nums;
}
.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 7px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 700;
  white-space: nowrap;
  float: right;
}
.status-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.status-normal {
  color: #0f8a5f;
  background: #e3f8ef;
}
.status-warning {
  color: #a16207;
  background: #fff4d6;
}
.status-danger {
  color: #c81e1e;
  background: #feecec;
}
.empty-cell {
  padding: 20px 0;
  text-align: center;
  color: #95a7b9;
  font-size: 12px;
}
</style>