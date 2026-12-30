<template>
  <div class="biz-page crane-page">
    <div class="biz-head">
      <div>
        <h1>塔机监测分析</h1>
        <p>实时掌握塔机运行状态、今日工作量、报警趋势及力矩 / 吊重变化，支持多台塔机切换监控</p>
      </div>
      <div class="biz-head-actions">
        <span class="live-chip"><span class="live-dot"></span>每 10 秒自动刷新</span>
        <span class="update-text">更新于 {{ updateTime || '--:--:--' }}</span>
        <span class="biz-tag blue plain">施工设备</span>
      </div>
    </div>

    <div
      v-loading="loading && !loadedOnce"
      class="crane-workspace"
      data-testid="tower-page"
      :data-asset-code="towerData.assetCode"
      element-loading-text="正在加载塔机监测数据..."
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
                data-testid="tower-trend-7"
                @click="trendClick(1)"
              >7日</button>
              <button
                type="button"
                :class="{ active: trendIndex === 2 }"
                data-testid="tower-trend-30"
                @click="trendClick(2)"
              >30日</button>
            </div>
          </div>
          <div ref="trendEl" class="trend-chart" data-testid="tower-trend-chart"></div>
        </section>

        <section class="panel-card info-panel">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>设备信息</h3>
            <span class="panel-sub">{{ towerData.name || '--' }}</span>
          </div>
          <div class="info-grid" data-testid="tower-info-grid">
            <div v-for="item in towerInfoList" :key="item.label" class="info-item">
              <i class="info-mark" :style="{ background: item.color }"></i>
              <div class="info-text">
                <span class="info-label">{{ item.label }}</span>
                <span class="info-value">{{ item.value }}</span>
              </div>
            </div>
          </div>
        </section>
      </div>

      <!-- 中间：塔吊切换 + 设备状态 + 实时工作数据 -->
      <div class="col-mid">
        <section class="panel-card tabs-panel">
          <div class="tabs-row">
            <div class="tabs-title">
              <span class="bar"></span>
              <h3>塔吊设备</h3>
              <span class="panel-sub">共 {{ towerTabs.length }} 台</span>
            </div>
            <div class="tower-tabs" data-testid="tower-tabs">
              <button
                v-for="(tab, index) in towerTabs"
                :key="tab.id"
                type="button"
                class="tower-tab"
                :class="{ active: activeTab === index }"
                :data-testid="`tower-tab-${index}`"
                @click="switchTower(index)"
              >
                <span class="tab-dot" :class="tab.status"></span>
                <span class="tab-name">{{ tab.name }}</span>
              </button>
              <span v-if="towerTabs.length === 0" class="tabs-empty">暂无塔吊设备</span>
            </div>
          </div>
        </section>

        <section class="panel-card machine-panel">
          <div class="machine-grid">
            <!-- 塔机示意与编号 -->
            <div class="machine-visual">
              <div class="visual-stage">
                <svg viewBox="0 0 220 190" fill="none" aria-hidden="true">
                  <defs>
                    <linearGradient id="craneSky" x1="0" y1="0" x2="1" y2="1">
                      <stop offset="0%" stop-color="#f2f8ff" />
                      <stop offset="100%" stop-color="#dfeeff" />
                    </linearGradient>
                    <linearGradient id="craneBlue" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="0%" stop-color="#3b82f6" />
                      <stop offset="100%" stop-color="#1d4ed8" />
                    </linearGradient>
                  </defs>
                  <rect x="4" y="4" width="212" height="182" rx="14" fill="url(#craneSky)" />
                  <path d="M4 148H216" stroke="#b9d3ee" stroke-width="1.4" stroke-dasharray="5 5" />
                  <path d="M22 166H198" stroke="#9fbddc" stroke-width="2" stroke-linecap="round" />
                  <rect x="74" y="160" width="54" height="9" rx="2" fill="#c7d9ec" />
                  <!-- 塔身 -->
                  <path d="M86 160V56M112 160V56" stroke="#1e40af" stroke-width="3.4" stroke-linecap="round" />
                  <path d="M86 64L112 78M112 64L86 78M86 82L112 96M112 82L86 96M86 100L112 114M112 100L86 114M86 118L112 132M112 118L86 132M86 136L112 150M112 136L86 150" stroke="#6ea6ef" stroke-width="1.8" />
                  <path d="M86 56H112" stroke="#1e40af" stroke-width="4" />
                  <!-- 回转与驾驶室 -->
                  <rect x="78" y="50" width="42" height="7" rx="2.5" fill="#1d4ed8" />
                  <rect x="114" y="42" width="18" height="13" rx="3" fill="#17324f" />
                  <rect x="117" y="45" width="11" height="6" rx="1.2" fill="#93c5fd" />
                  <!-- 起重臂与平衡臂 -->
                  <path d="M28 46H190" stroke="#1d4ed8" stroke-width="4" stroke-linecap="round" />
                  <path d="M44 46L96 24L152 46" stroke="#3b82f6" stroke-width="2.5" stroke-linejoin="round" />
                  <path d="M96 24V46M96 24L188 45M96 24L30 46" stroke="#84b6f5" stroke-width="1.5" />
                  <rect x="16" y="48" width="30" height="12" rx="2.4" fill="#17324f" />
                  <path d="M22 51H40M22 55H40" stroke="#7da8d9" stroke-width="1.2" />
                  <!-- 吊钩 -->
                  <path d="M166 48V106" stroke="#1e40af" stroke-width="1.6" />
                  <path d="M166 106v8M161 114a5 5 0 1010 0" stroke="#17324f" stroke-width="2.2" stroke-linecap="round" />
                  <rect x="156" y="120" width="20" height="13" rx="2.5" fill="#f59e0b" />
                  <path d="M160 120v-4h12v4" stroke="#d97706" stroke-width="2" />
                  <!-- 限位标识 -->
                  <circle cx="118" cy="66" r="3" fill="#34d399" />
                  <path d="M128 40l3-5 3 5M134 46h10" stroke="#60a5fa" stroke-width="1.4" stroke-linecap="round" />
                </svg>
              </div>
              <div class="visual-meta">
                <div class="meta-item">
                  <span>设备编号</span>
                  <strong>{{ towerData.assetCode || '--' }}</strong>
                </div>
                <div class="meta-item">
                  <span>数据获取时间</span>
                  <strong class="time">{{ tower.getDataDate || '--' }}</strong>
                </div>
              </div>
            </div>

            <!-- 运行状态 -->
            <div class="running-status">
              <div class="section-mini-head">今日运行状态</div>
              <div class="status-list" data-testid="tower-status-list">
                <div class="status-row">
                  <span class="status-value">{{ workingMinutes }}<small>min</small></span>
                  <span class="status-label">工作时长</span>
                </div>
                <div class="status-row">
                  <span class="status-value">{{ runningStatus.totalTimes }}<small>次</small></span>
                  <span class="status-label">今日吊次</span>
                </div>
                <div class="status-row">
                  <span class="status-value">{{ formatNumber(runningStatus.totalLoad, 1) }}<small>T</small></span>
                  <span class="status-label">今日吊重</span>
                </div>
                <div class="status-row">
                  <span class="status-value">{{ formatNumber(runningStatus.totalEffect, 2) }}<small>T/min</small></span>
                  <span class="status-label">今日功效</span>
                </div>
                <div class="status-row">
                  <span class="status-value" :class="{ danger: runningStatus.totalAlarm > 0 }">{{ runningStatus.totalAlarm }}<small>次</small></span>
                  <span class="status-label">今日报警</span>
                </div>
              </div>
            </div>

            <!-- 回转角度仪表盘 -->
            <div class="rotate-box">
              <div class="section-mini-head">回转角度</div>
              <div ref="rotateEl" class="rotate-chart" data-testid="tower-rotate-chart"></div>
              <div class="rotate-foot">
                <span class="rotate-icon">
                  <svg viewBox="0 0 24 24" fill="none">
                    <path d="M20 12a8 8 0 11-2.3-5.6M20 4.5v4h-4" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                  </svg>
                </span>
                <strong>{{ formatNumber(tower.rotation, 1) }}°</strong>
                <span>回转</span>
              </div>
            </div>
          </div>
        </section>

        <section class="panel-card realtime-panel">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>实时工作数据</h3>
            <span class="panel-sub">10 秒刷新 · 力矩 = 幅度 × 吊重</span>
          </div>
          <div class="realtime-grid" data-testid="tower-realtime-grid">
            <div v-for="card in realtimeCards" :key="card.key" class="rt-card">
              <span class="rt-icon" :class="card.tone">
                <svg v-if="card.icon === 'weight'" viewBox="0 0 24 24" fill="none">
                  <path d="M12 4v4M6 8h12l2.2 11H3.8L6 8z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                  <circle cx="12" cy="4" r="1.6" fill="currentColor" />
                  <path d="M9 13h6M12 13v3" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
                </svg>
                <svg v-else-if="card.icon === 'amplitude'" viewBox="0 0 24 24" fill="none">
                  <path d="M3.5 17.5h17M5 17.5L17 6M13.5 6H17v3.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
                  <path d="M8 17.5v-3M12 17.5v-5.5M16 17.5v-8" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
                </svg>
                <svg v-else-if="card.icon === 'obliquity'" viewBox="0 0 24 24" fill="none">
                  <path d="M4 20h16M12 4v16M12 4l5 16" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
                  <path d="M12 13a8 8 0 014.6 7.2" stroke="currentColor" stroke-width="1.5" />
                  <circle cx="12" cy="13" r="1.5" fill="currentColor" />
                </svg>
                <svg v-else-if="card.icon === 'wind'" viewBox="0 0 24 24" fill="none">
                  <path d="M3 8h10a3 3 0 10-3-3M3 12h15a3 3 0 11-3 3M3 16h7a2.5 2.5 0 11-2.5 2.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
                </svg>
                <svg v-else-if="card.icon === 'moment'" viewBox="0 0 24 24" fill="none">
                  <circle cx="12" cy="12" r="8.5" stroke="currentColor" stroke-width="1.7" />
                  <path d="M12 12l5-3.2M12 12l-1.5 5.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
                  <circle cx="12" cy="12" r="1.8" fill="currentColor" />
                </svg>
                <svg v-else viewBox="0 0 24 24" fill="none">
                  <path d="M12 3.5l3 6 6 1-4.5 4.4 1.1 6.1L12 18l-5.6 3 1.1-6.1L3 10.5l6-1 3-6z" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round" />
                  <path d="M12 8v7M9 11l3-3 3 3" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </span>
              <div class="rt-text">
                <span class="rt-value">{{ card.value }}<small>{{ card.unit }}</small></span>
                <span class="rt-label">{{ card.label }}</span>
              </div>
            </div>
          </div>
        </section>
      </div>

      <!-- 右侧：实时力矩 / 实时吊重趋势 -->
      <div class="col-right">
        <section class="panel-card side-chart-card">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>实时力矩</h3>
            <span class="panel-sub">M·T</span>
          </div>
          <div ref="momentEl" class="side-chart" data-testid="tower-moment-chart"></div>
        </section>
        <section class="panel-card side-chart-card">
          <div class="panel-head">
            <span class="bar"></span>
            <h3>实时吊重</h3>
            <span class="panel-sub">T</span>
          </div>
          <div ref="weightEl" class="side-chart" data-testid="tower-weight-chart"></div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import {
  towerList,
  towerAlarmData,
  towerEqpData,
  towerWorkInfoData,
  towerRealTimeWorkData
} from '@/api/towerCrane'

