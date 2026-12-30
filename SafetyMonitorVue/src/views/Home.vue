<template>
  <div class="home-page">
    <!-- 顶部导航 -->
    <header class="topbar">
      <div class="topbar-brand" @click="router.push('/home')">
        <img :src="logo" alt="平台 Logo" />
        <div class="brand-words">
          <div class="brand-cn">建筑安全智能监控平台</div>
          <div class="brand-en">SMART CONSTRUCTION SAFETY PLATFORM</div>
        </div>
      </div>

      <nav ref="topNav" class="top-nav" aria-label="主导航">
        <button
          type="button"
          class="nav-home"
          :class="{ active: $route.path === '/home' }"
          @click="goHome"
        >
          首页
        </button>
        <div v-for="(menu, index) in menus" :key="menu.label" class="nav-entry">
          <button
            type="button"
            class="nav-trigger"
            :class="{ open: openMenu === index }"
            @click.stop="toggleMenu(index)"
          >
            {{ menu.label }}
            <svg viewBox="0 0 16 16" fill="none"><path d="M4 6l4 4 4-4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>
          </button>

          <transition name="drop">
            <div v-if="openMenu === index" class="nav-dropdown" @click.stop>
              <div class="dropdown-head">
                <span class="dropdown-title">{{ menu.label }}</span>
                <span class="dropdown-desc">{{ menu.desc }}</span>
              </div>
              <button
                v-for="child in menu.children"
                :key="child.name"
                type="button"
                class="dropdown-item"
                :class="{ highlight: child.path }"
                @click="handleMenuClick(child)"
              >
                <span class="item-bullet"></span>
                <span class="item-name">{{ child.name }}</span>
                <span v-if="child.path" class="item-link">进入 ›</span>
              </button>
            </div>
          </transition>
        </div>
      </nav>

      <div class="topbar-right">
        <div class="live-chip"><span class="dot"></span>数据实时更新</div>
        <el-dropdown trigger="click" @command="handleUserCommand">
          <div class="user-trigger">
            <img :src="avatar" alt="用户头像" />
            <div class="user-text">
              <span class="user-name">{{ username }}</span>
              <span class="user-role">项目管理员</span>
            </div>
            <svg class="caret" viewBox="0 0 16 16" fill="none"><path d="M4 6l4 4 4-4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="home">首页看板</el-dropdown-item>
              <el-dropdown-item command="devices">设备参数管理</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <!-- 主内容 -->
    <main v-loading="loading" class="dashboard" element-loading-text="正在加载看板数据...">
      <!-- 欢迎栏 -->
      <section class="welcome-strip">
        <div class="welcome-left">
          <div class="welcome-tag"><span class="pulse-dot"></span>滨江智慧工地 · 实时监控中</div>
          <h1>安全运行看板</h1>
          <p>{{ todayText }}，当前工地整体运行平稳。请重点关注 <strong>{{ unhandledCount }}</strong> 条待处理报警。</p>
        </div>
        <div class="welcome-right">
          <div class="quick-stat">
            <span class="quick-label">设备在线率</span>
            <span class="quick-value">{{ onlineRate }}<small>%</small></span>
          </div>
          <div class="divider"></div>
          <div class="quick-stat">
            <span class="quick-label">今日累计报警</span>
            <span class="quick-value">{{ totalAlerts }}<small>条</small></span>
          </div>
          <div class="divider"></div>
          <div class="quick-stat">
            <span class="quick-label">报警处理率</span>
            <span class="quick-value">{{ handleRate }}<small>%</small></span>
          </div>
        </div>
      </section>

      <!-- 第一行：地图 + 环境 -->
      <section class="grid-row row-main">
        <div class="panel map-panel">
          <div class="panel-head">
            <div>
              <h2>现场总览</h2>
              <p>滨江智慧工地 · 施工平面布置</p>
            </div>
            <div class="map-legend">
              <span><i class="lg green"></i>在线监测点</span>
              <span><i class="lg blue"></i>环境监测点</span>
              <span><i class="lg orange"></i>塔吊作业区</span>
            </div>
          </div>
          <div class="map-wrap">
            <img :src="shouyeImg" alt="滨江智慧工地现场总览" />
            <div class="map-caption">
              <div class="caption-item"><span>监测设备</span><strong>{{ totalEquip }} 台</strong></div>
              <div class="caption-item"><span>在线设备</span><strong>{{ onlineEquip }} 台</strong></div>
              <div class="caption-item"><span>待处理报警</span><strong class="warn">{{ unhandledCount }} 条</strong></div>
            </div>
          </div>
        </div>

        <div class="panel env-panel">
          <div class="panel-head">
            <div>
              <h2>环境实时数据</h2>
              <p>扬尘噪声监测点 · 更新于 {{ updateTime }}</p>
            </div>
            <span class="live-tag">LIVE</span>
          </div>
          <div class="env-grid">
            <div v-for="item in realTimeList" :key="item.monitorPointCode" class="env-card" :class="'env-' + item.monitorPointCode">
              <div class="env-top">
                <span class="env-icon">
                  <svg v-if="item.monitorPointCode === 'temp'" viewBox="0 0 24 24" fill="none"><path d="M10 13.5V6a2 2 0 114 0v7.5a4 4 0 11-4 0z" stroke="currentColor" stroke-width="1.7"/><path d="M12 10v5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>
                  <svg v-else-if="item.monitorPointCode === 'humi'" viewBox="0 0 24 24" fill="none"><path d="M12 3.5s6 6.4 6 10.4a6 6 0 11-12 0c0-4 6-10.4 6-10.4z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M9.5 14.5a2.8 2.8 0 002.5 2.3" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>
                  <svg v-else-if="item.monitorPointCode === 'windSpeed'" viewBox="0 0 24 24" fill="none"><path d="M3 8h10a3 3 0 10-3-3M3 12h15a3 3 0 11-3 3M3 16h7a2.5 2.5 0 11-2.5 2.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>
                  <svg v-else-if="item.monitorPointCode === 'noise'" viewBox="0 0 24 24" fill="none"><path d="M5 10v4h3l4 3.5v-11L8 10H5z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M15.5 9a4 4 0 010 6M18 6.5a7.5 7.5 0 010 11" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>
                  <svg v-else-if="item.monitorPointCode === 'pm25'" viewBox="0 0 24 24" fill="none"><circle cx="7" cy="8" r="1.5" fill="currentColor"/><circle cx="15" cy="7" r="1" fill="currentColor"/><circle cx="11" cy="12" r="1.8" fill="currentColor"/><circle cx="17.5" cy="13" r="1.4" fill="currentColor"/><circle cx="7" cy="16.5" r="1.2" fill="currentColor"/><path d="M14 18.5h5M3.5 11.5h3" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>
                  <svg v-else viewBox="0 0 24 24" fill="none"><circle cx="6.5" cy="8" r="1.4" fill="currentColor"/><circle cx="12" cy="6.5" r="1" fill="currentColor"/><circle cx="17" cy="9" r="1.6" fill="currentColor"/><circle cx="9" cy="14" r="1.6" fill="currentColor"/><circle cx="15" cy="15" r="1.2" fill="currentColor"/><circle cx="6" cy="18.5" r="1" fill="currentColor"/><circle cx="18.5" cy="18" r="1.4" fill="currentColor"/></svg>
                </span>
                <span class="env-name">{{ item.name }}</span>
              </div>
              <div class="env-value">{{ item.value }}<small>{{ item.unit }}</small></div>
              <div class="env-bar"><span :style="{ width: envPercent(item) + '%' }"></span></div>
              <div class="env-status">{{ envStatusText(item) }}</div>
            </div>
          </div>
        </div>
      </section>

      <!-- 第二行：隐患图表 + 设备统计 -->
      <section class="grid-row row-second">
        <div class="panel chart-panel">
          <div class="panel-head">
            <div>
              <h2>安全隐患类型统计</h2>
              <p>本周累计识别隐患 <strong class="head-strong">{{ totalAlerts }}</strong> 项，未戴安全帽占比最高</p>
            </div>
            <div class="chart-chip">单位：条</div>
          </div>
          <div ref="alertChart" class="chart-box"></div>
        </div>

        <div class="panel device-panel">
          <div class="panel-head">
            <div>
              <h2>设备在线统计</h2>
              <p>各类型设备运行与告警情况</p>
            </div>
            <span class="summary-pill">在线 {{ onlineEquip }} / {{ totalEquip }}</span>
          </div>
          <div class="device-list">
            <div v-for="(item, idx) in buildAssetCount" :key="item.type_name" class="device-card">
              <div class="device-icon" :class="'tone-' + (idx % 4)">
                <img :src="deviceIcon(item.type_name)" alt="" />
              </div>
              <div class="device-info">
                <div class="device-title-row">
                  <span class="device-name">{{ item.type_name }}</span>
                  <span v-if="item.alert_count > 0" class="alert-badge">{{ item.alert_count }} 条告警</span>
                  <span v-else class="ok-badge">运行正常</span>
                </div>
                <div class="device-progress">
                  <div class="progress-track">
                    <span class="progress-fill" :style="{ width: onlinePercent(item) + '%' }"></span>
                  </div>
                  <span class="progress-text">{{ item.online_equipment }} / {{ item.total_equipment }} 在线</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 第三行：喷淋记录 + 报警列表 -->
      <section class="grid-row row-third">
        <div class="panel spray-panel">
          <div class="panel-head">
            <div>
              <h2>喷淋系统运行记录</h2>
              <p>最近 {{ spraySystemList.length }} 条喷淋 / 雾炮运行记录</p>
            </div>
            <span class="soft-tag">自动联动</span>
          </div>
          <div class="spray-table">
            <div class="spray-row spray-head-row">
              <span>设备名称</span>
              <span>点位</span>
              <span>所在位置</span>
              <span>运行时间</span>
              <span>状态</span>
            </div>
            <div v-for="(item, index) in spraySystemList" :key="index" class="spray-row">
              <span class="spray-device">{{ item.assetName }}</span>
              <span>{{ item.pointName }}</span>
              <span class="ellipsis" :title="item.assetLocation">{{ item.assetLocation }}</span>
              <span class="mono">{{ formatSprayTime(item.operationTime) }}</span>
              <span>
                <span class="spray-status" :class="item.operationType === '1' ? 'auto' : 'fog'">
                  {{ item.operationType === '1' ? '自动喷淋' : '雾炮作业' }}
                </span>
              </span>
            </div>
          </div>
        </div>

        <div class="panel alert-panel">
          <div class="panel-head">
            <div>
              <h2>实时报警列表</h2>
              <p>待处理 <strong class="head-warn">{{ unhandledCount }}</strong> 条 / 共 {{ alertList.length }} 条</p>
            </div>
            <span class="soft-tag danger">实时推送</span>
          </div>
          <div class="alert-list">
            <div v-for="(item, index) in alertList" :key="index" class="alert-item" :class="{ done: item.handleState === '1' }">
              <div class="alert-rail">
                <span class="alert-dot"></span>
                <span v-if="index !== alertList.length - 1" class="alert-line"></span>
              </div>
              <div class="alert-body">
                <div class="alert-top">
                  <span class="alert-type" :class="item.alertType === '1' ? 'type-device' : 'type-site'">
                    {{ item.alertType === '1' ? '设备告警' : '现场隐患' }}
                  </span>
                  <span class="alert-state" :class="item.handleState === '1' ? 'handled' : 'pending'">
                    {{ item.handleState === '1' ? '已处理' : '待处理' }}
                  </span>
                </div>
                <div class="alert-content">{{ item.content }}</div>
                <div class="alert-meta">
                  <span>{{ item.locationName }}</span>
                  <span class="meta-dot">·</span>
                  <span>{{ item.createTime }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import logo from '@/assets/img/logo.svg'
import avatar from '@/assets/img/avatar.svg'
import shouyeImg from '@/assets/img/shouye2.svg'
import tajiImg from '@/assets/img/taji.svg'
import shengjiangjiImg from '@/assets/img/shengjiangji.svg'
import gaozhimoImg from '@/assets/img/gaozhimo.svg'
import shenjikengImg from '@/assets/img/shenjikeng.svg'
import { selectDashboardData } from '@/api/dashboard'
import { logout } from '@/api/login'

export default {
  name: 'HomePage',
  data() {
    return {
      logo,
      avatar,
      shouyeImg,
      loading: false,
      openMenu: null,
      chart: null,
      resizeObserver: null,
      updateTime: '',
      menus: [
        {
          label: '施工场地',
          desc: '现场监控与风险识别',
          children: [
            { name: '现场监控', path: '/videoSurveillance' },
            { name: '风险识别设置', path: '/videoManagement' },
            { name: 'AI风险识别与处理', path: '/videoAIHazardIdentification' }
          ]
        },
        {
          label: '施工设备',
          desc: '设备运行监测与分析',
          children: [
            { name: '机械设备总览', path: '/equipmentOverview' },
            { name: '塔机监测分析', path: '/equipmentTowerCraneMnt' },
            { name: '升降机监测分析', path: '/equipmentLiftMnt' },
            { name: '高支模监测分析', path: '/equipmentHighFormworkMnt' },
            { name: '深基坑监测分析', path: '/equipmentDeepExcavationMnt' },
            { name: '监测报警记录', path: '/equipmentAlarmRecord' },
            { name: '设备上下线记录', path: '/equipmentOnOfflineRecord' }
          ]
        },
        {
          label: '施工环境',
          desc: '环境监测与喷淋联动',
          children: [
            { name: '环境实时监测', path: '/environmentalMonitoring' },
            { name: '环境监测历史数据', path: '/environmentalHistoryData' },
            { name: '喷淋任务', path: '/environmentalSprayingTask' },
            { name: '自动喷淋记录', path: '/environmentalSprayingRecord' },
            { name: '环境监测报警记录', path: '/environmentalAlarmRecord' }
          ]
        },
        {
          label: '设备管理',
          desc: '设备基础信息维护',
          children: [
            { name: '设备类型管理', path: '/equipmentType' },
            { name: '设备位置管理', path: '/equipmentLocation' },
            { name: '设备管理', path: '/equipmentAssets' }
          ]
        },
        {
          label: '监测配置',
          desc: '监测点与监测项配置',
          children: [
            { name: '设备监测点管理', path: '/deviceMonitoringPoint' },
            { name: '环境监测管理', path: '/environmentMonitoring' }
          ]
        }
      ],
      dashboard: {
        realTimeList: [],
        buildAssetCount: [],
        alertTypeAndCount: [],
        spraySystemList: [],
        alertList: []
      }
    }
  },
  computed: {
    router() {
      return this.$router
    },
    realTimeList() {
      return this.dashboard.realTimeList || []
    },
    buildAssetCount() {
      return this.dashboard.buildAssetCount || []
    },
    alertTypeAndCount() {
      return this.dashboard.alertTypeAndCount || []
    },
    spraySystemList() {
      return this.dashboard.spraySystemList || []
    },
    alertList() {
      return this.dashboard.alertList || []
    },
    totalEquip() {
      return this.buildAssetCount.reduce((sum, item) => sum + Number(item.total_equipment || 0), 0)
    },
    onlineEquip() {
      return this.buildAssetCount.reduce((sum, item) => sum + Number(item.online_equipment || 0), 0)
    },
    onlineRate() {
      if (!this.totalEquip) return 0
      return Math.round((this.onlineEquip / this.totalEquip) * 100)
    },
    totalAlerts() {
      return this.alertTypeAndCount.reduce((sum, item) => sum + Number(item.numb || 0), 0)
    },
    unhandledCount() {
      return this.alertList.filter((item) => item.handleState === '0').length
    },
    handleRate() {
      if (!this.alertList.length) return 0
      const handled = this.alertList.filter((item) => item.handleState === '1').length
      return Math.round((handled / this.alertList.length) * 100)
    },
    todayText() {
      const now = new Date()
      const week = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][now.getDay()]
      return `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${week}`
    },
    username() {
      return this.$store.state.user?.realName || this.$store.state.user?.username || 'admin'
    }
  },
  watch: {
    alertTypeAndCount: {
      deep: true,
      handler() {
        this.$nextTick(() => this.renderChart())
      }
    }
  },
  async mounted() {
    document.addEventListener('click', this.handleDocumentClick)
    document.addEventListener('keydown', this.handleKeydown)
    window.addEventListener('resize', this.handleResize)
    this.updateTime = this.formatClock(new Date())
    await this.loadDashboard()
  },
  beforeUnmount() {
    document.removeEventListener('click', this.handleDocumentClick)
    document.removeEventListener('keydown', this.handleKeydown)
    window.removeEventListener('resize', this.handleResize)
    if (this.resizeObserver) this.resizeObserver.disconnect()
    if (this.chart) {
      this.chart.dispose()
      this.chart = null
    }
  },
  methods: {
    async loadDashboard() {
      this.loading = true
      try {
        const response = await selectDashboardData()
        if (response && response.code === 0 && response.data) {
          this.dashboard = { ...this.dashboard, ...response.data }
          this.updateTime = this.formatClock(new Date())
        } else {
          this.$message.error(response?.msg || '获取看板数据失败')
        }
      } catch (error) {
        console.error('获取看板数据失败:', error)
      } finally {
        this.loading = false
      }
    },
    goHome() {
      this.openMenu = null
      this.$router.push('/home')
    },
    toggleMenu(index) {
      this.openMenu = this.openMenu === index ? null : index
    },
    handleDocumentClick() {
      this.openMenu = null
    },
    handleKeydown(event) {
      if (event.key === 'Escape') this.openMenu = null
    },
    handleMenuClick(child) {
      this.openMenu = null
      if (child.path) {
        this.$router.push(child.path)
      } else {
        this.$message.info(`演示环境：${child.name} 模块暂未开放`)
      }
    },
    async handleUserCommand(command) {
      if (command === 'home') {
        this.$router.push('/home')
        return
      }
      if (command === 'devices') {
        this.$router.push('/equipmentAssets')
        return
      }
      if (command === 'logout') {
        try {
          await this.$confirm('确定要退出当前账号吗？', '退出登录', {
            confirmButtonText: '退出',
            cancelButtonText: '取消',
            type: 'warning'
          })
        } catch (e) {
          return
        }
        await logout()
        this.$store.commit('clearToken')
        this.$message.success('已安全退出')
        this.$router.replace('/login')
      }
    },
    deviceIcon(name) {
      if (name.includes('塔吊')) return tajiImg
      if (name.includes('升降机')) return shengjiangjiImg
      if (name.includes('高支模')) return gaozhimoImg
      if (name.includes('基坑')) return shenjikengImg
      return logo
    },
    onlinePercent(item) {
      const total = Number(item.total_equipment || 0)
      if (!total) return 0
      return Math.round((Number(item.online_equipment || 0) / total) * 100)
    },
    envPercent(item) {
      const value = parseFloat(item.value)
      if (Number.isNaN(value)) return 40
      const ranges = {
        temp: [0, 45],
        humi: [0, 100],
        windSpeed: [0, 12],
        noise: [0, 120],
        pm25: [0, 150],
        pm10: [0, 200]
      }
      const [min, max] = ranges[item.monitorPointCode] || [0, 100]
      return Math.max(6, Math.min(100, ((value - min) / (max - min)) * 100))
    },
    envStatusText(item) {
      if (item.monitorPointCode === 'pm25' && parseFloat(item.value) > 75) return '轻度偏高'
      if (item.monitorPointCode === 'pm10' && parseFloat(item.value) > 150) return '接近限值'
      if (item.monitorPointCode === 'noise' && parseFloat(item.value) > 70) return '噪声偏高'
      return '指标正常'
    },
    formatClock(date) {
      const pad = (n) => String(n).padStart(2, '0')
      return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
    },
    formatSprayTime(value) {
      if (!value) return '--'
      const date = new Date(value)
      if (Number.isNaN(date.getTime())) return String(value)
      const pad = (n) => String(n).padStart(2, '0')
      return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
    },
    handleResize() {
      if (this.chart && this.chart.getDom()?.isConnected) this.chart.resize()
    },
    renderChart() {
      const el = this.$refs.alertChart
      if (!el || !this.alertTypeAndCount.length) return
      if (!this.chart) {
        this.chart = echarts.init(el)
      }
      const sorted = [...this.alertTypeAndCount].sort((a, b) => Number(a.numb) - Number(b.numb))
      const names = sorted.map((item) => item.content)
      const values = sorted.map((item) => Number(item.numb))
      const maxValue = Math.max(...values, 1)
      this.chart.setOption({
        animationDuration: 700,
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(37, 99, 235, 0.05)' } },
          backgroundColor: 'rgba(15, 45, 74, 0.92)',
          borderWidth: 0,
          textStyle: { color: '#fff', fontSize: 12 },
          formatter: (params) => {
            const p = params[0]
            const total = values.reduce((s, v) => s + v, 0) || 1
            return `${p.name}<br/><b>${p.value}</b> 条 · 占比 ${((p.value / total) * 100).toFixed(1)}%`
          }
        },
        grid: { left: 12, right: 36, top: 10, bottom: 8, containLabel: true },
        xAxis: {
          type: 'value',
          minInterval: 1,
          splitLine: { lineStyle: { color: '#edf2f8', type: 'dashed' } },
          axisLabel: { color: '#93a4b8', fontSize: 11 },
          axisLine: { show: false },
          axisTick: { show: false }
        },
        yAxis: {
          type: 'category',
          data: names,
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#3c536d', fontSize: 12.5, fontWeight: 500, margin: 12 }
        },
        series: [
          {
            type: 'bar',
            data: values.map((v) => ({
              value: v,
              itemStyle: {
                color: v === maxValue
                  ? new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                      { offset: 0, color: '#f59e0b' },
                      { offset: 1, color: '#fb923c' }
                    ])
                  : new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                      { offset: 0, color: '#60a5fa' },
                      { offset: 1, color: '#2563eb' }
                    ])
              }
            })),
            barWidth: 15,
            showBackground: true,
            backgroundStyle: { color: '#f2f6fb', borderRadius: 8 },
            itemStyle: { borderRadius: [0, 8, 8, 0] },
            label: {
              show: true,
              position: 'right',
              color: '#24425f',
              fontWeight: 700,
              fontSize: 12,
              formatter: '{c} 条'
            }
          }
        ]
      }, true)
    }
  }
}
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  background:
    radial-gradient(circle at 92% 4%, rgba(56, 189, 248, 0.12), transparent 32%),
    #f1f5fa;
  color: #17324f;
}

