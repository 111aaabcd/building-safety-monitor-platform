<template>
  <div class="biz-page env-monitor-page">
    <div class="biz-head">
      <div>
        <h1>环境实时监测</h1>
        <p>全方位实时监控施工现场环境参数，集成 24 小时趋势、空气质量等级、设备状态与喷淋联动记录</p>
      </div>
      <div class="biz-head-actions">
        <span class="live-chip"><span class="live-dot"></span>每 10 秒自动刷新</span>
        <span class="update-time">更新于 {{ updateTime }}</span>
        <button type="button" class="biz-btn biz-btn-ghost" :disabled="loading" @click="manualRefresh">
          <svg viewBox="0 0 20 20" fill="none"><path d="M16 10a6 6 0 11-1.8-4.3M16 3.5v3.2h-3.2" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" /></svg>
          {{ loading ? '刷新中...' : '刷新数据' }}
        </button>
      </div>
    </div>

    <div v-loading="loading && !loadedOnce" class="env-board">
      <!-- 1. 24小时空气质量数据 -->
      <section class="env-panel panel-air">
        <div class="panel-head">
          <div class="panel-title-wrap">
            <span class="panel-icon blue">
              <svg viewBox="0 0 24 24" fill="none"><path d="M4 17l4-5 4 3 4-6 4 4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" /><path d="M3 20h18" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" /></svg>
            </span>
            <div>
              <h3>24小时空气质量数据</h3>
              <p>PM2.5 与 PM10 浓度变化趋势</p>
            </div>
          </div>
          <span class="mini-unit">μg/m³</span>
        </div>
        <div ref="airQualityChartEl" class="chart-box" style="height: 220px"></div>
      </section>

      <!-- 2. 实时数据 -->
      <section class="env-panel panel-realtime">
        <div class="panel-head">
          <div class="panel-title-wrap">
            <span class="panel-icon teal">
              <svg viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="8.5" stroke="currentColor" stroke-width="1.7" /><path d="M12 7.5V12l3 2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" /></svg>
            </span>
            <div>
              <h3>实时数据</h3>
              <p>扬尘噪声监测点实时采集值</p>
            </div>
          </div>
          <span class="live-mini">LIVE</span>
        </div>
        <div class="rt-grid">
          <div class="rt-card">
            <span class="rt-icon blue">
              <svg viewBox="0 0 24 24" fill="none"><path d="M10 13.5V6a2 2 0 114 0v7.5a4 4 0 11-4 0z" stroke="currentColor" stroke-width="1.8" /><path d="M12 10v5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            </span>
            <div class="rt-text"><span class="rt-label">温度</span><span class="rt-value">{{ showValue(realTimeData.temp) }}<small>℃</small></span></div>
          </div>
          <div class="rt-card">
            <span class="rt-icon cyan">
              <svg viewBox="0 0 24 24" fill="none"><path d="M12 3.5s6 6.4 6 10.4a6 6 0 11-12 0c0-4 6-10.4 6-10.4z" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" /><path d="M9.5 14.5a2.8 2.8 0 002.5 2.3" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            </span>
            <div class="rt-text"><span class="rt-label">湿度</span><span class="rt-value">{{ showValue(realTimeData.humi) }}<small>%</small></span></div>
          </div>
          <div class="rt-card">
            <span class="rt-icon teal">
              <svg viewBox="0 0 24 24" fill="none"><path d="M3 8h10a3 3 0 10-3-3M3 12h15a3 3 0 11-3 3M3 16h7a2.5 2.5 0 11-2.5 2.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            </span>
            <div class="rt-text"><span class="rt-label">风速</span><span class="rt-value">{{ showValue(realTimeData.windSpeed) }}<small>m/s</small></span></div>
          </div>
          <div class="rt-card">
            <span class="rt-icon purple">
              <svg viewBox="0 0 24 24" fill="none"><path d="M5 10v4h3l4 3.5v-11L8 10H5z" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" /><path d="M15.5 9a4 4 0 010 6M18 6.5a7.5 7.5 0 010 11" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            </span>
            <div class="rt-text"><span class="rt-label">噪声</span><span class="rt-value">{{ showValue(realTimeData.noise) }}<small>dB</small></span></div>
          </div>
          <div class="rt-card">
            <span class="rt-icon orange">
              <svg viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="8.5" stroke="currentColor" stroke-width="1.7" /><path d="M15.5 8.5l-2 5-5 2 2-5 5-2z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" /></svg>
            </span>
            <div class="rt-text"><span class="rt-label">风向</span><span class="rt-value rt-value-text">{{ showValue(realTimeData.windDir) }}</span></div>
          </div>
          <div class="rt-card">
            <span class="rt-icon slate">
              <svg viewBox="0 0 24 24" fill="none"><path d="M4 15a8 8 0 1116 0" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /><path d="M12 15l4-4" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /><circle cx="12" cy="15" r="1.6" fill="currentColor" /></svg>
            </span>
            <div class="rt-text"><span class="rt-label">气压</span><span class="rt-value">{{ showValue(realTimeData.airPres) }}<small>kPa</small></span></div>
          </div>
        </div>
      </section>

      <!-- 3. 历史空气质量分析 -->
      <section class="env-panel panel-history">
        <div class="panel-head">
          <div class="panel-title-wrap">
            <span class="panel-icon green">
              <svg viewBox="0 0 24 24" fill="none"><path d="M12 3.5a8.5 8.5 0 108.5 8.5H12V3.5z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" /><path d="M14.5 3.9A8.5 8.5 0 0120.1 9.5h-5.6V3.9z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" /></svg>
            </span>
            <div>
              <h3>历史空气质量分析</h3>
              <p>各空气质量等级天数占比</p>
            </div>
          </div>
        </div>
        <div ref="historyAirQualityChartEl" class="chart-box" style="height: 228px"></div>
      </section>

      <!-- 4. 噪声数据 -->
      <section class="env-panel panel-noise">
        <div class="panel-head">
          <div class="panel-title-wrap">
            <span class="panel-icon purple">
              <svg viewBox="0 0 24 24" fill="none"><path d="M4 13v-2h3l4-3.5v9L7 13H4z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" /><path d="M15 9.5a3.5 3.5 0 010 5M17.5 7a7 7 0 010 10" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" /></svg>
            </span>
            <div>
              <h3>噪声数据监控</h3>
              <p>24 小时噪声变化趋势 · 单位：分贝</p>
            </div>
          </div>
        </div>
        <div ref="noiseChartEl" class="chart-box" style="height: 178px"></div>
      </section>

      <!-- 5. 空气质量仪表盘 -->
      <section class="env-panel panel-gauge">
        <div class="panel-head">
          <div class="panel-title-wrap">
            <span class="panel-icon orange">
              <svg viewBox="0 0 24 24" fill="none"><path d="M4 16a8 8 0 1116 0" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" /><path d="M12 16l4.5-5.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" /><circle cx="12" cy="16" r="1.8" fill="currentColor" /><path d="M6.5 16h1.5M16 16h1.5M12 8.5V10" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" /></svg>
            </span>
            <div>
              <h3>空气质量仪表盘</h3>
              <p>颗粒物实时浓度 · μg/m³</p>
            </div>
          </div>
        </div>
        <div class="gauge-grid">
          <div class="gauge-cell"><div ref="tspChartEl" class="chart-box" style="height: 142px"></div></div>
          <div class="gauge-cell"><div ref="pm10ChartEl" class="chart-box" style="height: 142px"></div></div>
          <div class="gauge-cell"><div ref="pm25ChartEl" class="chart-box" style="height: 142px"></div></div>
        </div>
        <div class="gauge-hint">
          <span><i class="dot green"></i>清洁</span>
          <span><i class="dot orange"></i>偏高</span>
          <span><i class="dot red"></i>超标</span>
        </div>
      </section>

      <!-- 6. 喷淋启停记录 -->
      <section class="env-panel panel-spray">
        <div class="panel-head">
          <div class="panel-title-wrap">
            <span class="panel-icon cyan">
              <svg viewBox="0 0 24 24" fill="none"><path d="M12 3.5s5.5 6 5.5 9.7a5.5 5.5 0 11-11 0C6.5 9.5 12 3.5 12 3.5z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" /><path d="M9.5 14.2a2.6 2.6 0 002.3 2.1" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" /></svg>
            </span>
            <div>
              <h3>喷淋启停记录</h3>
              <p>最近 {{ sprayRecords.length }} 条设备运行状态记录</p>
            </div>
          </div>
          <span class="soft-pill">自动联动</span>
        </div>
        <div class="spray-list">
          <div v-for="(record, index) in sprayRecords" :key="record.id ?? index" class="spray-item">
            <div class="spray-left">
              <span class="spray-dot" :class="operationDotClass(record.operationType)"></span>
              <div class="spray-info">
                <span class="spray-name">{{ record.assetName }}</span>
                <span class="spray-time">{{ formatSprayTime(record.operationTime) }}</span>
              </div>
            </div>
            <span class="spray-state" :class="operationTagClass(record.operationType)">{{ getOperationText(record.operationType) }}</span>
          </div>
          <div v-if="sprayRecords.length === 0" class="spray-empty">暂无喷淋启停记录</div>
        </div>
        <div class="spray-foot">
          <span><i class="dot green"></i>启动记录 {{ startCount }} 条</span>
          <span><i class="dot red"></i>关闭记录 {{ stopCount }} 条</span>
        </div>
      </section>

      <!-- 7. 近一周温度 -->
      <section class="env-panel panel-temp">
        <div class="panel-head">
          <div class="panel-title-wrap">
            <span class="panel-icon amber">
              <svg viewBox="0 0 24 24" fill="none"><path d="M10 13.2V6a2 2 0 114 0v7.2a4 4 0 11-4 0z" stroke="currentColor" stroke-width="1.7" /><path d="M12 9.5v5.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" /></svg>
            </span>
            <div>
              <h3>近一周温度</h3>
              <p>每日最高气温与最低气温 · °C</p>
            </div>
          </div>
        </div>
        <div ref="temperatureChartEl" class="chart-box" style="height: 180px"></div>
      </section>

      <!-- 8. 近7日空气质量 -->
      <section class="env-panel panel-weekly">
        <div class="panel-head">
          <div class="panel-title-wrap">
            <span class="panel-icon green">
              <svg viewBox="0 0 24 24" fill="none"><path d="M5 19V11M10 19V6M15 19v-9M20 19V8" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /><path d="M3.5 19h17" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            </span>
            <div>
              <h3>近7日空气质量</h3>
              <p>PM2.5 日均值趋势 · AQI</p>
            </div>
          </div>
        </div>
        <div ref="weeklyAirQualityChartEl" class="chart-box" style="height: 192px"></div>
        <div class="aqi-legend">
          <div v-for="item in aqiLegend" :key="item.label" class="aqi-legend-item">
            <span class="aqi-swatch" :style="{ background: item.color }"></span>
            <span>{{ item.label }}</span>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import {
  selectEnvData,
  formatNoiseData,
  formatFixedAirQualityData,
  formatTemperatureData,
  formatWeeklyAirQualityData
} from '@/api/environmentMnt'

