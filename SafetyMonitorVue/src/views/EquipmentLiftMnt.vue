<template>
  <div class="biz-page lift-page">
    <div class="biz-head">
      <div>
        <h1>升降机监测分析</h1>
        <p>实时监测施工升降机载重、高度、速度、倾斜度与运行状态，支持多设备切换与速度 / 载重 / 高度趋势分析</p>
      </div>
      <div class="biz-head-actions">
        <span class="live-chip"><span class="live-dot"></span>每 10 秒自动刷新</span>
        <span class="update-text">更新于 {{ updateTime || '--:--:--' }}</span>
        <span class="biz-tag blue plain">施工设备</span>
      </div>
    </div>

    <div
      v-loading="loading && !loadedOnce"
      class="lift-workspace"
      data-testid="lift-page"
      :data-asset-code="elevatorData.assetCode"
      element-loading-text="正在加载升降机监测数据..."
    >
      <!-- 左侧：设备报警 + 报警趋势 + 设备信息 -->
      <div class="col-left">
        <section class="panel-card alarm-panel">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>设备报警</h3>
            <span class="panel-sub">近 30 日</span>
          </div>
          <div class="alarm-grid">
            <div class="alarm-block warning">
              <span class="alarm-icon">
                <svg viewBox="0 0 24 24" fill="none">
                  <path d="M12 4.2l8.2 14.3H3.8L12 4.2z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                  <path d="M12 9.5v4.2M12 16.4v.2" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
                </svg>
              </span>
              <div class="alarm-main">
                <span class="alarm-value">{{ alarmNumber.dayWarning }}</span>
                <span class="alarm-label">当日预警</span>
              </div>
              <div class="alarm-total">
                <strong>{{ alarmNumber.allWarning }}</strong>
                <span>累计预警</span>
              </div>
            </div>
            <div class="alarm-block danger">
              <span class="alarm-icon">
                <svg viewBox="0 0 24 24" fill="none">
                  <path d="M6 17V11a6 6 0 1112 0v6l1.6 2H4.4L6 17z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                  <path d="M10 20.5a2.2 2.2 0 004 0" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
                </svg>
              </span>
              <div class="alarm-main">
                <span class="alarm-value">{{ alarmNumber.dayAlarm }}</span>
                <span class="alarm-label">当日报警</span>
              </div>
              <div class="alarm-total">
                <strong>{{ alarmNumber.allAlarm }}</strong>
                <span>累计报警</span>
              </div>
            </div>
          </div>
        </section>

        <section class="panel-card trend-panel">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>报警趋势</h3>
            <div class="trend-switch">
              <button
                type="button"
                :class="{ active: trendIndex === 1 }"
                data-testid="lift-trend-7"
                @click="trendClick(1)"
              >7日</button>
              <button
                type="button"
                :class="{ active: trendIndex === 2 }"
                data-testid="lift-trend-30"
                @click="trendClick(2)"
              >30日</button>
            </div>
          </div>
          <div ref="trendEl" class="trend-chart" data-testid="lift-trend-chart"></div>
        </section>

        <section class="panel-card info-panel">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>设备信息</h3>
            <span class="panel-sub">{{ elevatorData.name || '--' }}</span>
          </div>
          <div class="info-grid" data-testid="lift-info-grid">
            <div v-for="item in liftInfoList" :key="item.label" class="info-item" :class="{ wide: item.wide }">
              <i class="info-mark" :style="{ background: item.color }"></i>
              <div class="info-text">
                <span class="info-label">{{ item.label }}</span>
                <span class="info-value">{{ item.value }}</span>
              </div>
            </div>
          </div>
        </section>
      </div>

      <!-- 中间：升降机切换 + 实时可视化 + 运行状态 -->
      <div class="col-mid">
        <section class="panel-card tabs-panel">
          <div class="tabs-row">
            <div class="tabs-title">
              <span class="bar"></span>
              <h3>升降机设备</h3>
              <span class="panel-sub">共 {{ liftTabs.length }} 台</span>
            </div>
            <div class="lift-tabs" data-testid="lift-tabs">
              <button
                v-for="(tab, index) in liftTabs"
                :key="tab.id"
                type="button"
                class="lift-tab"
                :class="{ active: activeTab === index }"
                :data-testid="`lift-tab-${index}`"
                @click="switchLift(index)"
              >
                <span class="tab-dot" :class="tab.status"></span>
                <span class="tab-name">{{ tab.name }}</span>
              </button>
              <span v-if="liftTabs.length === 0" class="tabs-empty">暂无升降机设备</span>
            </div>
          </div>
        </section>

        <section class="panel-card lift-panel">
          <div class="lift-meta">
            <div class="meta-inline">
              <span>设备编号</span>
              <strong>{{ elevatorData.assetCode || '--' }}</strong>
            </div>
            <div class="meta-inline">
              <span>数据获取时间</span>
              <strong class="mono">{{ elevator.offlineDate || '--' }}</strong>
            </div>
            <span class="live-pill"><i></i>实时运行</span>
          </div>

          <div class="lift-stage">
            <div class="stage-grid" aria-hidden="true"></div>
            <div class="stage-ring ring-one" aria-hidden="true"></div>
            <div class="stage-ring ring-two" aria-hidden="true"></div>

            <!-- 升降机示意 -->
            <div class="lift-visual" aria-hidden="true">
              <svg viewBox="0 0 190 310" fill="none">
                <defs>
                  <linearGradient id="hoistCage" x1="0" y1="0" x2="1" y2="1">
                    <stop offset="0%" stop-color="#eaf4ff" />
                    <stop offset="100%" stop-color="#c7e0ff" />
                  </linearGradient>
                  <linearGradient id="hoistBlue" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stop-color="#3b82f6" />
                    <stop offset="100%" stop-color="#1d4ed8" />
                  </linearGradient>
                </defs>
                <!-- 底座 -->
                <path d="M26 286H164" stroke="#9fbddc" stroke-width="3" stroke-linecap="round" />
                <rect x="34" y="272" width="122" height="10" rx="3" fill="#c7d9ec" />
                <path d="M58 272l-8 14M132 272l8 14" stroke="#8da9c6" stroke-width="2.4" stroke-linecap="round" />
                <!-- 标准节导轨 -->
                <path d="M80 272V34M112 272V34" stroke="#1e40af" stroke-width="4" stroke-linecap="round" />
                <path d="M80 48L112 66M112 48L80 66M80 76L112 94M112 76L80 94M80 104L112 122M112 104L80 122M80 132L112 150M112 132L80 150M80 160L112 178M112 160L80 178M80 188L112 206M112 188L80 206M80 216L112 234M112 216L80 234M80 244L112 262M112 244L80 262" stroke="#7cb0ef" stroke-width="1.7" />
                <!-- 顶部驱动与天轮 -->
                <rect x="72" y="22" width="48" height="14" rx="4" fill="url(#hoistBlue)" />
                <circle cx="96" cy="20" r="9" fill="#17324f" stroke="#60a5fa" stroke-width="2.4" />
                <circle cx="96" cy="20" r="2.6" fill="#93c5fd" />
                <path d="M96 11V3" stroke="#1e40af" stroke-width="2.2" stroke-linecap="round" />
                <!-- 吊笼 -->
                <rect x="46" y="112" width="98" height="102" rx="7" fill="url(#hoistCage)" stroke="#2563eb" stroke-width="2.8" />
                <rect x="54" y="122" width="82" height="38" rx="4" fill="#fff" stroke="#8ebcf0" stroke-width="1.6" />
                <path d="M95 122V160M54 141H136" stroke="#8ebcf0" stroke-width="1.4" />
                <rect x="54" y="170" width="36" height="34" rx="3" fill="#dbeafe" stroke="#9cc4ef" stroke-width="1.4" />
                <rect x="100" y="170" width="36" height="34" rx="3" fill="#dbeafe" stroke="#9cc4ef" stroke-width="1.4" />
                <path d="M72 170v34M118 170v34" stroke="#9cc4ef" stroke-width="1.2" />
                <rect x="52" y="205" width="86" height="7" rx="3" fill="#1d4ed8" />
                <!-- 升降方向标识 -->
                <path d="M158 76v48M151 84l7-8 7 8M151 116l7 8 7-8" stroke="#10b981" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" />
                <path d="M32 196v44M25 204l7-8 7 8M25 232l7 8 7-8" stroke="#f59e0b" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </div>

            <!-- 实时数据卡片 -->
            <div class="lift-card card-weight" data-testid="lift-card-weight">
              <span class="card-icon blue">
                <svg viewBox="0 0 24 24" fill="none"><path d="M12 4v4M6 8h12l2.2 11H3.8L6 8z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" /><circle cx="12" cy="4" r="1.6" fill="currentColor" /></svg>
              </span>
              <div class="card-text">
                <span class="card-label">实时重量</span>
                <span class="card-value">{{ formatNumber(elevator.weight, 0) }}<small>KG</small></span>
              </div>
            </div>

            <div class="lift-card card-height" data-testid="lift-card-height">
              <span class="card-icon teal">
                <svg viewBox="0 0 24 24" fill="none"><path d="M12 3.5v17M8.5 7L12 3.5 15.5 7M8.5 17l3.5 3.5 3.5-3.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /><path d="M4 20.5h16" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" /></svg>
              </span>
              <div class="card-text">
                <span class="card-label">实时高度</span>
                <span class="card-value">{{ formatNumber(elevator.height, 1) }}<small>m</small></span>
              </div>
            </div>

            <div class="lift-card card-speed" data-testid="lift-card-speed">
              <span class="card-icon cyan">
                <svg viewBox="0 0 24 24" fill="none"><path d="M4 15a8 8 0 1116 0" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /><path d="M12 15l4.5-4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /><circle cx="12" cy="15" r="1.6" fill="currentColor" /><path d="M5.5 19.5h13" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" /></svg>
              </span>
              <div class="card-text">
                <span class="card-label">实时速度</span>
                <span class="card-value">{{ formatNumber(elevator.speed, 2) }}<small>m/s</small></span>
              </div>
            </div>

            <div class="lift-card card-bias" data-testid="lift-card-bias">
              <span class="card-icon purple">
                <svg viewBox="0 0 24 24" fill="none"><path d="M4 20h16M12 4v16M12 4l5 16" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" /><circle cx="12" cy="13" r="1.5" fill="currentColor" /></svg>
              </span>
              <div class="card-text">
                <span class="card-label">实时倾斜度</span>
                <span class="card-value">{{ formatNumber(elevator.bias, 2) }}<small>度</small></span>
              </div>
            </div>

            <div class="lift-card card-people" data-testid="lift-card-people">
              <span class="card-icon orange">
                <svg viewBox="0 0 24 24" fill="none"><circle cx="9" cy="8" r="3" stroke="currentColor" stroke-width="1.7" /><path d="M3.5 20c0-3.2 2.4-5.5 5.5-5.5s5.5 2.3 5.5 5.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" /><circle cx="17" cy="9" r="2.3" stroke="currentColor" stroke-width="1.6" /><path d="M16 14.3c2.4.3 4.5 2.2 4.5 5.2" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" /></svg>
              </span>
              <div class="card-text">
                <span class="card-label">实时人数</span>
                <span class="card-value">{{ elevator.numberOfPeople || 0 }}<small>人</small></span>
              </div>
            </div>
          </div>
        </section>

        <!-- 运行状态信息 -->
        <section class="status-strip" data-testid="lift-status-strip">
          <div class="status-card" data-testid="lift-direction">
            <span class="status-icon blue">
              <svg viewBox="0 0 24 24" fill="none"><path d="M12 4v16M7.5 8.5L12 4l4.5 4.5M7.5 15.5L12 20l4.5-4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
            </span>
            <div class="status-text">
              <strong>{{ directionText }}</strong>
              <span>方向</span>
            </div>
          </div>
          <div class="status-card" data-testid="lift-locks">
            <span class="status-icon teal">
              <svg viewBox="0 0 24 24" fill="none"><rect x="5" y="10" width="14" height="10" rx="2.2" stroke="currentColor" stroke-width="1.7" /><path d="M8 10V7.5a4 4 0 118 0V10M12 14v2.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" /></svg>
            </span>
            <div class="status-text">
              <strong>{{ frontLockText }} / {{ backLockText }}</strong>
              <span>前门 / 后门锁状态</span>
            </div>
          </div>
          <div class="status-card" :class="runStateClass" data-testid="lift-run-status">
            <span class="status-icon">
              <svg viewBox="0 0 24 24" fill="none"><path d="M12 3.5l7.5 3v5.2c0 4.3-3 7.4-7.5 8.8-4.5-1.4-7.5-4.5-7.5-8.8V6.5l7.5-3z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" /><path d="M8.7 12l2.2 2.2 4.4-4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
            </span>
            <div class="status-text">
              <strong>{{ runStateText }}</strong>
              <span>运行状态</span>
            </div>
          </div>
        </section>
      </div>

      <!-- 右侧：实时速度 / 载重 / 高度趋势 -->
      <div class="col-right">
        <section class="panel-card side-chart-card">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>实时速度</h3>
            <span class="panel-sub">m/s</span>
          </div>
          <div ref="speedEl" class="side-chart" data-testid="lift-speed-chart"></div>
        </section>
        <section class="panel-card side-chart-card">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>实时载重</h3>
            <span class="panel-sub">KG</span>
          </div>
          <div ref="weightEl" class="side-chart" data-testid="lift-weight-chart"></div>
        </section>
        <section class="panel-card side-chart-card">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>实时高度</h3>
            <span class="panel-sub">m</span>
          </div>
          <div ref="heightEl" class="side-chart" data-testid="lift-height-chart"></div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import {
  elevatorList,
  elevatorAlarmData,
  elevatorEqpData,
  elevatorRealTimeWorkData
} from '@/api/lift'

