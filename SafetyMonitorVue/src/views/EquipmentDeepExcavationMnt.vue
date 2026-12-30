<template>
  <div class="biz-page deep-page">
    <div class="biz-head">
      <div>
        <h1>深基坑监测分析</h1>
        <p>面向深基坑围护结构与内支撑体系的实时监测，融合三维基坑模型展示墙体位移、坑底沉降与支撑轴力变化</p>
      </div>
      <div class="biz-head-actions">
        <span class="live-chip"><i class="live-dot"></i>10 秒自动刷新</span>
        <span class="update-text">最近更新 {{ updateTime }}</span>
        <span class="biz-tag blue plain">施工设备</span>
      </div>
    </div>

    <div
      v-loading="loading && !loadedOnce"
      class="monitor-workspace"
      data-testid="deep-monitor-page"
      :data-asset-id="currentAssetId || ''"
    >
      <!-- 左侧：报警统计 + 实时监测数据 + 沉降数据 -->
      <div class="monitor-col col-left">
        <section class="panel-card alarm-card">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>预警报警统计</h3>
            <span class="panel-sub">{{ currentAssetName }}</span>
          </div>
          <div class="alarm-summary">
            <div class="alarm-block warning">
              <span class="alarm-label">今日预警</span>
              <strong class="alarm-value" data-testid="deep-today-warning">{{ alarmInfo.todayWarning }}</strong>
              <span class="alarm-unit">次</span>
            </div>
            <div class="alarm-block warning">
              <span class="alarm-label">累计预警</span>
              <strong class="alarm-value" data-testid="deep-total-warning">{{ alarmInfo.totalWarning }}</strong>
              <span class="alarm-unit">次</span>
            </div>
            <div class="alarm-block danger">
              <span class="alarm-label">今日报警</span>
              <strong class="alarm-value" data-testid="deep-today-alarm">{{ alarmInfo.todayAlarm }}</strong>
              <span class="alarm-unit">次</span>
            </div>
            <div class="alarm-block danger">
              <span class="alarm-label">累计报警</span>
              <strong class="alarm-value" data-testid="deep-total-alarm">{{ alarmInfo.totalAlarm }}</strong>
              <span class="alarm-unit">次</span>
            </div>
          </div>
        </section>

        <MonitorDataTables
          :monitor-list="currentMonitorData"
          :settlement-list="settlementData"
          time-format="minute"
          :asset-name="currentAssetName"
        />
      </div>

      <!-- 中间：设备切换 + Three.js 3D 模型 + 图例 -->
      <div class="monitor-col col-mid">
        <section class="panel-card tabs-panel">
          <div class="tabs-row">
            <div class="tabs-title">
              <span class="bar"></span>
              <h3>监测设备</h3>
              <span class="panel-sub">{{ modelTabs.length }} 台</span>
            </div>
            <div class="device-tabs" role="tablist" aria-label="深基坑监测设备切换">
              <button
                v-for="(tab, index) in modelTabs"
                :key="tab.assetId ?? index"
                type="button"
                class="device-tab"
                :class="{ active: activeTab === index }"
                :data-testid="`deep-tab-${tab.assetId ?? index}`"
                :data-status="tab.status"
                role="tab"
                :aria-selected="activeTab === index"
                @click="switchModel(index)"
              >
                <span class="tab-name">{{ tab.name }}</span>
                <span class="tab-text">{{ tab.statusText }}</span>
                <span class="tab-dot" :class="tab.status"></span>
              </button>
            </div>
          </div>
        </section>

        <section class="panel-card model-panel">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>深基坑三维结构状态</h3>
            <span class="panel-sub">{{ currentAssetName }}<template v-if="currentAssetCode"> · {{ currentAssetCode }}</template></span>
          </div>
          <div class="model-body">
            <MonitorModelStage ref="stageRef" kind="foundation" :config="currentConfig" />
            <div class="model-legend" aria-label="三维模型状态图例">
              <span class="legend-item"><i class="legend-swatch wall"></i>正常网格墙</span>
              <span class="legend-item"><i class="legend-swatch warning"></i>预警网格墙</span>
              <span class="legend-item"><i class="legend-swatch danger"></i>报警网格墙</span>
              <span class="legend-item"><i class="legend-swatch support"></i>格栅支撑</span>
              <span class="legend-item"><i class="legend-swatch bottom"></i>基坑底部</span>
              <span class="legend-item"><i class="legend-swatch ground"></i>周边地面</span>
              <span class="legend-count">
                预警墙体 <strong class="warning-text">{{ statusCount.warningWalls }}</strong> · 报警墙体
                <strong class="danger-text">{{ statusCount.dangerWalls }}</strong> · 预警支撑
                <strong class="warning-text">{{ statusCount.warningSupports }}</strong> · 报警支撑
                <strong class="danger-text">{{ statusCount.dangerSupports }}</strong>
              </span>
            </div>
          </div>
        </section>
      </div>

      <!-- 右侧：预警报警趋势 + 报警类型占比 -->
      <div class="monitor-col col-right">
        <MonitorAlarmCharts :alarm-data="alarmInfo" :asset-name="currentAssetName" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import MonitorModelStage from '@/components/equipment/MonitorModelStage.vue'