// 图表 DOM 引用
const airQualityChartEl = ref(null)
const noiseChartEl = ref(null)
const temperatureChartEl = ref(null)
const historyAirQualityChartEl = ref(null)
const tspChartEl = ref(null)
const pm10ChartEl = ref(null)
const pm25ChartEl = ref(null)
const weeklyAirQualityChartEl = ref(null)

const charts = {}
let refreshTimer = null
let unmounted = false

const loading = ref(false)
const loadedOnce = ref(false)
const updateTime = ref('--:--:--')

const sprayRecords = ref([])
const historyAirQualityData = ref([])
const realTimeData = reactive({
  temp: '',
  humi: '',
  pm25: '',
  pm10: '',
  noise: '',
  airPres: '',
  tsp: '',
  windDir: '',
  windSpeed: ''
})

const airQualityData = ref({ hours: [], pm25: [], pm10: [] })
const noiseData = ref({ hours: [], noise: [] })
const temperatureData = ref({ days: [], maxTemp: [], minTemp: [] })
const weeklyAirQualityData = ref({ days: [], aqi: [] })

const AQI_LEVELS = [
  { max: 50, label: '优', color: '#30BF78' },
  { max: 100, label: '良', color: '#3397FE' },
  { max: 150, label: '轻度污染', color: '#3477FF' },
  { max: 200, label: '中度污染', color: '#FAAD14' },
  { max: 300, label: '重度污染', color: '#F4664A' },
  { max: Infinity, label: '严重污染', color: '#FF5353' }
]
const aqiLegend = AQI_LEVELS.map((item) => ({ label: item.label, color: item.color }))

