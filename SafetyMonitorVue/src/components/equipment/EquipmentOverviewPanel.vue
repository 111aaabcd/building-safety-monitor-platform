<template>
  <div
    v-loading="loading && !loadedOnce"
    class="overview-panel"
    data-testid="equipment-overview-panel"
    :data-category="apiTypeId"
    element-loading-text="正在加载设备总览数据..."
  >
    <div class="overview-body">
      <!-- 左侧项目平面图 + 设备图标定位 -->
      <SitePlan
        :items="items"
        :selected-id="selectedId"
        :subtitle="planSubtitle"
        @select="handleMarkerClick"
      />

      <!-- 右侧统计 + 设备实时运行列表 -->
      <aside class="overview-side">
        <section class="side-card stat-card">
          <div class="side-head">
            <div class="head-left">
              <span class="head-bar"></span>
              <div>
                <h3>今日设备工作情况</h3>
                <p>{{ categoryLabel }} · 更新于 {{ updateTime || '--:--:--' }}</p>
              </div>
            </div>
            <button
              type="button"
              class="refresh-btn"
              :class="{ spinning: loading }"
              title="刷新设备数据"
              data-testid="overview-refresh-btn"
              @click="loadData(false)"
            >
              <svg viewBox="0 0 20 20" fill="none">
                <path d="M16 10a6 6 0 11-1.8-4.3M16 3.5v3.2h-3.2" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
          </div>

          <div class="stat-list">
            <!-- 在线设备 -->
            <div class="stat-row online-row">
              <span class="stat-icon blue">
                <svg viewBox="0 0 24 24" fill="none">
                  <rect x="3.5" y="5" width="17" height="12" rx="2.2" stroke="currentColor" stroke-width="1.7" />
                  <path d="M8 21h8M12 17v4M7 10.5h3l1.7-2.4 2.1 5 1.6-2.6H17" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </span>
              <div class="stat-block">
                <span class="stat-value">{{ overviewData.equipmentAssetsOnlineCount }}</span>
                <span class="stat-label">在线设备</span>
              </div>
              <span class="stat-divider"></span>
              <div class="stat-block">
                <span class="stat-value total">{{ overviewData.equipmentAssetsCount }}</span>
                <span class="stat-label">设备总数</span>
              </div>
            </div>

            <!-- 报警总数 -->
            <div class="stat-row">
              <span class="stat-icon red">
                <svg viewBox="0 0 24 24" fill="none">
                  <path d="M6 17V11a6 6 0 1112 0v6l1.6 2H4.4L6 17z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                  <path d="M10 20.5a2.2 2.2 0 004 0" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
                </svg>
              </span>
              <div class="stat-block">
                <span class="stat-value danger">{{ overviewData.alarmCount }}</span>
                <span class="stat-label">报警总数</span>
              </div>
              <div class="stat-extra">
                <span>昨日数据 <strong>{{ overviewData.alarmYesCount }}</strong></span>
                <span>同比过去30日 <strong :class="trendClass(overviewData.alarmGrowth)">{{ overviewData.alarmGrowth }}</strong></span>
              </div>
            </div>

            <!-- 预警总数 -->
            <div class="stat-row">
              <span class="stat-icon orange">
                <svg viewBox="0 0 24 24" fill="none">
                  <path d="M12 4.2l8.2 14.3H3.8L12 4.2z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                  <path d="M12 9.5v4.2M12 16.4v.2" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
                </svg>
              </span>
              <div class="stat-block">
                <span class="stat-value warn">{{ overviewData.warnCount }}</span>
                <span class="stat-label">预警总数</span>
              </div>
              <div class="stat-extra">
                <span>昨日数据 <strong>{{ overviewData.warnYesCount }}</strong></span>
                <span>同比过去30日 <strong :class="trendClass(overviewData.warnGrowth)">{{ overviewData.warnGrowth }}</strong></span>
              </div>
            </div>
          </div>
        </section>

        <section class="side-card list-card">
          <div class="side-head list-head">
            <div class="head-left">
              <span class="head-bar teal"></span>
              <div>
                <h3>设备实时运行列表</h3>
                <p>共 {{ items.length }} 台设备 · 在线 {{ onlineCount }} 台</p>
              </div>
            </div>
            <span class="live-pill"><i></i>实时</span>
          </div>

          <div class="device-table-wrap">
            <table class="device-table" data-testid="overview-device-table">
              <thead>
                <tr>
                  <th>设备名称</th>
                  <th>离线时间</th>
                  <th>状态</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="item in items"
                  :key="item.assetId"
                  :class="{ active: Number(selectedId) === Number(item.assetId) }"
                  @click="selectedId = item.assetId"
                >
                  <td>
                    <button type="button" class="device-link" @click.stop="handleMarkerClick(item)">
                      {{ item.assetName }}
                    </button>
                    <span class="device-code">{{ item.assetCode || '—' }}</span>
                  </td>
                  <td class="time-cell">
                    <span>{{ splitTime(item.offlineDate).date }}</span>
                    <span>{{ splitTime(item.offlineDate).time }}</span>
                  </td>
                  <td>
                    <span class="run-state" :class="item.status === '1' ? 'on' : 'off'">
                      <i></i>{{ item.status === '1' ? '运行' : '离线' }}
                    </span>
                  </td>
                </tr>
                <tr v-if="!loading && items.length === 0">
                  <td colspan="3">
                    <div class="list-empty">暂无接入设备</div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import SitePlan from './SitePlan.vue'