import MonitorDataTables from '@/components/equipment/MonitorDataTables.vue'
import MonitorAlarmCharts from '@/components/equipment/MonitorAlarmCharts.vue'
import { deepEList, hfAndDData, hfAndDAlarmData } from '@/api/highFAndDeepE'
import {
  emptyAlarmInfo,
  formatClock,
  getAlarmThreshold,
  getMonitorValueState,
  getWarningThreshold,
  normalizeAlarmInfo,
  parseMonitorTime
} from '@/utils/monitorData'
import { parseLocation } from '@/utils/monitorModels'

const route = useRoute()

const loading = ref(false)
const loadedOnce = ref(false)
const updateTime = ref('--:--:--')

const activeTab = ref(0)
const modelTabs = ref([])
const excavationList = ref([])
const currentAssetId = ref(null)
const currentMonitorData = ref([])
const settlementData = ref([])
const alarmInfo = ref(emptyAlarmInfo())
const currentConfig = ref(null)
const stageRef = ref(null)

let deepTimer = null
let requestSeq = 0

const currentAsset = computed(() => excavationList.value[activeTab.value] || null)
const currentAssetName = computed(() => currentAsset.value?.assetName || '--')
const currentAssetCode = computed(() => currentAsset.value?.assetCode || '')
const statusCount = computed(() => {
  const statusData = currentConfig.value?.statusData || {}
  return {
    warningWalls: statusData.warningWalls?.length || 0,
    dangerWalls: statusData.dangerWalls?.length || 0,
    warningSupports: statusData.warningSupports?.length || 0,
    dangerSupports: statusData.dangerSupports?.length || 0
  }
})

// 基坑几何参数：1# 基坑 25×15×10m（6 道内支撑），2# 基坑 20×12×8.4m（4 道内支撑）
const FOUNDATION_SPECS = {
  702: { length: 25, width: 15, depth: 10, supportLayers: 6, supportSpacing: 2, gridSize: 1.5, gridLineWidth: 2 },
  705: { length: 20, width: 12, depth: 8.4, supportLayers: 4, supportSpacing: 2.2, gridSize: 1.5, gridLineWidth: 2 }
}

const MONITOR_NAME_MAP = {
  x倾角: 'X轴倾角',
  y倾角: 'Y轴倾角',
  沉降值: '坑底沉降量',
  沉降: '沉降',
  水平位移: '水平位移',
  竖向位移: '竖向位移',
  支撑轴力: '支撑轴力',
  锚杆拉力: '锚杆拉力',
  设备电量: '设备电量',
  地下水位: '地下水位',
  立柱沉降: '立柱沉降',
  支撑沉降: '支撑沉降'
}

function getFoundationSpec(assetId) {
  return FOUNDATION_SPECS[Number(assetId)] || { length: 25, width: 15, depth: 10, supportLayers: 6, supportSpacing: 2, gridSize: 1.5, gridLineWidth: 2 }
}

function getMonitorTypeName(type) {
  return MONITOR_NAME_MAP[type] || type
}

function clamp(value, min, max) {
  return Math.max(min, Math.min(max, value))
}

function buildMonitorItems(monitorData) {
  if (!monitorData || typeof monitorData !== 'object') return []
  const items = []
  Object.keys(monitorData).forEach((key) => {
    const list = monitorData[key]
    if (!Array.isArray(list) || list.length === 0) return
    const latest = list[0] || {}
    const rawValue = parseFloat(latest.monitorData)
    const displayName = getMonitorTypeName(key)
    items.push({
      id: latest.id ?? `${key}-${items.length}`,
      rawKey: key,
      name: displayName,
      value: Number.isFinite(rawValue) ? rawValue : 0,
      unit: latest.unit || '',
      time: latest.monitorTime || '',
      pointName: latest.monitorPointName || displayName,
      location: latest.location || '',
      warningThreshold: getWarningThreshold(key),
      alarmThreshold: getAlarmThreshold(key)
    })
  })
  return items
}