const route = useRoute()

const loading = ref(false)
const loadedOnce = ref(false)
const updateTime = ref('')
const trendIndex = ref(1)
const activeTab = ref(0)
const liftTabs = ref([])
const liftListData = ref([])
const currentLiftId = ref(null)

const alarmNumber = ref({
  dayWarning: 0,
  allWarning: 0,
  dayAlarm: 0,
  allAlarm: 0
})

const alarmTrendData = ref({
  days30Warning: [],
  days30Alarm: []
})

const elevatorData = ref({
  name: '',
  assetCode: '',
  cabinSize: '',
  ratedWeight: 0,
  ascendingSpeed: 0,
  ratedLoad: 0,
  maxAscendingHeight: 0,
  basicHeight: 0
})

const elevator = ref({
  offlineDate: '',
  weight: 0,
  height: 0,
  speed: 0,
  bias: 0,
  numberOfPeople: 0,
  liftingDirection: '1',
  beforeLock: '0',
  afterLock: '0'
})

const chartSeries = ref({
  speed: { dates: [], values: [] },
  weight: { dates: [], values: [] },
  height: { dates: [], values: [] }
})

const trendEl = ref(null)
const speedEl = ref(null)
const weightEl = ref(null)
const heightEl = ref(null)

let trendChart = null
let liftSpeedChart = null
let liftWeightChart = null
let liftHeightChart = null
let liftTimer = null
let requestSeq = 0
let resizeHandler = null

