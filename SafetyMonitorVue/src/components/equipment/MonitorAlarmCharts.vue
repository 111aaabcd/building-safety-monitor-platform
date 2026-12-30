<template>
  <div ref="rootEl" class="alarm-charts">
    <!-- 一周预警报警数据 -->
    <section class="panel-card trend-card">
      <div class="panel-head">
        <span class="bar"></span>
        <h3>一周预警报警数据</h3>
        <span class="panel-sub">近 7 天 · {{ assetName || '当前设备' }}</span>
      </div>
      <div class="chart-box">
        <div ref="trendEl" class="chart-canvas" data-testid="alarm-trend-chart"></div>
        <div v-if="!hasTrendData" class="chart-empty">暂无预警报警趋势数据</div>
      </div>
    </section>

    <!-- 累计报警类型占比 -->
    <section class="panel-card type-card">
      <div class="panel-head">
        <span class="bar"></span>
        <h3>累计报警类型占比</h3>
        <span class="panel-sub">共 {{ typeTotal }} 次</span>
      </div>
      <div class="chart-box">
        <div ref="pieEl" class="chart-canvas" data-testid="alarm-type-chart"></div>
        <div v-if="!hasTypeData" class="chart-empty">暂无累计报警类型数据</div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  alarmData: { type: Object, default: null },
  assetName: { type: String, default: '' }
})

const rootEl = ref(null)
const trendEl = ref(null)
const pieEl = ref(null)

let trendChart = null
let pieChart = null
let resizeObserver = null
let resizeHandler = null

const hasTrendData = computed(() => {
  const data = props.alarmData
  return Boolean(data && ((data.alarmCountList?.length || 0) > 0 || (data.warnCountList?.length || 0) > 0))
})

const typeData = computed(() => {
  const list = props.alarmData?.alarmTypeList
  if (!Array.isArray(list)) return []
  return list
    .map((item) => ({
      name: item.alarmType || '未知类型',
      value: Number(item.count) || 0
    }))
    .filter((item) => item.value > 0)
})

const hasTypeData = computed(() => typeData.value.length > 0)
const typeTotal = computed(() => typeData.value.reduce((sum, item) => sum + item.value, 0))

function pad(n) {
  return String(n).padStart(2, '0')
}

function formatDateKey(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function getLast7Days() {
  const today = new Date()
  const dates = []
  const labels = []
  for (let i = 6; i >= 0; i--) {
    const d = new Date(today)
    d.setDate(today.getDate() - i)
    dates.push(formatDateKey(d))
    labels.push(`${pad(d.getMonth() + 1)}-${pad(d.getDate())}`)
  }
  return { dates, labels }
}

function buildTrendOption() {
  const { dates, labels } = getLast7Days()
  const alarmList = props.alarmData?.alarmCountList || []
  const warnList = props.alarmData?.warnCountList || []
  const alarmMap = new Map(alarmList.map((item) => [item.alarmDate, Number(item.alarmCount) || 0]))
  const warnMap = new Map(warnList.map((item) => [item.alarmDate, Number(item.alarmCount) || 0]))
  const alarmValues = dates.map((key) => alarmMap.get(key) || 0)
  const warnValues = dates.map((key) => warnMap.get(key) || 0)

  return {
    animationDuration: 500,
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: labels,
      axisLine: { lineStyle: { color: '#E4E7ED' } },
      axisTick: { show: false },
      axisLabel: { color: '#606266', fontSize: 11, margin: 10 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      max: (value) => Math.max(4, Math.ceil(value.max || 0) + 1),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#606266', fontSize: 11 },
      splitLine: { lineStyle: { color: '#EEF3FA', type: 'dashed' } }
    },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 38, 64, 0.92)',
      borderWidth: 0,
      padding: [8, 12],
      textStyle: { color: '#eaf4ff', fontSize: 12 },
      axisPointer: { type: 'line', lineStyle: { color: '#b9d4f2', type: 'dashed' } },
      formatter(params) {
        if (!Array.isArray(params) || !params.length) return ''
        let html = `${params[0].axisValue}<br/>`
        params.forEach((item) => {
          html += `<span style="display:inline-block;margin-right:6px;border-radius:50%;width:8px;height:8px;background-color:${item.color};"></span>${item.seriesName}：<b>${item.value}</b> 次<br/>`
        })
        return html
      }
    },
    legend: {
      data: ['报警数量', '预警数量'],
      bottom: 2,
      itemWidth: 10,
      itemHeight: 8,
      itemGap: 18,
      icon: 'roundRect',
      textStyle: { color: '#5a7189', fontSize: 11 }
    },
    grid: { top: 22, right: 16, bottom: 42, left: 10, containLabel: true },
    series: [
      {
        name: '报警数量',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: alarmValues,
        lineStyle: { color: '#e74c3c', width: 3 },
        itemStyle: { color: '#e74c3c', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(231, 76, 60, 0.30)' },
            { offset: 1, color: 'rgba(231, 76, 60, 0.04)' }
          ])
        }
      },
      {
        name: '预警数量',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: warnValues,
        lineStyle: { color: '#f39c12', width: 3 },
        itemStyle: { color: '#f39c12', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(243, 156, 18, 0.28)' },
            { offset: 1, color: 'rgba(243, 156, 18, 0.04)' }
          ])
        }
      }
    ]
  }
}