/* ---------- 顶栏 ---------- */
.topbar {
  position: sticky;
  top: 0;
  z-index: 50;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 26px;
  padding: 0 26px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid #e1eaf4;
  box-shadow: 0 6px 20px -16px rgba(15, 45, 74, 0.35);
}
.topbar-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  cursor: pointer;
  flex: none;
}
.topbar-brand img {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  box-shadow: 0 6px 14px -5px rgba(29, 78, 216, 0.45);
}
.brand-cn {
  font-size: 16px;
  font-weight: 800;
  letter-spacing: 0.8px;
  color: #0f2d4a;
  line-height: 1.3;
}
.brand-en {
  font-size: 8px;
  letter-spacing: 1.5px;
  color: #8ea4bb;
  margin-top: 2px;
}
.top-nav {
  display: flex;
  align-items: center;
  gap: 2px;
  height: 100%;
}
.nav-entry {
  position: relative;
  height: 100%;
  display: flex;
  align-items: center;
}
.nav-home,
.nav-trigger {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 38px;
  padding: 0 13px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: #3b526b;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.16s, color 0.16s;
  white-space: nowrap;
}
.nav-home:hover,
.nav-home.active {
  background: #eaf2fd;
  color: #1d4ed8;
}
.nav-trigger svg {
  width: 14px;
  height: 14px;
  transition: transform 0.2s;
}
.nav-trigger:hover,
.nav-trigger.open {
  background: #eaf2fd;
  color: #1d4ed8;
}
.nav-trigger.open svg {
  transform: rotate(180deg);
}
.nav-dropdown {
  position: absolute;
  top: 58px;
  left: 0;
  width: 236px;
  padding: 10px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid #e3ecf6;
  box-shadow: 0 22px 44px -18px rgba(15, 45, 74, 0.35), 0 4px 14px rgba(15, 45, 74, 0.06);
}
.dropdown-head {
  padding: 6px 10px 10px;
  border-bottom: 1px solid #eef3f9;
  margin-bottom: 6px;
}
.dropdown-title {
  display: block;
  font-size: 13px;
  font-weight: 700;
  color: #17324f;
}
.dropdown-desc {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: #8ea1b5;
}
.dropdown-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 10px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #405871;
  font-size: 13px;
  text-align: left;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}