const directionText = computed(() => {
  const dir = String(elevator.value.liftingDirection)
  if (dir === '1') return '静止'
  if (dir === '2') return '上升'
  return '下降'
})

const frontLockText = computed(() => (String(elevator.value.beforeLock) === '0' ? '前门关闭' : '前门开启'))
const backLockText = computed(() => (String(elevator.value.afterLock) === '0' ? '后门关闭' : '后门开启'))

function calcRunState(elevatorValue) {
  const ratedWeight = Number(elevatorData.value.ratedWeight) || 0
  const ratedSpeed = Number(elevatorData.value.ascendingSpeed) || 0
  const ratedPeople = Number(elevatorData.value.ratedLoad) || 0
  const weight = Number(elevatorValue.weight) || 0
  const speed = Number(elevatorValue.speed) || 0
  const bias = Math.abs(Number(elevatorValue.bias) || 0)
  const people = Number(elevatorValue.numberOfPeople) || 0

  if (ratedWeight > 0 && weight > ratedWeight * 1.1) return '超重报警'
  if (ratedWeight > 0 && weight > ratedWeight * 0.9) return '超重预警'
  if (ratedSpeed > 0 && speed > ratedSpeed * 1.1) return '超速报警'
  if (ratedSpeed > 0 && speed > ratedSpeed * 0.9) return '超速预警'
  if (bias > 8) return '角度偏差报警'
  if (bias > 5) return '角度偏差预警'
  if (ratedPeople > 0 && people > ratedPeople) return '载重人数报警'
  return '正常'
}