function aqiLevelOf(value) {
  const num = Number(value) || 0
  return AQI_LEVELS.find((item) => num <= item.max) || AQI_LEVELS[AQI_LEVELS.length - 1]
}

const startCount = computed(() => sprayRecords.value.filter((item) => String(item.operationType) === '0').length)
const stopCount = computed(() => sprayRecords.value.filter((item) => String(item.operationType) === '1').length)

function showValue(value) {
  return value === '' || value === null || value === undefined ? '--' : value
}

function getOperationText(operationType) {
  if (String(operationType) === '1') return '关闭'
  if (String(operationType) === '0') return '开始'
  return '异常'
}
function operationTagClass(operationType) {
  if (String(operationType) === '1') return 'stop'
  if (String(operationType) === '0') return 'start'
  return 'unknown'
}
function operationDotClass(operationType) {
  return operationTagClass(operationType)
}

function formatSprayTime(value) {
  if (!value) return '--'
  return String(value).replace('T', ' ').slice(0, 16)
}

function formatClock(date) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function setRealTimeData(realTimeList) {
  if (!Array.isArray(realTimeList)) return
  Object.keys(realTimeData).forEach((key) => {
    realTimeData[key] = ''
  })
  realTimeList.forEach((item) => {
    const pointCode = item.monitorPointCode
    if (Object.prototype.hasOwnProperty.call(realTimeData, pointCode)) {
      realTimeData[pointCode] = item.value ?? ''
    }
  })
}