import { selectAllEquipData, selectEquipDataByType } from '@/api/equipment'

const props = defineProps({
  apiTypeId: {
    type: Number,
    default: 0
  },
  categoryLabel: {
    type: String,
    default: '全部设备'
  }
})

const router = useRouter()

const loading = ref(false)
const loadedOnce = ref(false)
const items = ref([])
const selectedId = ref(null)
const updateTime = ref('')

const overviewData = reactive({
  equipmentAssetsOnlineCount: 0,
  equipmentAssetsCount: 0,
  alarmCount: 0,
  alarmYesCount: 0,
  alarmGrowth: '0.00%',
  warnCount: 0,
  warnYesCount: 0,
  warnGrowth: '0.00%'
})

const onlineCount = computed(() => items.value.filter((item) => item.status === '1').length)
const planSubtitle = computed(() => {
  const label = props.apiTypeId ? props.categoryLabel : '全部机械设备'
  return `${label} · 实时定位 ${items.value.length} 台设备，点击图标查看设备分析`
})

let timer = null
let requestSeq = 0

function pad(n) {
  return String(n).padStart(2, '0')
}

function formatClock(date) {
  return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function splitTime(value) {
  const str = String(value || '').trim()
  if (!str) return { date: '--', time: '--:--:--' }
  const segments = str.split(' ')
  return { date: segments[0] || '--', time: segments[1] || '--:--:--' }
}

function trendClass(value) {
  const text = String(value || '').trim()
  if (text.startsWith('+')) return 'bad'
  if (text.startsWith('-')) return 'good'
  return 'flat'
}

async function loadData(silent = false) {
  const seq = ++requestSeq
  if (!silent) loading.value = true
  try {
    const response = props.apiTypeId
      ? await selectEquipDataByType({ id: String(props.apiTypeId) })
      : await selectAllEquipData()
    if (seq !== requestSeq) return
    const data = response || {}
    const list = Array.isArray(data.equipmentAssetsList) ? data.equipmentAssetsList : []
    items.value = list
    overviewData.equipmentAssetsOnlineCount = Number(data.equipmentAssetsOnlineCount) || 0
    overviewData.equipmentAssetsCount = Number(data.equipmentAssetsCount) || list.length
    overviewData.alarmCount = Number(data.alarmCount?.compare_day_count) || 0
    overviewData.alarmYesCount = Number(data.alarmCount?.yesterday_count) || 0
    overviewData.alarmGrowth = data.alarmCount?.growth_rate ?? '0.00%'
    overviewData.warnCount = Number(data.warnCount?.compare_day_count) || 0
    overviewData.warnYesCount = Number(data.warnCount?.yesterday_count) || 0
    overviewData.warnGrowth = data.warnCount?.growth_rate ?? '0.00%'
    updateTime.value = formatClock(new Date())
    if (selectedId.value !== null && !list.some((item) => Number(item.assetId) === Number(selectedId.value))) {
      selectedId.value = null
    }
  } catch (error) {
    if (seq !== requestSeq) return
    ElMessage.error('设备总览数据加载失败，请稍后重试')
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadedOnce.value = true
    }
  }
}