// 深基坑沉降数据取「沉降值」监测项最近 10 条
function buildSettlementData(monitorData) {
  const list = monitorData?.['沉降值']
  if (!Array.isArray(list) || list.length === 0) return []
  return list.slice(0, 10).map((item) => {
    const date = parseMonitorTime(item.monitorTime)
    const value = parseFloat(item.monitorData)
    return [Number.isNaN(date.getTime()) ? item.monitorTime : date.getTime(), Number.isFinite(value) ? value : 0]
  })
}

// 根据监测点位置定位最接近的围护墙：0 前墙(+Z) / 1 后墙(-Z) / 2 左墙(-X) / 3 右墙(+X)
function resolveWallIndex(position, spec) {
  const nx = Math.abs(position[0]) / (spec.length / 2)
  const nz = Math.abs(position[2]) / (spec.width / 2)
  if (Math.max(nx, nz) < 0.6) return -1
  if (nx >= nz) return position[0] >= 0 ? 3 : 2
  return position[2] >= 0 ? 0 : 1
}

// 根据监测点高度定位最接近的格栅支撑层索引（自下而上）
function resolveSupportLayer(y, spec) {
  const spacingY = spec.depth / (spec.supportLayers + 1)
  const layer = Math.round((Number(y) + spec.depth) / spacingY) - 1
  return clamp(layer, 0, Math.max(0, spec.supportLayers - 1))
}

function deriveFoundationStatus(items, spec) {
  const warningWallSet = new Set()
  const dangerWallSet = new Set()
  const warningSupportSet = new Set()
  const dangerSupportSet = new Set()

  items.forEach((item) => {
    const state = getMonitorValueState(item)
    if (state === 'normal') return
    const pos = parseLocation(item.location, [0, -spec.depth / 2, 0])
    const rawKey = item.rawKey || ''
    if (/倾角|位移/.test(rawKey)) {
      const wallIndex = resolveWallIndex(pos, spec)
      if (wallIndex >= 0) {
        if (state === 'danger') dangerWallSet.add(wallIndex)
        else warningWallSet.add(wallIndex)
      }
    } else if (/支撑轴力|锚杆拉力/.test(rawKey)) {
      const layer = resolveSupportLayer(pos[1], spec)
      if (state === 'danger') dangerSupportSet.add(layer)
      else warningSupportSet.add(layer)
    }
  })
  dangerWallSet.forEach((index) => warningWallSet.delete(index))
  dangerSupportSet.forEach((index) => warningSupportSet.delete(index))

  const monitorPoints = items.map((item) => ({
    name: item.pointName || item.name,
    value: Number(item.value).toFixed(2),
    unit: item.unit || '',
    position: parseLocation(item.location, [0, -spec.depth / 2, 0])
  }))

  return {
    warningWalls: [...warningWallSet].sort((a, b) => a - b),
    dangerWalls: [...dangerWallSet].sort((a, b) => a - b),
    warningSupports: [...warningSupportSet].sort((a, b) => a - b),
    dangerSupports: [...dangerSupportSet].sort((a, b) => a - b),
    monitorPoints
  }
}

function createConfig(assetId, items = []) {
  const spec = getFoundationSpec(assetId)
  return {
    ...spec,
    statusData: deriveFoundationStatus(items, spec)
  }
}

function computeOverallStatus(items) {
  let overall = 'success'
  items.forEach((item) => {
    const state = getMonitorValueState(item)
    if (state === 'danger') overall = 'danger'
    else if (state === 'warning' && overall !== 'danger') overall = 'warning'
  })
  return overall
}

function updateTabStatus(assetId, items) {
  const index = excavationList.value.findIndex((item) => Number(item.assetId) === Number(assetId))
  if (index < 0) return
  const overall = computeOverallStatus(items)
  const statusText = overall === 'danger' ? '报警' : overall === 'warning' ? '预警' : '运行中'
  if (modelTabs.value[index]) {
    modelTabs.value[index].status = overall
    modelTabs.value[index].statusText = statusText
  }
  if (excavationList.value[index]) {
    excavationList.value[index].status = overall
    excavationList.value[index].statusText = statusText
  }
}