async function loadEnvData() {
  loading.value = true
  try {
    const data = await selectEnvData()
    if (unmounted) return
    if (data) {
      airQualityData.value = formatFixedAirQualityData(data.pm25List, data.pm10List)
      noiseData.value = formatNoiseData(data.noiseList)
      temperatureData.value = formatTemperatureData(data.temperatureList)
      setRealTimeData(data.realTimeList)
      weeklyAirQualityData.value = formatWeeklyAirQualityData(data.pm25AvgList)
      sprayRecords.value = Array.isArray(data.spraySystem) ? data.spraySystem : []
      historyAirQualityData.value = Array.isArray(data.airQuality) ? data.airQuality : []
      updateTime.value = formatClock(new Date())
      await nextTick()
      renderAllCharts()
      loadedOnce.value = true
    }
  } catch (error) {
    // 错误提示已由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}

function manualRefresh() {
  loadEnvData()
}

// ---------- ECharts 渲染 ----------
function getChart(key, el) {
  if (!el || !el.isConnected) return null
  if (!charts[key]) charts[key] = echarts.init(el)
  return charts[key]
}

const axisLabelStyle = { fontSize: 10.5, color: '#7a8fa5' }
const splitLineStyle = { lineStyle: { color: '#edf3fa', type: 'dashed' } }
const axisLineStyle = { lineStyle: { color: '#dfe9f3' } }

function renderAirQualityChart() {
  const chart = getChart('air', airQualityChartEl.value)
  if (!chart) return
  chart.setOption({
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 45, 74, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 12 }
    },
    legend: {
      data: ['PM2.5', 'PM10'],
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 16,
      textStyle: { fontSize: 11, color: '#5f7891' },
      bottom: 0,
      left: 'center'
    },
    grid: { left: 4, right: 12, bottom: 34, top: 28, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: airQualityData.value.hours,
      axisLine: axisLineStyle,
      axisTick: { show: false },
      axisLabel: axisLabelStyle
    },
    yAxis: {
      type: 'value',
      name: 'μg/m³',
      nameTextStyle: { fontSize: 10, color: '#8b9eb2', padding: [0, 0, 0, 4] },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: axisLabelStyle,
      splitLine: splitLineStyle
    },
    series: [
      {
        name: 'PM2.5',
        type: 'line',
        data: airQualityData.value.pm25,
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: { color: '#10b981', width: 2.6 },
        itemStyle: { color: '#10b981', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(16, 185, 129, 0.2)' },
            { offset: 1, color: 'rgba(16, 185, 129, 0.01)' }
          ])
        }
      },
      {
        name: 'PM10',
        type: 'line',
        data: airQualityData.value.pm10,
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: { color: '#3b82f6', width: 2.6 },
        itemStyle: { color: '#3b82f6', borderColor: '#fff', borderWidth: 2 }
      }
    ]
  }, true)
}