function buildPieOption() {
  const data = typeData.value
  return {
    animationDuration: 500,
    color: ['#2563eb', '#f59e0b', '#ef4444', '#10b981', '#8b5cf6', '#0ea5e9', '#f97316', '#14b8a6'],
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(15, 38, 64, 0.92)',
      borderWidth: 0,
      padding: [8, 12],
      textStyle: { color: '#eaf4ff', fontSize: 12 },
      formatter: '{a}<br/>{b}：{c} 次（{d}%）'
    },
    legend: {
      type: 'scroll',
      orient: 'vertical',
      right: 6,
      top: 'middle',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 12,
      textStyle: { color: '#5a7189', fontSize: 11 },
      pageTextStyle: { color: '#8b9eb2' },
      pageIconColor: '#3b82f6',
      pageIconInactiveColor: '#cbd5e1',
      formatter(name) {
        const target = data.find((item) => item.name === name)
        return target ? `${name}  ${target.value}` : name
      }
    },
    series: [
      {
        name: '报警类型',
        type: 'pie',
        radius: '62%',
        center: ['35%', '50%'],
        avoidLabelOverlap: true,
        minAngle: 4,
        data,
        itemStyle: {
          borderRadius: 5,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: { show: false },
        labelLine: { show: false },
        emphasis: {
          scaleSize: 4,
          label: { show: false }
        }
      }
    ]
  }
}

function renderCharts() {
  if (!trendChart) {
    if (trendEl.value) trendChart = echarts.init(trendEl.value)
  }
  if (!pieChart) {
    if (pieEl.value) pieChart = echarts.init(pieEl.value)
  }
  if (trendChart) trendChart.setOption(buildTrendOption(), true)
  if (pieChart) pieChart.setOption(buildPieOption(), true)
}

function handleResize() {
  if (trendChart) trendChart.resize()
  if (pieChart) pieChart.resize()
}

watch(
  () => props.alarmData,
  async () => {
    await nextTick()
    renderCharts()
  },
  { deep: true }
)

onMounted(async () => {
  await nextTick()
  renderCharts()
  resizeHandler = handleResize
  window.addEventListener('resize', resizeHandler)
  if (typeof ResizeObserver !== 'undefined' && rootEl.value) {
    resizeObserver = new ResizeObserver(() => handleResize())
    resizeObserver.observe(rootEl.value)
  }
})

onBeforeUnmount(() => {
  if (resizeHandler) {
    window.removeEventListener('resize', resizeHandler)
    resizeHandler = null
  }
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (trendChart) {
    trendChart.dispose()
    trendChart = null
  }
  if (pieChart) {
    pieChart.dispose()
    pieChart = null
  }
})
</script>

<style scoped>
.alarm-charts {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
  height: 100%;
}
.panel-card {
  background: #fff;
  border: 1px solid #e4edf7;
  border-radius: 14px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  overflow: hidden;
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.panel-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 14px 10px;
  border-bottom: 1px solid #eef4fa;
  flex: none;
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
.chart-box {
  position: relative;
  flex: 1;
  min-height: 236px;
  padding: 6px 8px 8px;
}
.chart-canvas {
  position: absolute;
  inset: 6px 8px 8px;
  min-height: 220px;
}
.chart-empty {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #95a7b9;
  font-size: 12px;
  background: rgba(255, 255, 255, 0.72);
  pointer-events: none;
}
</style>