const runStateText = computed(() => calcRunState(elevator.value))
const runStateClass = computed(() => {
  const text = runStateText.value
  if (text.includes('报警')) return 'danger'
  if (text.includes('预警')) return 'warning'
  return 'normal'
})

const liftInfoList = computed(() => [
  { label: '设备名称', value: elevatorData.value.name || '--', color: '#2563eb' },
  { label: '设备编号', value: elevatorData.value.assetCode || '--', color: '#3b82f6' },
  { label: '额定载重', value: `${elevatorData.value.ratedWeight}KG`, color: '#60a5fa' },
  { label: '额定速度', value: `${elevatorData.value.ascendingSpeed}m/s`, color: '#34d399' },
  { label: '吊笼尺寸', value: elevatorData.value.cabinSize || '--', color: '#10b981', wide: true },
  { label: '额定人数', value: `${elevatorData.value.ratedLoad}人`, color: '#fbbf24' },
  { label: '最大高度', value: `${elevatorData.value.maxAscendingHeight}m`, color: '#fb923c' },
  { label: '基本高度', value: `${elevatorData.value.basicHeight}m`, color: '#f87171' }
])

function pad(n) {
  return String(n).padStart(2, '0')
}

function formatNumber(value, digits = 2) {
  const num = Number(value)
  if (!Number.isFinite(num)) return (0).toFixed(digits)
  return num.toFixed(digits)
}

function formatClock(date) {
  return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function parseTime(value) {
  if (!value) return new Date(NaN)
  const normalized = typeof value === 'string' ? value.replace(/^(\d{4})-(\d{2})-(\d{2})\s+/, '$1/$2/$3 ') : value
  return new Date(normalized)
}

function formatDateKey(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function formatMonthDay(date) {
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function parseWeightKg(value) {
  if (typeof value === 'number') return Number.isFinite(value) ? value : 0
  const text = String(value ?? '').trim().toLowerCase()
  const num = parseFloat(text)
  if (!Number.isFinite(num)) return 0
  if (text.includes('t')) return Math.round(num * 1000)
  return num
}

function trendLabels() {
  const today = new Date()
  const labels = []
  const keys = []
  if (Number(trendIndex.value) === 1) {
    for (let i = 6; i >= 0; i--) {
      const d = new Date(today)
      d.setDate(d.getDate() - i)
      labels.push(formatMonthDay(d))
      keys.push(formatDateKey(d))
    }
  } else {
    for (let i = 4; i >= 0; i--) {
      const d = new Date(today)
      d.setDate(d.getDate() - i * 6)
      labels.push(formatMonthDay(d))
      keys.push(formatDateKey(d))
    }
  }
  return { labels, keys }
}

function alarmSeriesFor(keys) {
  const warningMap = {}
  const alarmMap = {}
  ;(alarmTrendData.value.days30Warning || []).forEach((item) => {
    if (item && item.alarmDate) warningMap[item.alarmDate] = Number(item.alarmCount) || 0
  })
  ;(alarmTrendData.value.days30Alarm || []).forEach((item) => {
    if (item && item.alarmDate) alarmMap[item.alarmDate] = Number(item.alarmCount) || 0
  })
  return {
    warning: keys.map((key) => warningMap[key] || 0),
    alarm: keys.map((key) => alarmMap[key] || 0)
  }
}

function initTrendChart() {
  if (!trendEl.value) return
  if (!trendChart) trendChart = echarts.init(trendEl.value)
  const { labels, keys } = trendLabels()
  const { warning, alarm } = alarmSeriesFor(keys)
  const option = {
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 45, 74, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 11 },
      axisPointer: { type: 'line', lineStyle: { color: '#93c5fd', type: 'dashed' } }
    },
    legend: {
      data: ['预警数量', '报警数量'],
      top: 0,
      right: 4,
      itemWidth: 10,
      itemHeight: 6,
      itemGap: 8,
      textStyle: { color: '#6b8199', fontSize: 10 }
    },
    grid: { top: 30, left: 34, right: 18, bottom: 22 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: labels,
      axisLine: { lineStyle: { color: '#dbe6f2' } },
      axisTick: { show: false },
      axisLabel: { color: '#8ba0b5', fontSize: 9.5 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitNumber: 3,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#8ba0b5', fontSize: 9.5 },
      splitLine: { lineStyle: { color: '#eef4fa', type: 'dashed' } }
    },
    series: [
      {
        name: '预警数量',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        data: warning,
        lineStyle: { width: 2, color: '#f59e0b' },
        itemStyle: { color: '#f59e0b' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(245, 158, 11, 0.2)' },
            { offset: 1, color: 'rgba(245, 158, 11, 0)' }
          ])
        }
      },
      {
        name: '报警数量',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        data: alarm,
        lineStyle: { width: 2, color: '#ef4444' },
        itemStyle: { color: '#ef4444' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(239, 68, 68, 0.18)' },
            { offset: 1, color: 'rgba(239, 68, 68, 0)' }
          ])
        }
      }
    ]
  }
  trendChart.setOption(option, true)
}