function handleMarkerClick(item) {
  selectedId.value = item.assetId
  const monitorType = Number(item.monitorType)
  if (monitorType === 2) {
    router.push({ path: '/equipmentTowerCraneMnt', query: { assetId: item.assetId } })
    return
  }
  if (monitorType === 3) {
    router.push({ path: '/equipmentLiftMnt', query: { assetId: item.assetId } })
    return
  }
  ElMessage.info(`已定位设备：${item.assetName}`)
}

function startTimer() {
  clearInterval(timer)
  timer = setInterval(() => loadData(true), 30000)
}

function stopTimer() {
  clearInterval(timer)
  timer = null
}

onMounted(() => {
  loadData(false)
  startTimer()
})

onBeforeUnmount(() => {
  stopTimer()
})

watch(
  () => props.apiTypeId,
  () => {
    selectedId.value = null
    loadData(false)
  }
)
</script>

<style scoped>
.overview-panel {
  min-height: 480px;
}
.overview-body {
  display: grid;
  grid-template-columns: minmax(0, 3fr) minmax(252px, 1fr);
  gap: 14px;
  align-items: stretch;
}

.overview-side {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}

.side-card {
  background: #fff;
  border: 1px solid #e4edf7;
  border-radius: 14px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  overflow: hidden;
}
.stat-card {
  padding: 0 0 6px;
}
.list-card {
  flex: 1;
  min-height: 220px;
  display: flex;
  flex-direction: column;
}

.side-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 13px 14px 10px;
  border-bottom: 1px solid #eef4fa;
}
.list-head {
  padding-bottom: 11px;
}
.head-left {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}
.head-bar {
  width: 4px;
  height: 26px;
  border-radius: 4px;
  background: linear-gradient(180deg, #38bdf8, #2563eb);
  flex: none;
}
.head-bar.teal {
  background: linear-gradient(180deg, #2dd4bf, #0d9488);
}
.side-head h3 {
  margin: 0;
  font-size: 13.5px;
  font-weight: 700;
  color: #17324f;
  line-height: 1.35;
  white-space: nowrap;
}
.side-head p {
  margin: 2px 0 0;
  font-size: 11px;
  color: #8b9eb2;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.refresh-btn {
  width: 28px;
  height: 28px;
  flex: none;
  display: grid;
  place-items: center;
  border: 1px solid #dbe6f2;
  border-radius: 8px;
  background: #f8fbff;
  color: #4c6d8f;
  cursor: pointer;
  transition: all 0.16s;
}
.refresh-btn:hover {
  color: #1d4ed8;
  border-color: #b9d2f1;
  background: #eef5ff;
}
.refresh-btn svg {
  width: 15px;
  height: 15px;
}
.refresh-btn.spinning svg {
  animation: spin 0.9s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.live-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 8px;
  border-radius: 999px;
  background: #e8faf5;
  color: #0f8a5f;
  font-size: 10.5px;
  font-weight: 700;
  flex: none;
}
.live-pill i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.16);
}