async function loadDeepData(assetId, index, silent = false) {
  if (!assetId) return
  const seq = ++requestSeq
  if (!silent) loading.value = true
  try {
    const [monitorRes, alarmRes] = await Promise.all([
      hfAndDData(assetId),
      hfAndDAlarmData(assetId)
    ])
    if (seq !== requestSeq) return

    const monitorObj = monitorRes && typeof monitorRes === 'object' ? monitorRes : {}
    const items = buildMonitorItems(monitorObj)
    currentMonitorData.value = items
    settlementData.value = buildSettlementData(monitorObj)
    alarmInfo.value = normalizeAlarmInfo(alarmRes)
    updateTabStatus(assetId, items)
    if (activeTab.value !== index) activeTab.value = index
    currentConfig.value = createConfig(assetId, items)
    updateTime.value = formatClock(new Date(), true)
  } catch (error) {
    if (seq === requestSeq) {
      currentMonitorData.value = []
      settlementData.value = []
      currentConfig.value = createConfig(assetId, [])
      if (!silent) ElMessage.error('加载深基坑监测数据失败，请稍后重试')
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadedOnce.value = true
    }
  }
}

async function loadExcavationList() {
  loading.value = true
  try {
    const list = await deepEList()
    const normalized = Array.isArray(list) ? list : []
    excavationList.value = normalized
    modelTabs.value = normalized.map((item, index) => ({
      assetId: item.assetId,
      name: item.assetName || `深基坑#${index + 1}`,
      status: item.status || 'success',
      statusText: item.statusText || '运行中',
      assetCode: item.assetCode || ''
    }))
    if (normalized.length === 0) {
      currentConfig.value = createConfig(null, [])
      loadedOnce.value = true
      loading.value = false
      return
    }
    const queryId = Number(route.query.assetId)
    let index = normalized.findIndex((item) => Number(item.assetId) === queryId)
    if (index < 0) index = 0
    activeTab.value = index
    currentAssetId.value = normalized[index].assetId
    currentConfig.value = createConfig(currentAssetId.value, [])
    await loadDeepData(currentAssetId.value, index, false)
  } catch (error) {
    loadedOnce.value = true
    loading.value = false
    ElMessage.error('加载深基坑设备列表失败，请稍后重试')
  }
}

async function switchModel(index) {
  if (index === activeTab.value) return
  const target = excavationList.value[index]
  if (!target) return
  activeTab.value = index
  currentAssetId.value = target.assetId
  await loadDeepData(target.assetId, index, false)
  await nextTick()
  stageRef.value?.resetView()
}

onMounted(() => {
  loadExcavationList()
  deepTimer = setInterval(() => {
    if (currentAssetId.value) loadDeepData(currentAssetId.value, activeTab.value, true)
  }, 10000)
})

onBeforeUnmount(() => {
  clearInterval(deepTimer)
  deepTimer = null
  requestSeq++
})
</script>

<style scoped>
.deep-page {
  gap: 12px;
}
.live-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 10px;
  border-radius: 999px;
  background: #eaf7f1;
  color: #0f8a5f;
  font-size: 11.5px;
  font-weight: 700;
}
.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #16a36a;
  box-shadow: 0 0 0 3px rgba(22, 163, 106, 0.16);
}
.update-text {
  font-size: 11.5px;
  color: #7f94aa;
  font-variant-numeric: tabular-nums;
}

.monitor-workspace {
  display: grid;
  grid-template-columns: minmax(292px, 1.55fr) minmax(0, 3.65fr) minmax(286px, 1.5fr);
  gap: 14px;
  align-items: stretch;
  height: calc(100vh - 178px);
  min-height: 560px;
}
.monitor-col {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
  min-height: 0;
}
.col-left,
.col-mid,
.col-right {
  min-height: 0;
}
.col-left {
  overflow: hidden;
  overflow-anchor: none;
}
.col-left > .panel-card {
  flex: none;
}
.col-left :deep(.monitor-tables) {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  overflow-anchor: none;
  padding-right: 3px;
  scrollbar-width: thin;
  scrollbar-color: #c9d9ea transparent;
}
.col-left :deep(.monitor-tables > .panel-card) {
  flex: none;
}
.col-left :deep(.monitor-tables)::-webkit-scrollbar {
  width: 5px;
}
.col-left :deep(.monitor-tables)::-webkit-scrollbar-thumb {
  background: #c9d9ea;
  border-radius: 999px;
}
.col-mid,
.col-right {
  overflow: hidden;
}
.col-left > *,
.col-mid > *,
.col-right > * {
  min-width: 0;
}