.dropdown-item:hover {
  background: #eff6ff;
  color: #1d4ed8;
}
.dropdown-item.highlight {
  color: #1d4ed8;
  font-weight: 600;
}
.item-bullet {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #bfd4ea;
  flex: none;
}
.dropdown-item:hover .item-bullet,
.dropdown-item.highlight .item-bullet {
  background: #2563eb;
}
.item-name {
  flex: 1;
}
.item-link {
  font-size: 11px;
  color: #2563eb;
}
.drop-enter-active,
.drop-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.drop-enter-from,
.drop-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

.topbar-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 16px;
  flex: none;
}
.live-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 5px 11px;
  border-radius: 999px;
  background: #ecfdf5;
  border: 1px solid #c5f0df;
  color: #0f766e;
  font-size: 12px;
  font-weight: 600;
}
.live-chip .dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.18);
  animation: blink 1.8s infinite;
}
@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}
.user-trigger {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 8px 4px 4px;
  border-radius: 10px;
  cursor: pointer;
  outline: none;
  transition: background 0.16s;
}
.user-trigger:hover {
  background: #eef4fb;
}
.user-trigger img {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: #dbeafe;
}
.user-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}
.user-name {
  font-size: 13px;
  font-weight: 700;
  color: #17324f;
}
.user-role {
  font-size: 11px;
  color: #8a9cb0;
}
.caret {
  width: 14px;
  height: 14px;
  color: #8a9cb0;
}