.stat-list {
  padding: 2px 12px 4px;
}
.stat-row {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 11px 2px;
  border-bottom: 1px solid #f0f5fa;
}
.stat-row:last-child {
  border-bottom: none;
}
.stat-icon {
  width: 34px;
  height: 34px;
  flex: none;
  border-radius: 10px;
  display: grid;
  place-items: center;
}
.stat-icon svg {
  width: 20px;
  height: 20px;
}
.stat-icon.blue {
  color: #2563eb;
  background: #eaf2ff;
}
.stat-icon.red {
  color: #dc2626;
  background: #feecec;
}
.stat-icon.orange {
  color: #d97706;
  background: #fff4e0;
}
.stat-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 48px;
  flex: none;
}
.stat-value {
  font-size: 20px;
  font-weight: 800;
  line-height: 1.15;
  color: #1d4ed8;
  font-variant-numeric: tabular-nums;
}
.stat-value.total {
  color: #17324f;
}
.stat-value.danger {
  color: #dc2626;
}
.stat-value.warn {
  color: #c2620a;
}
.stat-label {
  margin-top: 3px;
  font-size: 10.5px;
  color: #7f94aa;
  white-space: nowrap;
}
.stat-divider {
  width: 1px;
  height: 30px;
  background: #e8f0f8;
  margin: 0 2px;
}
.stat-extra {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
  min-width: 0;
  font-size: 10.5px;
  color: #7f94aa;
  line-height: 1.35;
  white-space: nowrap;
}
.stat-extra strong {
  color: #334e69;
  font-weight: 700;
  margin-left: 2px;
}
.stat-extra strong.bad {
  color: #dc2626;
}
.stat-extra strong.good {
  color: #0f8a5f;
}
.stat-extra strong.flat {
  color: #64748b;
}

.device-table-wrap {
  flex: 1;
  min-height: 0;
  max-height: 300px;
  overflow: auto;
}
.device-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 11.5px;
  color: #3d566f;
}
.device-table thead th {
  position: sticky;
  top: 0;
  z-index: 2;
  padding: 8px 10px;
  text-align: left;
  font-size: 11px;
  font-weight: 700;
  color: #748ba2;
  background: #f5f9fe;
  border-bottom: 1px solid #e7eff8;
  white-space: nowrap;
}
.device-table tbody td {
  padding: 8px 10px;
  border-bottom: 1px solid #f0f5fa;
  vertical-align: middle;
  line-height: 1.35;
}
.device-table tbody tr {
  cursor: pointer;
  transition: background 0.14s;
}
.device-table tbody tr:hover {
  background: #f6faff;
}
.device-table tbody tr.active {
  background: #eef5ff;
}
.device-table tbody tr:last-child td {
  border-bottom: none;
}
.device-link {
  display: block;
  max-width: 100%;
  padding: 0;
  border: none;
  background: transparent;
  color: #17324f;
  font-size: 11.5px;
  font-weight: 700;
  text-align: left;
  cursor: pointer;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.device-link:hover {
  color: #1d4ed8;
}
.device-code {
  display: block;
  margin-top: 2px;
  font-size: 10px;
  color: #94a6b8;
}
.time-cell {
  font-variant-numeric: tabular-nums;
  color: #6b8199;
  white-space: nowrap;
}
.time-cell span {
  display: block;
  font-size: 10.5px;
  line-height: 1.4;
}
.run-state {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  font-weight: 700;
  white-space: nowrap;
}
.run-state i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.run-state.on {
  color: #0f8a5f;
}
.run-state.on i {
  background: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.14);
}
.run-state.off {
  color: #94a3b8;
}
.run-state.off i {
  background: #94a3b8;
}
.list-empty {
  padding: 34px 10px;
  text-align: center;
  color: #94a6b8;
  font-size: 12px;
}

@media (max-width: 1080px) {
  .overview-body {
    grid-template-columns: minmax(0, 1fr);
  }
  .overview-side {
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  }
  .device-table-wrap {
    max-height: 280px;
  }
}
@media (max-width: 760px) {
  .overview-side {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>