.panel-card {
  background: #fff;
  border: 1px solid #e4edf7;
  border-radius: 14px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  overflow: hidden;
}
.panel-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 14px 10px;
  border-bottom: 1px solid #eef4fa;
}
.panel-head .bar,
.tabs-title .bar {
  width: 4px;
  height: 16px;
  border-radius: 4px;
  background: linear-gradient(180deg, #38bdf8, #2563eb);
  flex: none;
}
.panel-head h3,
.tabs-title h3 {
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

/* 左侧报警统计 */
.alarm-summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  padding: 10px 12px 12px;
}
.alarm-block {
  display: flex;
  align-items: baseline;
  gap: 4px;
  padding: 9px 10px;
  border-radius: 10px;
  border: 1px solid transparent;
  min-width: 0;
}
.alarm-block.warning {
  background: linear-gradient(155deg, #f2f8ff, #e8f2ff);
  border-color: #d6e6fb;
}
.alarm-block.danger {
  background: linear-gradient(155deg, #fff5f5, #feecec);
  border-color: #fbdada;
}
.alarm-label {
  flex: none;
  font-size: 10.5px;
  color: #6f859c;
  margin-right: auto;
}
.alarm-value {
  font-size: 20px;
  font-weight: 800;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}
.alarm-block.warning .alarm-value {
  color: #2563eb;
}
.alarm-block.danger .alarm-value {
  color: #dc2626;
}
.alarm-unit {
  font-size: 10px;
  color: #8297ac;
}

/* 中间设备切换 */
.tabs-panel {
  padding: 9px 12px;
  flex: none;
}
.tabs-row {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.tabs-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: none;
}
.tabs-title .panel-sub {
  margin-left: 0;
  padding: 1px 7px;
  border-radius: 999px;
  background: #eef4fb;
  color: #5b7691;
  font-weight: 700;
}
.device-tabs {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
  overflow-x: auto;
  padding-bottom: 1px;
}
.device-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 12px;
  border-radius: 8px;
  border: 1px solid #dbe6f2;
  background: #f7faff;
  color: #46607a;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.16s;
}
.device-tab:hover {
  border-color: #b8d2f1;
  color: #1d4ed8;
}
.device-tab.active {
  border-color: #2563eb;
  background: linear-gradient(135deg, #3b82f6, #1d4ed8);
  color: #fff;
  box-shadow: 0 6px 14px -10px rgba(37, 99, 235, 0.9);
}
.tab-text {
  font-size: 10.5px;
  opacity: 0.78;
}
.tab-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex: none;
}
.tab-dot.success {
  background: #22c55e;
}
.tab-dot.warning {
  background: #f59e0b;
}
.tab-dot.danger {
  background: #ef4444;
}
.device-tab.active .tab-dot {
  box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.45);
}

/* 3D 模型面板 */
.model-panel {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}
.model-body {
  display: flex;
  flex-direction: column;
  flex: 1;
  gap: 10px;
  padding: 12px;
  min-height: 0;
}
.model-body :deep(.model-stage) {
  height: auto;
  min-height: 0;
  flex: 1;
}
.model-legend {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 12px;
  padding: 2px 2px 0;
  font-size: 11.5px;
  color: #5f7892;
}
.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  white-space: nowrap;
}
.legend-swatch {
  width: 11px;
  height: 11px;
  border-radius: 3px;
  flex: none;
}
.legend-swatch.wall {
  background: #0a3d91;
}
.legend-swatch.warning {
  background: #ffd700;
}
.legend-swatch.danger {
  background: #ff4500;
}
.legend-swatch.support {
  background: #7b1fa2;
}
.legend-swatch.bottom {
  background: #696969;
}
.legend-swatch.ground {
  background: #8fbc8f;
}
.legend-count {
  margin-left: auto;
  white-space: nowrap;
  color: #7c91a7;
  font-size: 11px;
}
.warning-text {
  color: #c28200;
}
.danger-text {
  color: #d9361e;
}

@media (max-width: 1280px) {
  .monitor-workspace {
    grid-template-columns: minmax(270px, 1.3fr) minmax(0, 3fr) minmax(260px, 1.3fr);
  }
  .legend-count {
    margin-left: 0;
    flex-basis: 100%;
  }
}
@media (max-width: 1080px) {
  .monitor-workspace {
    grid-template-columns: 1fr;
    height: auto;
    min-height: 0;
  }
  .col-left,
  .col-mid,
  .col-right {
    overflow: visible;
  }
  .model-body :deep(.model-stage) {
    height: 440px;
    flex: none;
  }
}
</style>