/* ---------- 主区域 ---------- */
.dashboard {
  max-width: 1560px;
  margin: 0 auto;
  padding: 20px 24px 34px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.welcome-strip {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 22px 26px;
  border-radius: 16px;
  color: #fff;
  background:
    radial-gradient(circle at 86% 18%, rgba(125, 211, 252, 0.26), transparent 38%),
    linear-gradient(120deg, #0c2742 0%, #12406a 58%, #0f5b8f 100%);
  box-shadow: 0 16px 34px -20px rgba(12, 39, 66, 0.55);
}
.welcome-strip::after {
  content: '';
  position: absolute;
  right: 180px;
  top: -70px;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  border: 1px solid rgba(148, 197, 255, 0.16);
  box-shadow: 0 0 0 38px rgba(148, 197, 255, 0.05), 0 0 0 76px rgba(148, 197, 255, 0.035);
  pointer-events: none;
}
.welcome-tag {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(148, 197, 255, 0.22);
  font-size: 11.5px;
  color: #bae6fd;
  letter-spacing: 0.4px;
}
.pulse-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #34d399;
  box-shadow: 0 0 0 4px rgba(52, 211, 153, 0.18);
}
.welcome-left h1 {
  margin: 9px 0 5px;
  font-size: 25px;
  font-weight: 800;
  letter-spacing: 1.5px;
}
.welcome-left p {
  margin: 0;
  font-size: 13px;
  color: #b7d2e9;
}
.welcome-left p strong {
  color: #fbbf24;
  font-size: 14px;
  padding: 0 2px;
}
.welcome-right {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 6px 6px;
  flex: none;
}
.quick-stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.quick-label {
  font-size: 12px;
  color: #9fc3e2;
  letter-spacing: 0.5px;
}
.quick-value {
  font-size: 27px;
  line-height: 1.1;
  font-weight: 800;
  color: #fff;
  font-variant-numeric: tabular-nums;
}
.quick-value small {
  margin-left: 3px;
  font-size: 12px;
  font-weight: 500;
  color: #9fc3e2;
}
.divider {
  width: 1px;
  height: 36px;
  background: rgba(148, 197, 255, 0.2);
}

.grid-row {
  display: grid;
  gap: 16px;
}
.row-main {
  grid-template-columns: minmax(0, 1.72fr) minmax(0, 1fr);
}
.row-second {
  grid-template-columns: minmax(0, 1.55fr) minmax(0, 1fr);
}
.row-third {
  grid-template-columns: minmax(0, 1.38fr) minmax(0, 1fr);
}

.panel {
  background: #fff;
  border: 1px solid #e5edf6;
  border-radius: 16px;
  padding: 18px 20px;
  box-shadow: 0 10px 28px -24px rgba(15, 45, 74, 0.4);
  min-width: 0;
}
.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 14px;
}
.panel-head h2 {
  position: relative;
  margin: 0;
  padding-left: 12px;
  font-size: 16px;
  font-weight: 800;
  color: #14314f;
  letter-spacing: 0.4px;
  line-height: 1.4;
}
.panel-head h2::before {
  content: '';
  position: absolute;
  left: 0;
  top: 4px;
  bottom: 4px;
  width: 4px;
  border-radius: 4px;
  background: linear-gradient(180deg, #38bdf8, #2563eb);
}
.panel-head p {
  margin: 5px 0 0;
  font-size: 12px;
  color: #8b9eb2;
}
.head-strong {
  color: #2563eb;
  font-size: 13px;
}
.head-warn {
  color: #dc2626;
  font-size: 13px;
}
.map-legend {
  display: flex;
  align-items: center;
  gap: 13px;
  padding-top: 3px;
  font-size: 11.5px;
  color: #7b8fa5;
  white-space: nowrap;
}
.lg {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 4px;
}
.lg.green { background: #16a34a; }
.lg.blue { background: #2563eb; }
.lg.orange { background: #f59e0b; }

/* 地图 */
.map-panel {
  display: flex;
  flex-direction: column;
}
.map-wrap {
  position: relative;
  flex: 1;
  border-radius: 12px;
  overflow: hidden;
  background: #e8f1fa;
  border: 1px solid #dce9f5;
  min-height: 330px;
}
.map-wrap img {
  width: 100%;
  height: 100%;
  min-height: 330px;
  max-height: 420px;
  object-fit: cover;
  display: block;
}
.map-caption {
  position: absolute;
  left: 14px;
  right: 14px;
  bottom: 12px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.caption-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 12px;
  border-radius: 9px;
  background: rgba(11, 33, 56, 0.82);
  backdrop-filter: blur(6px);
  color: #c7dcf0;
  font-size: 11.5px;
}
.caption-item strong {
  color: #fff;
  font-size: 13px;
}
.caption-item strong.warn {
  color: #fbbf24;
}

/* 环境 */
.live-tag {
  padding: 3px 9px;
  border-radius: 6px;
  font-size: 10.5px;
  font-weight: 800;
  letter-spacing: 1.2px;
  color: #0f766e;
  background: #dff8f0;
  border: 1px solid #b6ebdb;
}
.env-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.env-card {
  position: relative;
  padding: 12px 13px 11px;
  border-radius: 12px;
  background: #f7faff;
  border: 1px solid #e8f0f9;
  overflow: hidden;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}
.env-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 20px -16px rgba(15, 45, 74, 0.5);
}
.env-top {
  display: flex;
  align-items: center;
  gap: 7px;
}
.env-icon {
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  background: #e0efff;
  color: #2563eb;
}
.env-icon svg {
  width: 16px;
  height: 16px;
}
.env-name {
  font-size: 12.5px;
  color: #5c738b;
  font-weight: 600;
}
.env-value {
  margin: 7px 0 8px;
  font-size: 23px;
  font-weight: 800;
  color: #12304e;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}
.env-value small {
  margin-left: 4px;
  font-size: 11.5px;
  font-weight: 500;
  color: #8da2b8;
}
.env-bar {
  height: 4px;
  border-radius: 4px;
  background: #e6eef8;
  overflow: hidden;
}
.env-bar span {
  display: block;
  height: 100%;
  border-radius: 4px;
  background: linear-gradient(90deg, #60a5fa, #2563eb);
  transition: width 0.5s ease;
}
.env-status {
  margin-top: 6px;
  font-size: 11px;
  color: #16a34a;
}
.env-card.env-pm25 .env-icon,
.env-card.env-pm10 .env-icon {
  background: #fff3df;
  color: #d97706;
}
.env-card.env-pm25 .env-bar span,
.env-card.env-pm10 .env-bar span {
  background: linear-gradient(90deg, #fbbf24, #f59e0b);
}
.env-card.env-pm25 .env-status,
.env-card.env-pm10 .env-status {
  color: #b45309;
}
.env-card.env-noise .env-icon {
  background: #f3e8ff;
  color: #7c3aed;
}
.env-card.env-noise .env-bar span {
  background: linear-gradient(90deg, #a78bfa, #7c3aed);
}
.env-card.env-noise .env-status {
  color: #16a34a;
}

/* 图表 */
.chart-chip {
  padding: 4px 10px;
  border-radius: 7px;
  font-size: 11.5px;
  color: #647c94;
  background: #f2f7fc;
  border: 1px solid #e2ecf7;
  white-space: nowrap;
}
.chart-box {
  width: 100%;
  height: 290px;
}

/* 设备统计 */
.summary-pill {
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 600;
  color: #1d4ed8;
  background: #eaf2ff;
  white-space: nowrap;
}
.device-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.device-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 12px;
  border-radius: 12px;
  background: #f8fbff;
  border: 1px solid #e8f0f9;
  transition: border-color 0.18s, box-shadow 0.18s;
}
.device-card:hover {
  border-color: #cfe1f5;
  box-shadow: 0 8px 18px -16px rgba(15, 45, 74, 0.5);
}
.device-icon {
  flex: none;
  width: 44px;
  height: 44px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  background: #e8f2ff;
}
.device-icon img {
  width: 32px;
  height: 32px;
  border-radius: 7px;
}
.device-icon.tone-1 { background: #e6faf3; }
.device-icon.tone-2 { background: #fff4e5; }
.device-icon.tone-3 { background: #f1ecff; }
.device-info {
  flex: 1;
  min-width: 0;
}
.device-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}
.device-name {
  font-size: 13.5px;
  font-weight: 700;
  color: #1b3957;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.alert-badge,
.ok-badge {
  flex: none;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 600;
}
.alert-badge {
  color: #c2410c;
  background: #ffedd5;
}
.ok-badge {
  color: #15803d;
  background: #dcfce7;
}
.device-progress {
  display: flex;
  align-items: center;
  gap: 9px;
}
.progress-track {
  flex: 1;
  height: 6px;
  border-radius: 6px;
  background: #e7eff8;
  overflow: hidden;
}
.progress-fill {
  display: block;
  height: 100%;
  border-radius: 6px;
  background: linear-gradient(90deg, #34d399, #0d9488);
  transition: width 0.5s ease;
}
.progress-text {
  flex: none;
  font-size: 11.5px;
  color: #6b8199;
  font-variant-numeric: tabular-nums;
}

/* 喷淋表 */
.soft-tag {
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 600;
  color: #0f766e;
  background: #e8faf5;
  white-space: nowrap;
}
.soft-tag.danger {
  color: #b42318;
  background: #fff0ee;
}
.spray-table {
  display: flex;
  flex-direction: column;
}
.spray-row {
  display: grid;
  grid-template-columns: 1.25fr 0.85fr 1.3fr 1.05fr 0.85fr;
  align-items: center;
  gap: 10px;
  padding: 10px 10px;
  border-radius: 9px;
  font-size: 12.5px;
  color: #445d76;
  border-bottom: 1px solid #f0f4f9;
  transition: background 0.15s;
}
.spray-row:last-child {
  border-bottom: none;
}
.spray-row:not(.spray-head-row):hover {
  background: #f5f9fe;
}
.spray-head-row {
  padding-top: 6px;
  padding-bottom: 9px;
  font-size: 11.5px;
  font-weight: 700;
  color: #7e93a9;
  background: #f7fafd;
  border-radius: 8px;
  border-bottom: none;
  margin-bottom: 2px;
}
.spray-device {
  font-weight: 700;
  color: #1b3957;
}
.ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.mono {
  font-variant-numeric: tabular-nums;
  color: #5a7189;
}
.spray-status {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
}
.spray-status.auto {
  color: #1d4ed8;
  background: #e8f1ff;
}
.spray-status.fog {
  color: #0f766e;
  background: #e3f8f1;
}

/* 报警列表 */
.alert-list {
  display: flex;
  flex-direction: column;
  max-height: 336px;
  overflow-y: auto;
  padding-right: 4px;
}
.alert-item {
  display: flex;
  gap: 10px;
  padding-bottom: 12px;
}
.alert-item:last-child {
  padding-bottom: 2px;
}
.alert-rail {
  position: relative;
  flex: none;
  width: 14px;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-top: 5px;
}
.alert-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #ef4444;
  box-shadow: 0 0 0 4px rgba(239, 68, 68, 0.13);
  z-index: 1;
}
.alert-item.done .alert-dot {
  background: #22c55e;
  box-shadow: 0 0 0 4px rgba(34, 197, 94, 0.12);
}
.alert-line {
  flex: 1;
  width: 1px;
  margin-top: 4px;
  background: #e4edf6;
}
.alert-body {
  flex: 1;
  min-width: 0;
  padding: 9px 11px;
  border-radius: 10px;
  background: #fafcff;
  border: 1px solid #ecf2f9;
}
.alert-item:not(.done) .alert-body {
  background: #fffafa;
  border-color: #fde4e1;
}
.alert-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 5px;
}
.alert-type {
  padding: 1px 6px;
  border-radius: 5px;
  font-size: 10.5px;
  font-weight: 600;
}
.alert-type.type-device {
  color: #b45309;
  background: #ffefd6;
}
.alert-type.type-site {
  color: #7c3aed;
  background: #f0eaff;
}
.alert-state {
  font-size: 10.5px;
  font-weight: 600;
}
.alert-state.pending {
  color: #dc2626;
}
.alert-state.handled {
  color: #16a34a;
}
.alert-content {
  font-size: 13px;
  font-weight: 600;
  color: #1d3a57;
  line-height: 1.45;
}
.alert-meta {
  margin-top: 4px;
  font-size: 11px;
  color: #8a9eb3;
  display: flex;
  align-items: center;
  gap: 5px;
  flex-wrap: wrap;
}
.meta-dot {
  color: #c2cfdd;
}

@media (max-width: 1180px) {
  .top-nav {
    display: none;
  }
  .row-main,
  .row-second,
  .row-third {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (max-width: 760px) {
  .topbar {
    padding: 0 12px;
  }
  .brand-en,
  .live-chip,
  .user-text {
    display: none;
  }
  .dashboard {
    padding: 12px;
  }
  .welcome-strip {
    flex-direction: column;
    align-items: flex-start;
    padding: 18px;
  }
  .welcome-right {
    width: 100%;
    justify-content: space-between;
    gap: 10px;
  }
  .spray-row {
    grid-template-columns: 1.2fr 1fr 0.95fr;
  }
  .spray-row > span:nth-child(2),
  .spray-row > span:nth-child(3) {
    display: none;
  }
}
</style>