const route = useRoute()

const loading = ref(false)
const loadedOnce = ref(false)
const updateTime = ref('')
const activeTab = ref(0)
const towerTabs = ref([])
const towerListData = ref([])
const currentTowerId = ref(null)
const trendIndex = ref(1)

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

const towerData = ref({
  name: '',
  assetCode: '',
  maxWeight: 0,
  ratedTorque: 0,
  foreArmLength: 0,
  rearArmLength: 0,
  maxHeight: 0,
  ratedLoad: 0
})

const runningStatus = ref({
  totalWorkTime: 0,
  totalTimes: 0,
  totalLoad: 0,
  totalAlarm: 0,
  totalEffect: 0
})

const tower = ref({
  getDataDate: '',
  rotation: 0,
  weight: 0,
  amplitude: 0,
  obliguity: 0,
  windSpeed: 0,
  height: 0
})

const trendData = ref({
  dates: [],
  moment: [],
  weight: []
})

const trendEl = ref(null)
const rotateEl = ref(null)
const momentEl = ref(null)
const weightEl = ref(null)

let trendChart = null
let rotateChart = null
let momentChart = null
let weightChart = null
let timer = null
let requestSeq = 0
let resizeHandler = null

const workingMinutes = computed(() => {
  const raw = Number(runningStatus.value.totalWorkTime) || 0
  return (raw / 60).toFixed(2)
})