function renderNoiseChart() {
  const chart = getChart('noise', noiseChartEl.value)
  if (!chart) return
  chart.setOption({
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 45, 74, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 12 },
      valueFormatter: (val) => `${val} dB`
    },
    grid: { left: 4, right: 14, bottom: 4, top: 26, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: noiseData.value.hours,
      axisLine: axisLineStyle,
      axisTick: { show: false },
      axisLabel: axisLabelStyle
    },
    yAxis: {
      type: 'value',
      name: '分贝',
      nameTextStyle: { fontSize: 10, color: '#8b9eb2', padding: [0, 0, 0, 4] },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: axisLabelStyle,
      splitLine: splitLineStyle
    },
    series: [
      {
        name: '噪声',
        type: 'line',
        data: noiseData.value.noise,
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        lineStyle: { color: '#3b82f6', width: 2.6 },
        itemStyle: { color: '#3b82f6', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(59, 130, 246, 0.32)' },
            { offset: 1, color: 'rgba(59, 130, 246, 0.02)' }
          ])
        }
      }
    ]
  }, true)
}

function renderTemperatureChart() {
  const chart = getChart('temp', temperatureChartEl.value)
  if (!chart) return
  chart.setOption({
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 45, 74, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 12 },
      valueFormatter: (val) => `${val} °C`
    },
    legend: {
      data: ['最高气温', '最低气温'],
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 18,
      textStyle: { fontSize: 11, color: '#5f7891' },
      bottom: 0,
      left: 'center'
    },
    grid: { left: 4, right: 22, bottom: 32, top: 20, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: temperatureData.value.days,
      axisLine: axisLineStyle,
      axisTick: { show: false },
      axisLabel: axisLabelStyle
    },
    yAxis: {
      type: 'value',
      name: '°C',
      nameTextStyle: { fontSize: 10, color: '#8b9eb2', padding: [0, 0, 0, 4] },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: axisLabelStyle,
      splitLine: splitLineStyle
    },
    series: [
      {
        name: '最高气温',
        type: 'line',
        data: temperatureData.value.maxTemp,
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        lineStyle: { color: '#f59e0b', width: 2.6 },
        itemStyle: { color: '#f59e0b', borderColor: '#fff', borderWidth: 2 }
      },
      {
        name: '最低气温',
        type: 'line',
        data: temperatureData.value.minTemp,
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        lineStyle: { color: '#3b82f6', width: 2.6 },
        itemStyle: { color: '#3b82f6', borderColor: '#fff', borderWidth: 2 }
      }
    ]
  }, true)
}