function buildAreaOption(seriesData, name, unit, color, areaColor) {
  return {
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 45, 74, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 11 },
      valueFormatter: (value) => `${value} ${unit}`
    },
    grid: { top: 14, left: 42, right: 22, bottom: 22 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: seriesData.dates.length ? seriesData.dates : ['--:--'],
      axisLine: { lineStyle: { color: '#dbe6f2' } },
      axisTick: { show: false },
      axisLabel: { color: '#8ba0b5', fontSize: 9, interval: 1 }
    },
    yAxis: {
      type: 'value',
      scale: true,
      splitNumber: 3,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#8ba0b5', fontSize: 9 },
      splitLine: { lineStyle: { color: '#eef4fa', type: 'dashed' } }
    },
    series: [
      {
        name,
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 4,
        showSymbol: false,
        data: seriesData.values.length ? seriesData.values : [0],
        lineStyle: { width: 2, color },
        itemStyle: { color },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: areaColor },
            { offset: 1, color: 'rgba(255, 255, 255, 0)' }
          ])
        }
      }
    ]
  }
}

function initLiftAreaCharts() {
  if (speedEl.value) {
    if (!liftSpeedChart) liftSpeedChart = echarts.init(speedEl.value)
    liftSpeedChart.setOption(
      buildAreaOption(chartSeries.value.speed, '实时速度', 'm/s', '#3b82f6', 'rgba(59, 130, 246, 0.26)'),
      true
    )
  }
  if (weightEl.value) {
    if (!liftWeightChart) liftWeightChart = echarts.init(weightEl.value)
    liftWeightChart.setOption(
      buildAreaOption(chartSeries.value.weight, '实时载重', 'KG', '#10b981', 'rgba(16, 185, 129, 0.24)'),
      true
    )
  }
  if (heightEl.value) {
    if (!liftHeightChart) liftHeightChart = echarts.init(heightEl.value)
    liftHeightChart.setOption(
      buildAreaOption(chartSeries.value.height, '实时高度', 'm', '#f59e0b', 'rgba(245, 158, 11, 0.24)'),
      true
    )
  }
}

function updateChartData(apiData) {
  const list = Array.isArray(apiData) ? apiData : []
  const latest = list.slice(0, 7).reverse()
  const dates = []
  const speedValues = []
  const weightValues = []
  const heightValues = []
  latest.forEach((item) => {
    const date = parseTime(item.monitorTime)
    dates.push(Number.isNaN(date.getTime()) ? '--:--' : `${pad(date.getHours())}:${pad(date.getMinutes())}`)
    speedValues.push(Number(Number(item.speed || 0).toFixed(2)))
    weightValues.push(Number(Number(item.weight || 0).toFixed(0)))
    heightValues.push(Number(Number(item.height || 0).toFixed(1)))
  })
  chartSeries.value = {
    speed: { dates, values: speedValues },
    weight: { dates, values: weightValues },
    height: { dates, values: heightValues }
  }
}