const towerInfoList = computed(() => [
  { label: '设备名称', value: towerData.value.name || '--', color: '#2563eb' },
  { label: '设备编号', value: towerData.value.assetCode || '--', color: '#3b82f6' },
  { label: '最大吊重', value: `${towerData.value.maxWeight}T`, color: '#60a5fa' },
  { label: '额定力矩', value: `${towerData.value.ratedTorque}T·M`, color: '#34d399' },
  { label: '前臂长', value: `${towerData.value.foreArmLength}米`, color: '#10b981' },
  { label: '后臂长', value: `${towerData.value.rearArmLength}米`, color: '#fbbf24' },
  { label: '最大吊高', value: `${towerData.value.maxHeight}米`, color: '#fb923c' },
  { label: '额定吊重', value: `${towerData.value.ratedLoad}T`, color: '#f87171' }
])

const realtimeCards = computed(() => [
  { key: 'weight', icon: 'weight', tone: 'blue', label: '吊重', value: formatNumber(tower.value.weight, 2), unit: 'T' },
  { key: 'amplitude', icon: 'amplitude', tone: 'cyan', label: '幅度', value: formatNumber(tower.value.amplitude, 1), unit: 'M' },
  { key: 'obliquity', icon: 'obliquity', tone: 'purple', label: '倾度', value: formatNumber(tower.value.obliguity, 2), unit: '度' },
  { key: 'windSpeed', icon: 'wind', tone: 'teal', label: '风速', value: formatNumber(tower.value.windSpeed, 1), unit: 'm/s' },
  { key: 'moment', icon: 'moment', tone: 'orange', label: '力矩', value: formatNumber(Number(tower.value.amplitude) * Number(tower.value.weight), 2), unit: 'M·T' },
  { key: 'height', icon: 'height', tone: 'green', label: '高度', value: formatNumber(tower.value.height, 1), unit: 'M' }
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

function initRotateChart() {
  if (!rotateEl.value) return
  if (!rotateChart) rotateChart = echarts.init(rotateEl.value)
  const option = {
    series: [
      {
        type: 'gauge',
        center: ['50%', '54%'],
        radius: '90%',
        min: 0,
        max: 360,
        splitNumber: 12,
        startAngle: 225,
        endAngle: -45,
        axisLine: {
          lineStyle: { width: 6, color: [[1, '#e6eef8']] }
        },
        progress: {
          show: true,
          width: 6,
          itemStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
              { offset: 0, color: '#38bdf8' },
              { offset: 1, color: '#2563eb' }
            ])
          }
        },
        pointer: {
          width: 3,
          length: '60%',
          itemStyle: { color: '#1d4ed8' }
        },
        anchor: {
          show: true,
          size: 7,
          showAbove: true,
          itemStyle: { color: '#1d4ed8', borderColor: '#fff', borderWidth: 2 }
        },
        axisTick: { distance: -8, length: 3, lineStyle: { color: '#b8cde2', width: 1 } },
        splitLine: { distance: -9, length: 8, lineStyle: { color: '#9fb9d4', width: 1.2 } },
        axisLabel: {
          distance: 13,
          color: '#8ba0b5',
          fontSize: 8.5,
          formatter: (value) => (Number(value) % 90 === 0 ? String(value) : '')
        },
        detail: { show: false },
        data: [{ value: Number(tower.value.rotation) || 0 }]
      }
    ]
  }
  rotateChart.setOption(option, true)
}