function renderHistoryAirQualityChart() {
  const chart = getChart('history', historyAirQualityChartEl.value)
  if (!chart) return
  const seriesData = historyAirQualityData.value.map((item) => ({ name: item.level, value: item.count }))
  chart.setOption({
    color: AQI_LEVELS.map((item) => item.color),
    tooltip: {
      trigger: 'item',
      transitionDuration: 0,
      backgroundColor: 'rgba(15, 45, 74, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 12 },
      formatter: '{a} <br/>{b}: {c} 天 ({d}%)'
    },
    legend: {
      icon: 'circle',
      left: 'center',
      bottom: 0,
      itemWidth: 9,
      itemHeight: 9,
      itemGap: 12,
      textStyle: { color: '#5f7891', fontSize: 11 }
    },
    series: [
      {
        name: '空气质量等级',
        type: 'pie',
        radius: ['44%', '64%'],
        center: ['50%', '43%'],
        avoidLabelOverlap: true,
        itemStyle: { borderWidth: 3, borderColor: '#fff', borderRadius: 6 },
        label: { show: false },
        emphasis: { scaleSize: 5 },
        data: seriesData
      }
    ]
  }, true)
}

function buildGaugeOption(value, name, max) {
  const num = Number(value)
  return {
    series: [
      {
        type: 'gauge',
        radius: '96%',
        center: ['50%', '54%'],
        min: 0,
        max,
        startAngle: 210,
        endAngle: -30,
        progress: { show: false },
        title: {
          show: true,
          color: '#17324f',
          fontSize: 11.5,
          fontWeight: 700,
          offsetCenter: ['0%', '84%']
        },
        axisLine: {
          lineStyle: {
            width: 7,
            color: [
              [0.2, '#30BF78'],
              [0.6, '#FAAD14'],
              [1, '#FF5353']
            ]
          }
        },
        pointer: { width: 3, length: '58%', itemStyle: { color: 'auto' } },
        axisTick: { distance: 0, length: 0, show: false },
        splitLine: { distance: 0, length: 0, show: false },
        axisLabel: { color: '#9aabba', distance: 10, fontSize: 7 },
        detail: {
          valueAnimation: true,
          formatter: (val) => `${Math.round(Number(val) || 0)}`,
          color: 'auto',
          fontSize: 16,
          fontWeight: 800,
          offsetCenter: ['0%', '32%']
        },
        data: [{ value: Number.isNaN(num) ? 0 : num, name }]
      }
    ]
  }
}

function renderGaugeCharts() {
  const configs = [
    ['tsp', tspChartEl.value, realTimeData.tsp, 'TSP', 500],
    ['pm10', pm10ChartEl.value, realTimeData.pm10, 'PM10', 200],
    ['pm25', pm25ChartEl.value, realTimeData.pm25, 'PM2.5', 200]
  ]
  configs.forEach(([key, el, value, name, max]) => {
    const chart = getChart(key, el)
    if (!chart) return
    chart.setOption(buildGaugeOption(value, name, max), true)
  })
}

function renderWeeklyAirQualityChart() {
  const chart = getChart('weekly', weeklyAirQualityChartEl.value)
  if (!chart) return
  const data = weeklyAirQualityData.value.aqi.map((value) => ({
    value,
    itemStyle: { color: aqiLevelOf(value).color }
  }))
  chart.setOption({
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(37, 99, 235, 0.05)' } },
      backgroundColor: 'rgba(15, 45, 74, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 12 },
      formatter: (params) => {
        const p = params[0]
        const level = aqiLevelOf(p.value)
        return `${p.name}<br/>AQI：<b>${p.value}</b><br/>等级：<span style="color:${level.color}">${level.label}</span>`
      }
    },
    grid: { left: 4, right: 10, bottom: 2, top: 26, containLabel: true },
    xAxis: {
      type: 'category',
      data: weeklyAirQualityData.value.days,
      axisLine: axisLineStyle,
      axisTick: { show: false },
      axisLabel: axisLabelStyle
    },
    yAxis: {
      type: 'value',
      name: 'AQI',
      nameTextStyle: { fontSize: 10, color: '#8b9eb2', padding: [0, 0, 0, 4] },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: axisLabelStyle,
      splitLine: splitLineStyle
    },
    series: [
      {
        name: 'AQI',
        type: 'bar',
        data,
        barWidth: '42%',
        itemStyle: { borderRadius: [4, 4, 0, 0] },
        emphasis: { itemStyle: { shadowBlur: 10, shadowColor: 'rgba(15, 45, 74, 0.18)' } }
      }
    ]
  }, true)
}