async function loadLiftData(liftId, silent = false) {
  if (!liftId) return
  const seq = ++requestSeq
  if (!silent) loading.value = true
  try {
    const [alarmRes, eqpRes, realRes] = await Promise.all([
      elevatorAlarmData(liftId),
      elevatorEqpData(liftId),
      elevatorRealTimeWorkData(liftId)
    ])
    if (seq !== requestSeq) return

    const alarm = alarmRes || {}
    alarmNumber.value = {
      dayWarning: Number(alarm.todayWarning) || 0,
      allWarning: Number(alarm.totalWarning) || 0,
      dayAlarm: Number(alarm.todayAlarm) || 0,
      allAlarm: Number(alarm.totalAlarm) || 0
    }
    alarmTrendData.value = {
      days30Warning: Array.isArray(alarm.days30Warning) ? alarm.days30Warning : [],
      days30Alarm: Array.isArray(alarm.days30Alarm) ? alarm.days30Alarm : []
    }

    const eqp = eqpRes || {}
    const extra = eqp.extraParams || {}
    elevatorData.value = {
      name: eqp.assetName || '',
      assetCode: eqp.assetCode || '',
      cabinSize: extra.cabinSize || '--',
      ratedWeight: parseWeightKg(extra.ratedWeight),
      ascendingSpeed: parseFloat(extra.ascendingSpeed) || 0,
      ratedLoad: parseFloat(extra.ratedLoad) || 0,
      maxAscendingHeight: parseFloat(extra.maxAscendingHeight) || 0,
      basicHeight: parseFloat(extra.basicHeight) || 0
    }

    const list = Array.isArray(realRes) ? realRes : []
    if (list.length > 0) {
      const latest = list[0]
      elevator.value = {
        offlineDate: latest.monitorTime || '',
        weight: Number(latest.weight) || 0,
        height: Number(latest.height) || 0,
        speed: Number(latest.speed) || 0,
        bias: Number(latest.bias) || 0,
        numberOfPeople: Number(latest.numberOfPeople) || 0,
        liftingDirection: String(latest.liftingDirection ?? '1'),
        beforeLock: String(latest.beforeLock ?? '0'),
        afterLock: String(latest.afterLock ?? '0')
      }
    } else {
      elevator.value = {
        offlineDate: '',
        weight: 0,
        height: 0,
        speed: 0,
        bias: 0,
        numberOfPeople: 0,
        liftingDirection: '1',
        beforeLock: '0',
        afterLock: '0'
      }
    }

    updateChartData(list)
    updateTime.value = formatClock(new Date())

    await nextTick()
    initTrendChart()
    initLiftAreaCharts()
  } catch (error) {
    if (seq === requestSeq) ElMessage.error('加载升降机监测数据失败，请稍后重试')
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadedOnce.value = true
    }
  }
}

async function loadLiftList() {
  try {
    const list = await elevatorList()
    liftListData.value = list
    liftTabs.value = list.map((item, index) => ({
      id: item.assetId,
      name: item.assetName || `升降机#${index + 1}`,
      status: item.status || 'success',
      statusText: item.statusText || '运行中'
    }))
    if (list.length === 0) {
      loadedOnce.value = true
      return
    }
    const queryId = Number(route.query.assetId)
    let index = list.findIndex((item) => Number(item.assetId) === queryId)
    if (index < 0) index = 0
    activeTab.value = index
    currentLiftId.value = list[index].assetId
    await loadLiftData(currentLiftId.value)
  } catch (error) {
    loadedOnce.value = true
    ElMessage.error('加载升降机列表失败，请稍后重试')
  }
}

function switchLift(index) {
  if (index === activeTab.value) return
  const target = liftListData.value[index]
  if (!target) return
  activeTab.value = index
  currentLiftId.value = target.assetId
  loadLiftData(currentLiftId.value)
}

function trendClick(num) {
  if (trendIndex.value === num) return
  trendIndex.value = num
  initTrendChart()
}

function handleResize() {
  ;[trendChart, liftSpeedChart, liftWeightChart, liftHeightChart].forEach((chart) => {
    if (chart) chart.resize()
  })
}

onMounted(async () => {
  resizeHandler = handleResize
  window.addEventListener('resize', resizeHandler)
  await nextTick()
  initTrendChart()
  initLiftAreaCharts()
  loadLiftList()
  liftTimer = setInterval(() => {
    if (currentLiftId.value) loadLiftData(currentLiftId.value, true)
  }, 10000)
})

onBeforeUnmount(() => {
  clearInterval(liftTimer)
  liftTimer = null
  if (resizeHandler) {
    window.removeEventListener('resize', resizeHandler)
    resizeHandler = null
  }
  ;[trendChart, liftSpeedChart, liftWeightChart, liftHeightChart].forEach((chart) => {
    if (chart) chart.dispose()
  })
  trendChart = null
  liftSpeedChart = null
  liftWeightChart = null
  liftHeightChart = null
})
</script>

<style scoped>
.lift-page {
  gap: 14px;
}
.update-text {
  font-size: 12px;
  color: #7f94aa;
  font-variant-numeric: tabular-nums;
}

.lift-workspace {
  display: grid;
  grid-template-columns: minmax(248px, 1.1fr) minmax(0, 3fr) minmax(278px, 1.5fr);
  gap: 14px;
  align-items: stretch;
}