function updateRotateChart() {
  if (!rotateChart) return
  rotateChart.setOption({
    series: [{ data: [{ value: Number(tower.value.rotation) || 0 }] }]
  })
}

function buildTrendOption(values, name, unit, color, areaColor) {
  return {
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 45, 74, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 11 },
      valueFormatter: (value) => `${value} ${unit}`
    },
    grid: { top: 14, left: 38, right: 22, bottom: 22 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trendData.value.dates,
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
        data: values,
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

function initMomentWeightChart() {
  if (momentEl.value) {
    if (!momentChart) momentChart = echarts.init(momentEl.value)
    momentChart.setOption(
      buildTrendOption(trendData.value.moment, '实时力矩', 'M·T', '#2563eb', 'rgba(37, 99, 235, 0.22)'),
      true
    )
  }
  if (weightEl.value) {
    if (!weightChart) weightChart = echarts.init(weightEl.value)
    weightChart.setOption(
      buildTrendOption(trendData.value.weight, '实时吊重', 'T', '#0d9488', 'rgba(13, 148, 136, 0.22)'),
      true
    )
  }
}

function updateTrendData(list) {
  const latest = Array.isArray(list) ? list.slice(0, 7).reverse() : []
  const dates = []
  const momentValues = []
  const weightValues = []
  latest.forEach((item) => {
    const date = parseTime(item.monitorTime)
    dates.push(Number.isNaN(date.getTime()) ? '--:--' : `${pad(date.getHours())}:${pad(date.getMinutes())}`)
    const weight = Number(item.weight) || 0
    const amplitude = Number(item.amplitude) || 0
    const moment = item.moment !== undefined && item.moment !== null ? Number(item.moment) : weight * amplitude
    momentValues.push(Number.isFinite(moment) ? Number(moment.toFixed(2)) : 0)
    weightValues.push(Number(weight.toFixed(2)))
  })
  trendData.value = {
    dates: dates.length ? dates : ['--:--'],
    moment: momentValues.length ? momentValues : [0],
    weight: weightValues.length ? weightValues : [0]
  }
}

async function loadTowerData(towerId, silent = false) {
  if (!towerId) return
  const seq = ++requestSeq
  if (!silent) loading.value = true
  try {
    const [alarmRes, eqpRes, workRes, realRes] = await Promise.all([
      towerAlarmData(towerId),
      towerEqpData(towerId),
      towerWorkInfoData(towerId),
      towerRealTimeWorkData(towerId)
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
    towerData.value = {
      name: eqp.assetName || '',
      assetCode: eqp.assetCode || '',
      maxWeight: parseNumber(extra.maxLoad),
      ratedTorque: parseNumber(extra.ratedMoment),
      foreArmLength: parseNumber(extra.forwardArmLength),
      rearArmLength: parseNumber(extra.backwardArmLength),
      maxHeight: parseNumber(extra.maxHeight),
      ratedLoad: parseNumber(extra.ratedLoad)
    }

    const work = workRes || {}
    runningStatus.value = {
      totalWorkTime: Number(work.totalWorkTime) || 0,
      totalTimes: Number(work.totalTimes) || 0,
      totalLoad: Number(work.totalLoad) || 0,
      totalAlarm: Number(work.totalAlarm) || 0,
      totalEffect: Number(work.totalEffect) || 0
    }

    const list = Array.isArray(realRes) ? realRes : []
    if (list.length > 0) {
      const latest = list[0]
      tower.value = {
        getDataDate: latest.monitorTime || '',
        rotation: Number(latest.rotation) || 0,
        weight: Number(latest.weight) || 0,
        amplitude: Number(latest.amplitude) || 0,
        obliguity: Number(latest.obliguity) || 0,
        windSpeed: Number(latest.windSpeed) || 0,
        height: Number(latest.height) || 0
      }
    } else {
      tower.value = {
        getDataDate: '',
        rotation: 0,
        weight: 0,
        amplitude: 0,
        obliguity: 0,
        windSpeed: 0,
        height: 0
      }
    }
    updateTrendData(list)
    updateTime.value = formatClock(new Date())

    await nextTick()
    initTrendChart()
    initMomentWeightChart()
    updateRotateChart()
  } catch (error) {
    if (seq === requestSeq) ElMessage.error('加载塔吊监测数据失败，请稍后重试')
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadedOnce.value = true
    }
  }
}

function parseNumber(value) {
  const num = parseFloat(value)
  return Number.isFinite(num) ? num : 0
}

async function loadTowerList() {
  try {
    const list = await towerList()
    towerListData.value = list
    towerTabs.value = list.map((item, index) => ({
      id: item.assetId,
      name: item.assetName || `塔吊#${index + 1}`,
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
    currentTowerId.value = list[index].assetId
    await loadTowerData(currentTowerId.value)
  } catch (error) {
    loadedOnce.value = true
    ElMessage.error('加载塔吊列表失败，请稍后重试')
  }
}

function switchTower(index) {
  if (index === activeTab.value) return
  const target = towerListData.value[index]
  if (!target) return
  activeTab.value = index
  currentTowerId.value = target.assetId
  loadTowerData(currentTowerId.value)
}

function trendClick(num) {
  if (trendIndex.value === num) return
  trendIndex.value = num
  initTrendChart()
}

function handleResize() {
  ;[trendChart, rotateChart, momentChart, weightChart].forEach((chart) => {
    if (chart) chart.resize()
  })
}

onMounted(async () => {
  resizeHandler = handleResize
  window.addEventListener('resize', resizeHandler)
  await nextTick()
  initTrendChart()
  initRotateChart()
  initMomentWeightChart()
  loadTowerList()
  timer = setInterval(() => {
    if (currentTowerId.value) loadTowerData(currentTowerId.value, true)
  }, 10000)
})

onBeforeUnmount(() => {
  clearInterval(timer)
  timer = null
  if (resizeHandler) {
    window.removeEventListener('resize', resizeHandler)
    resizeHandler = null
  }
  ;[trendChart, rotateChart, momentChart, weightChart].forEach((chart) => {
    if (chart) chart.dispose()
  })
  trendChart = null
  rotateChart = null
  momentChart = null
  weightChart = null
})
</script>

<style scoped>
.crane-page {
  gap: 14px;
}
.update-text {
  font-size: 12px;
  color: #7f94aa;
  font-variant-numeric: tabular-nums;
}

.crane-workspace {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 2.85fr) minmax(0, 1fr);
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

/* 报警统计 */
.alarm-panel .panel-head {
  padding-bottom: 9px;
}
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
.alarm-block.warning .alarm-icon {
  color: #3b82f6;
}
.alarm-block.danger .alarm-icon {
  color: #ef4444;
}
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
.alarm-block.warning .alarm-value {
  color: #2563eb;
}
.alarm-block.danger .alarm-value {
  color: #dc2626;
}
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

/* 报警趋势 */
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
.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 2px 8px;
  padding: 8px 12px 12px;
}
.info-item {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  padding: 7px 2px;
  border-bottom: 1px solid #f0f5fa;
  min-width: 0;
}
.info-mark {
  width: 3px;
  height: 26px;
  margin-top: 2px;
  border-radius: 3px;
  flex: none;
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

/* 塔吊切换 */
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
.tower-tabs {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
  overflow-x: auto;
  padding-bottom: 1px;
}
.tower-tab {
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
.tower-tab:hover {
  border-color: #b8d2f1;
  color: #1d4ed8;
}
.tower-tab.active {
  border-color: #2563eb;
  background: linear-gradient(135deg, #3b82f6, #1d4ed8);
  color: #fff;
  box-shadow: 0 6px 14px -8px rgba(37, 99, 235, 0.9);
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
.tower-tab.active .tab-dot {
  box-shadow: 0 0 0 3px rgba(255, 255, 255, 0.25);
}
.tabs-empty {
  font-size: 12px;
  color: #94a6b8;
}

/* 中间设备状态 */
.machine-panel {
  padding: 4px 0;
}
.machine-grid {
  display: grid;
  grid-template-columns: 170px minmax(0, 1fr) 168px;
  gap: 12px;
  padding: 12px 14px 14px;
  align-items: stretch;
}
.machine-visual {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}
.visual-stage {
  width: 100%;
  aspect-ratio: 220 / 190;
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid #dbe9f8;
  background: #eef6ff;
}
.visual-stage svg {
  display: block;
  width: 100%;
  height: 100%;
}
.visual-meta {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.meta-item {
  display: flex;
  flex-direction: column;
  gap: 1px;
  padding: 5px 7px;
  border-radius: 7px;
  background: #f5f9fe;
  border: 1px solid #e8f1fb;
  min-width: 0;
}
.meta-item span {
  font-size: 9.5px;
  color: #8ba0b5;
  line-height: 1.3;
}
.meta-item strong {
  font-size: 11px;
  font-weight: 700;
  color: #1d4ed8;
  line-height: 1.35;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-variant-numeric: tabular-nums;
}
.meta-item strong.time {
  font-size: 10.5px;
}

.section-mini-head {
  font-size: 11.5px;
  font-weight: 700;
  color: #68819a;
  letter-spacing: 0.2px;
  margin-bottom: 8px;
}
.running-status {
  min-width: 0;
}
.status-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 7px 10px;
  border-radius: 9px;
  background: linear-gradient(90deg, #f4f9ff, #fbfdff);
  border: 1px solid #e4eefb;
}
.status-value {
  font-size: 16px;
  font-weight: 800;
  color: #2563eb;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.status-value.danger {
  color: #dc2626;
}
.status-value small {
  margin-left: 2px;
  font-size: 9.5px;
  font-weight: 600;
  color: #8ba0b5;
}
.status-label {
  font-size: 11px;
  color: #647d96;
  white-space: nowrap;
}

.rotate-box {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.rotate-chart {
  width: 100%;
  flex: 1;
  min-height: 158px;
}
.rotate-foot {
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 4px;
  margin-top: 2px;
  padding: 5px 0 0;
  color: #7f94aa;
  font-size: 10.5px;
}
.rotate-icon {
  width: 18px;
  height: 18px;
  color: #3b82f6;
  align-self: center;
}
.rotate-icon svg {
  width: 18px;
  height: 18px;
}
.rotate-foot strong {
  font-size: 18px;
  font-weight: 800;
  color: #2563eb;
  font-variant-numeric: tabular-nums;
}

/* 实时工作数据 */
.realtime-panel .panel-head {
  padding-bottom: 9px;
}
.realtime-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 9px;
  padding: 10px 14px 14px;
}
.rt-card {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 10px;
  border-radius: 10px;
  background: #f5f9ff;
  border: 1px solid #e2edfb;
  min-width: 0;
}
.rt-icon {
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: 9px;
  display: grid;
  place-items: center;
}
.rt-icon svg {
  width: 19px;
  height: 19px;
}
.rt-icon.blue { color: #2563eb; background: #e3efff; }
.rt-icon.cyan { color: #0891b2; background: #dff7fb; }
.rt-icon.purple { color: #7c3aed; background: #efe8ff; }
.rt-icon.teal { color: #0d9488; background: #dff7f2; }
.rt-icon.orange { color: #d97706; background: #fff0d8; }
.rt-icon.green { color: #16a34a; background: #e2f8e9; }
.rt-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.rt-value {
  font-size: 16px;
  font-weight: 800;
  color: #1d4ed8;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.rt-value small {
  margin-left: 2px;
  font-size: 9.5px;
  font-weight: 600;
  color: #7f94aa;
}
.rt-label {
  margin-top: 2px;
  font-size: 10.5px;
  color: #7b90a6;
  white-space: nowrap;
}

/* 右侧实时趋势 */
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
  min-height: 260px;
  width: 100%;
}

@media (max-width: 1240px) {
  .crane-workspace {
    grid-template-columns: minmax(0, 1fr) minmax(0, 2.6fr);
  }
  .col-right {
    grid-column: 1 / -1;
    flex-direction: row;
  }
  .side-chart-card {
    flex: 1;
  }
  .side-chart {
    min-height: 220px;
  }
}
@media (max-width: 980px) {
  .crane-workspace {
    grid-template-columns: minmax(0, 1fr);
  }
  .col-right {
    flex-direction: column;
  }
  .machine-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .visual-stage {
    max-width: 240px;
    margin: 0 auto;
  }
  .rotate-chart {
    min-height: 190px;
  }
}
</style>