function renderAllCharts() {
  renderAirQualityChart()
  renderNoiseChart()
  renderTemperatureChart()
  renderHistoryAirQualityChart()
  renderGaugeCharts()
  renderWeeklyAirQualityChart()
}

function handleResize() {
  Object.values(charts).forEach((chart) => {
    if (chart && chart.getDom()?.isConnected) chart.resize()
  })
}

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  await loadEnvData()
  if (unmounted) return
  refreshTimer = window.setInterval(() => {
    loadEnvData()
  }, 10000)
})

onBeforeUnmount(() => {
  unmounted = true
  window.removeEventListener('resize', handleResize)
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
  Object.keys(charts).forEach((key) => {
    charts[key]?.dispose()
    delete charts[key]
  })
})
</script>

<style scoped>
.live-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  padding: 0 12px;
  border-radius: 999px;
  background: #ecfdf5;
  border: 1px solid #c5f0df;
  color: #0f766e;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}
.live-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.18);
  animation: env-blink 1.8s infinite;
}
@keyframes env-blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}
.update-time {
  font-size: 12px;
  color: #8094a9;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.env-board {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  grid-auto-flow: row;
  gap: 14px;
  align-items: stretch;
  min-height: 300px;
}
.env-panel {
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 15px 16px 14px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid #e4edf7;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
}
.panel-spray {
  grid-column: 3;
  grid-row: 2 / span 2;
}
.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}
.panel-title-wrap {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}
.panel-icon {
  flex: none;
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: #eaf3ff;
  color: #2563eb;
}
.panel-icon svg {
  width: 18px;
  height: 18px;
}
.panel-icon.green { background: #e5f8f1; color: #0d9488; }
.panel-icon.teal { background: #e4f7f8; color: #0e7490; }
.panel-icon.cyan { background: #e6f6fd; color: #0284c7; }
.panel-icon.purple { background: #f1ebff; color: #7c3aed; }
.panel-icon.orange { background: #fff2e0; color: #d97706; }
.panel-icon.amber { background: #fff5db; color: #b45309; }
.panel-title-wrap h3 {
  margin: 0;
  font-size: 14px;
  font-weight: 800;
  color: #14314f;
  letter-spacing: 0.3px;
  line-height: 1.4;
  white-space: nowrap;
}
.panel-title-wrap p {
  margin: 3px 0 0;
  font-size: 11.5px;
  color: #8ea2b7;
  line-height: 1.4;
}
.mini-unit {
  flex: none;
  padding: 2px 8px;
  border-radius: 6px;
  background: #f2f7fc;
  border: 1px solid #e2ecf7;
  font-size: 10.5px;
  color: #647c94;
  white-space: nowrap;
}
.live-mini {
  flex: none;
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 1px;
  color: #0f766e;
  background: #dff8f0;
  border: 1px solid #b6ebdb;
}
.soft-pill {
  flex: none;
  padding: 2px 9px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 600;
  color: #0f766e;
  background: #e8faf5;
  white-space: nowrap;
}
.chart-box {
  width: 100%;
  min-width: 0;
}

/* 实时数据卡片 */
.rt-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  align-content: start;
  flex: 1;
}
.rt-card {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  padding: 11px 10px;
  border-radius: 11px;
  background: #fbfdff;
  border: 1px solid #edf3fb;
  box-shadow: 0 4px 12px -6px rgba(145, 180, 241, 0.35);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}
.rt-card:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 18px -12px rgba(91, 134, 200, 0.55);
}
.rt-icon {
  flex: none;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: #eaf3ff;
  color: #2563eb;
}
.rt-icon svg {
  width: 21px;
  height: 21px;
}
.rt-icon.cyan { background: #e6f6fd; color: #0284c7; }
.rt-icon.teal { background: #e5f8f1; color: #0d9488; }
.rt-icon.purple { background: #f1ebff; color: #7c3aed; }
.rt-icon.orange { background: #fff2e0; color: #d97706; }
.rt-icon.slate { background: #eef3f8; color: #47617d; }
.rt-text {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.rt-label {
  font-size: 11.5px;
  color: #7f94a9;
}
.rt-value {
  font-size: 21px;
  font-weight: 800;
  color: #12304e;
  line-height: 1.15;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.rt-value-text {
  font-size: 17px;
  letter-spacing: 0.5px;
}
.rt-value small {
  margin-left: 3px;
  font-size: 11px;
  font-weight: 500;
  color: #8da2b8;
}

/* 仪表盘 */
.gauge-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
  flex: 1;
  align-items: center;
}
.gauge-cell {
  min-width: 0;
}
.gauge-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  padding-top: 8px;
  border-top: 1px dashed #e8eff7;
  font-size: 11px;
  color: #7f94a9;
}
.dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  margin-right: 5px;
  vertical-align: middle;
}
.dot.green { background: #30BF78; }
.dot.orange { background: #FAAD14; }
.dot.red { background: #FF5353; }
.dot.gray { background: #94a3b8; }

/* 喷淋记录 */
.panel-spray {
  min-height: 0;
}
.spray-list {
  flex: 1;
  min-height: 260px;
  max-height: 440px;
  overflow-y: auto;
  padding-right: 4px;
}
.spray-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid #f0f5fa;
}
.spray-item:last-child {
  border-bottom: none;
}
.spray-left {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}
.spray-dot {
  flex: none;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #94a3b8;
}
.spray-dot.start { background: #10b981; box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.14); }
.spray-dot.stop { background: #ef4444; box-shadow: 0 0 0 3px rgba(239, 68, 68, 0.12); }
.spray-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.spray-name {
  font-size: 12.5px;
  font-weight: 600;
  color: #29445f;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.spray-time {
  font-size: 11px;
  color: #93a5b9;
  font-variant-numeric: tabular-nums;
}
.spray-state {
  flex: none;
  padding: 2px 9px;
  border-radius: 6px;
  font-size: 11.5px;
  font-weight: 600;
  white-space: nowrap;
}
.spray-state.start { color: #0f8a5f; background: #e4f9f0; }
.spray-state.stop { color: #c81e1e; background: #feecec; }
.spray-state.unknown { color: #64748b; background: #eef2f6; }
.spray-empty {
  padding: 40px 0;
  text-align: center;
  font-size: 12.5px;
  color: #93a5b9;
}
.spray-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 8px;
  padding-top: 10px;
  border-top: 1px dashed #e8eff7;
  font-size: 11.5px;
  color: #7f94a9;
}

/* AQI 图例 */
.aqi-legend {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px 11px;
  flex-wrap: wrap;
  margin-top: 8px;
  padding-top: 10px;
  border-top: 1px dashed #e8eff7;
}
.aqi-legend-item {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: #647c95;
  white-space: nowrap;
  line-height: 1.4;
}
.aqi-swatch {
  flex: none;
  width: 8px;
  height: 8px;
  border-radius: 2px;
}

@media (max-width: 1180px) {
  .env-board {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .panel-spray {
    grid-column: auto;
    grid-row: auto;
  }
  .spray-list {
    max-height: 300px;
    min-height: 0;
  }
}
@media (max-width: 760px) {
  .env-board {
    grid-template-columns: minmax(0, 1fr);
  }
  .rt-value {
    font-size: 19px;
  }
}
</style>