.col-left,
.col-mid,
.col-right {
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

/* 设备报警 */
.alarm-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  padding: 10px 12px 12px;
}
.alarm-block {
  position: relative;
  padding: 10px 10px 9px;
  border-radius: 11px;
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
.alarm-icon {
  position: absolute;
  right: 8px;
  top: 8px;
  width: 24px;
  height: 24px;
  opacity: 0.85;
}
.alarm-icon svg {
  width: 24px;
  height: 24px;
}
.alarm-block.warning .alarm-icon { color: #3b82f6; }
.alarm-block.danger .alarm-icon { color: #ef4444; }
.alarm-main {
  display: flex;
  flex-direction: column;
}
.alarm-value {
  font-size: 22px;
  font-weight: 800;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}
.alarm-block.warning .alarm-value { color: #2563eb; }
.alarm-block.danger .alarm-value { color: #dc2626; }
.alarm-label {
  margin-top: 3px;
  font-size: 10.5px;
  color: #6f859c;
}
.alarm-total {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-top: 7px;
  padding-top: 6px;
  border-top: 1px dashed rgba(130, 160, 195, 0.32);
  white-space: nowrap;
}
.alarm-total strong {
  font-size: 15px;
  font-weight: 800;
  color: #24425f;
  font-variant-numeric: tabular-nums;
}
.alarm-total span {
  font-size: 10px;
  color: #8297ac;
}

/* 趋势 */
.trend-panel .panel-head {
  padding-bottom: 8px;
}
.trend-switch {
  margin-left: auto;
  display: inline-flex;
  padding: 2px;
  border-radius: 7px;
  background: #eef4fb;
}
.trend-switch button {
  height: 22px;
  padding: 0 8px;
  border: none;
  border-radius: 5px;
  background: transparent;
  color: #6d859d;
  font-size: 10.5px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.16s;
}
.trend-switch button.active {
  background: #fff;
  color: #1d4ed8;
  box-shadow: 0 2px 6px rgba(37, 99, 235, 0.16);
}
.trend-chart {
  width: 100%;
  height: 168px;
}

/* 设备信息 */
.info-panel {
  flex: 1;
}
.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 2px 8px;
  padding: 8px 12px 12px;
}
.info-item {
  display: flex;
  align-items: stretch;
  gap: 6px;
  padding: 7px 2px;
  border-bottom: 1px solid #f0f5fa;
  min-width: 0;
}
.info-item.wide {
  grid-column: span 2;
}
.info-mark {
  width: 3px;
  border-radius: 3px;
  flex: none;
  min-height: 28px;
}
.info-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.info-label {
  font-size: 10px;
  color: #8ba0b5;
  line-height: 1.35;
  white-space: nowrap;
}
.info-value {
  margin-top: 1px;
  font-size: 11.5px;
  font-weight: 700;
  color: #1b3957;
  line-height: 1.4;
  word-break: break-all;
}

/* 设备切换 */
.tabs-panel {
  padding: 9px 12px;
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
  margin-left: 2px;
}
.lift-tabs {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
  overflow-x: auto;
  padding-bottom: 1px;
}
.lift-tab {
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
.lift-tab:hover {
  border-color: #b8d2f1;
  color: #1d4ed8;
}
.lift-tab.active {
  border-color: #2563eb;
  background: linear-gradient(135deg, #3b82f6, #1d4ed8);
  color: #fff;
  box-shadow: 0 6px 14px -10px rgba(37, 99, 235, 0.9);
}
.tab-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex: none;
}
.tab-dot.success { background: #22c55e; }
.tab-dot.warning { background: #f59e0b; }
.tab-dot.danger { background: #ef4444; }
.lift-tab.active .tab-dot {
  box-shadow: 0 0 0 3px rgba(255, 255, 255, 0.25);
}
.tabs-empty {
  font-size: 12px;
  color: #94a6b8;
}

/* 中间升降机实时可视化 */
.lift-panel {
  flex: 1;
  min-height: 500px;
  display: flex;
  flex-direction: column;
}
.lift-meta {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 11px 16px;
  border-bottom: 1px solid #edf3f9;
  background: linear-gradient(180deg, #fbfdff, #ffffff);
  flex-wrap: wrap;
}
.meta-inline {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  white-space: nowrap;
}
.meta-inline span {
  color: #8b9eb2;
}
.meta-inline strong {
  font-size: 12px;
  font-weight: 700;
  color: #1d4ed8;
}
.meta-inline strong.mono {
  font-variant-numeric: tabular-nums;
  font-size: 11.5px;
}
.live-pill {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 8px;
  border-radius: 999px;
  background: #e8faf5;
  color: #0f8a5f;
  font-size: 10.5px;
  font-weight: 700;
}
.live-pill i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.16);
}
.lift-stage {
  position: relative;
  flex: 1;
  min-height: 430px;
  overflow: hidden;
  background:
    radial-gradient(circle at 50% 48%, rgba(219, 234, 254, 0.85), rgba(244, 249, 255, 0.3) 48%, rgba(255, 255, 255, 0) 68%),
    linear-gradient(180deg, #f8fbff, #f2f8ff);
}
.stage-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(171, 199, 229, 0.22) 1px, transparent 1px),
    linear-gradient(90deg, rgba(171, 199, 229, 0.22) 1px, transparent 1px);
  background-size: 28px 28px;
  mask-image: radial-gradient(circle at 50% 50%, #000 30%, transparent 85%);
}
.stage-ring {
  position: absolute;
  left: 50%;
  top: 50%;
  border-radius: 50%;
  border: 1px dashed rgba(110, 160, 220, 0.35);
  transform: translate(-50%, -50%);
  pointer-events: none;
}
.ring-one {
  width: 280px;
  height: 280px;
}
.ring-two {
  width: 390px;
  height: 390px;
  border-color: rgba(110, 160, 220, 0.2);
}
.lift-visual {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 178px;
  transform: translate(-50%, -50%);
  z-index: 1;
}
.lift-visual svg {
  display: block;
  width: 100%;
  height: auto;
  filter: drop-shadow(0 14px 18px rgba(37, 99, 235, 0.16));
}

.lift-card {
  position: absolute;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 9px;
  width: 174px;
  padding: 9px 10px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.96);
  border: 1px solid #dce9f8;
  box-shadow: 0 12px 24px -14px rgba(37, 99, 235, 0.55);
  backdrop-filter: blur(4px);
}
.lift-card::after {
  content: '';
  position: absolute;
  top: 50%;
  width: 22px;
  height: 1px;
  background: linear-gradient(90deg, rgba(130, 170, 215, 0.75), rgba(130, 170, 215, 0));
  pointer-events: none;
}
.lift-card.card-weight,
.lift-card.card-speed {
  left: 12px;
}
.lift-card.card-weight::after,
.lift-card.card-speed::after {
  right: -22px;
}
.lift-card.card-height,
.lift-card.card-bias,
.lift-card.card-people {
  right: 12px;
}
.lift-card.card-height::after,
.lift-card.card-bias::after,
.lift-card.card-people::after {
  left: -22px;
  transform: rotate(180deg);
}
.lift-card.card-weight { top: 9%; }
.lift-card.card-speed { top: 37%; }
.lift-card.card-height { top: 5%; }
.lift-card.card-bias { top: 31%; }
.lift-card.card-people { top: 58%; }

.card-icon {
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: 9px;
  display: grid;
  place-items: center;
}
.card-icon svg {
  width: 19px;
  height: 19px;
}
.card-icon.blue { color: #2563eb; background: #e3efff; }
.card-icon.teal { color: #0d9488; background: #dff7f2; }
.card-icon.cyan { color: #0891b2; background: #dff7fb; }
.card-icon.purple { color: #7c3aed; background: #efe8ff; }
.card-icon.orange { color: #d97706; background: #fff0d8; }
.card-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.card-label {
  font-size: 10.5px;
  color: #7b90a6;
  white-space: nowrap;
}
.card-value {
  margin-top: 1px;
  font-size: 17px;
  font-weight: 800;
  color: #1d4ed8;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.card-value small {
  margin-left: 2px;
  font-size: 9.5px;
  font-weight: 600;
  color: #7f94aa;
}

/* 运行状态条 */
.status-strip {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}
.status-card {
  display: flex;
  align-items: center;
  gap: 9px;
  min-height: 62px;
  padding: 9px 11px;
  border-radius: 12px;
  background: #f1f7ff;
  border: 1px solid #d6e5f8;
  min-width: 0;
}
.status-icon {
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: 9px;
  display: grid;
  place-items: center;
}
.status-icon svg {
  width: 19px;
  height: 19px;
}
.status-icon.blue { color: #2563eb; background: #e0edff; }
.status-icon.teal { color: #0d9488; background: #dff7f2; }
.status-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.status-text strong {
  font-size: 13px;
  font-weight: 800;
  color: #2563eb;
  line-height: 1.3;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.status-text span {
  margin-top: 2px;
  font-size: 10px;
  color: #7f94aa;
  white-space: nowrap;
}
.status-card.normal {
  background: #eefaf5;
  border-color: #c9eedf;
}
.status-card.normal .status-icon { color: #0f8a5f; background: #d8f5e8; }
.status-card.normal .status-text strong { color: #0f8a5f; }
.status-card.warning {
  background: #fff8ea;
  border-color: #fbe3b4;
}
.status-card.warning .status-icon { color: #c2620a; background: #ffefd0; }
.status-card.warning .status-text strong { color: #c2620a; }
.status-card.danger {
  background: #fff1f1;
  border-color: #f9d2d2;
}
.status-card.danger .status-icon { color: #dc2626; background: #fee2e2; }
.status-card.danger .status-text strong { color: #dc2626; }

/* 右侧趋势 */
.side-chart-card {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.side-chart-card .panel-head {
  padding-bottom: 9px;
}
.side-chart {
  flex: 1;
  min-height: 190px;
  width: 100%;
}

@media (max-width: 1240px) {
  .lift-workspace {
    grid-template-columns: minmax(248px, 1fr) minmax(0, 2.4fr);
  }
  .col-right {
    grid-column: 1 / -1;
    flex-direction: row;
  }
  .side-chart-card {
    flex: 1;
  }
  .side-chart {
    min-height: 210px;
  }
}
@media (max-width: 980px) {
  .lift-workspace {
    grid-template-columns: minmax(0, 1fr);
  }
  .col-right {
    flex-direction: column;
  }
  .lift-stage {
    min-height: 460px;
  }
  .lift-card {
    width: 160px;
  }
}
@media (max-width: 620px) {
  .lift-card.card-weight,
  .lift-card.card-speed { left: 8px; }
  .lift-card.card-height,
  .lift-card.card-bias,
  .lift-card.card-people { right: 8px; }
  .lift-visual { width: 142px; }
  .status-strip { grid-template-columns: minmax(0, 1fr); }
}
</style>