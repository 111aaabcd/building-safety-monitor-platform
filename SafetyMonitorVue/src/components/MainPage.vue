<template>
  <div class="app-shell">
    <!-- 左侧导航 -->
    <aside class="app-sidebar">
      <div class="sidebar-brand" @click="router.push('/home')">
        <img :src="logo" alt="平台 Logo" />
        <div class="brand-text">
          <div class="brand-title">建筑安全监控</div>
          <div class="brand-sub">SMART SAFETY</div>
        </div>
      </div>

      <nav class="sidebar-nav">
        <div class="nav-section-label">工作台</div>
        <router-link to="/home" class="nav-item" :class="{ active: isHome }">
          <svg viewBox="0 0 24 24" fill="none"><rect x="3.5" y="3.5" width="7.2" height="7.2" rx="1.6" stroke="currentColor" stroke-width="1.7"/><rect x="13.3" y="3.5" width="7.2" height="7.2" rx="1.6" stroke="currentColor" stroke-width="1.7"/><rect x="3.5" y="13.3" width="7.2" height="7.2" rx="1.6" stroke="currentColor" stroke-width="1.7"/><rect x="13.3" y="13.3" width="7.2" height="7.2" rx="1.6" stroke="currentColor" stroke-width="1.7"/></svg>
          <span>首页</span>
        </router-link>

        <div class="nav-section-label mt">施工场地</div>
        <router-link
          v-for="item in siteMenus"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: route.path === item.path }"
        >
          <svg viewBox="0 0 24 24" fill="none">
            <template v-if="item.icon === 'camera'"><rect x="3.5" y="6.5" width="11.5" height="11" rx="2" stroke="currentColor" stroke-width="1.7"/><path d="m15 10.5 5-3v9l-5-3M8 11.2a1.8 1.8 0 1 0 0 3.6 1.8 1.8 0 0 0 0-3.6Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/></template>
            <template v-else-if="item.icon === 'risk'"><path d="M12 3.5 5 6.2v5.4c0 4.2 2.8 7.4 7 8.9 4.2-1.5 7-4.7 7-8.9V6.2L12 3.5Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="m9 12 2.1 2.1L15 10.2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></template>
            <template v-else><rect x="5" y="5" width="14" height="14" rx="3" stroke="currentColor" stroke-width="1.7"/><path d="M9 9.5h6M9 12.2h6M9 14.9h3.5M12 3v2M12 19v2M3 12h2M19 12h2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></template>
          </svg>
          <span>{{ item.label }}</span>
          <span class="nav-arrow">›</span>
        </router-link>

        <div class="nav-section-label mt">设备中心</div>
        <router-link
          v-for="item in deviceMenus"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: route.path === item.path }"
        >
          <svg viewBox="0 0 24 24" fill="none">
            <path v-if="item.icon === 'type'" d="M5 4h14a1 1 0 011 1v4H4V5a1 1 0 011-1zm-1 7h16v8a1 1 0 01-1 1H5a1 1 0 01-1-1v-8z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path v-if="item.icon === 'type'" d="M9 12v4M15 12v4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/>
            <template v-else-if="item.icon === 'location'"><path d="M12 21s6.5-5.6 6.5-11a6.5 6.5 0 10-13 0c0 5.4 6.5 11 6.5 11z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><circle cx="12" cy="10" r="2.3" stroke="currentColor" stroke-width="1.7"/></template>
            <template v-else><rect x="4" y="5" width="16" height="12" rx="2" stroke="currentColor" stroke-width="1.7"/><path d="M8 21h8M12 17v4M7 9h4M7 12.5h7" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></template>
          </svg>
          <span>{{ item.label }}</span>
          <span class="nav-arrow">›</span>
        </router-link>

        <div class="nav-section-label mt">施工设备</div>
        <router-link
          v-for="item in equipMenus"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: route.path === item.path }"
        >
          <svg viewBox="0 0 24 24" fill="none">
            <template v-if="item.icon === 'overview'"><rect x="3.5" y="4" width="7.5" height="7" rx="1.6" stroke="currentColor" stroke-width="1.7"/><rect x="13" y="4" width="7.5" height="7" rx="1.6" stroke="currentColor" stroke-width="1.7"/><rect x="3.5" y="13" width="7.5" height="7" rx="1.6" stroke="currentColor" stroke-width="1.7"/><path d="M13 16.5h7.5M16.75 13v7" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></template>
            <template v-else-if="item.icon === 'tower'"><path d="M3.5 20.5h17M7 20.5V8M11 20.5V8M7 8l4-3 4 3M4 11h15M15.5 11v5M14 16h3" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></template>
            <template v-else-if="item.icon === 'lift'"><rect x="7" y="3.5" width="10" height="17" rx="2" stroke="currentColor" stroke-width="1.7"/><path d="M7 8h10M7 16h10M12 6v-2M12 20v1" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></template>
            <template v-else-if="item.icon === 'highform'"><path d="M5 20.5V4.5M12 20.5V4.5M19 20.5V4.5M4 8h16M4 13h16M4 18h16" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></template>
            <template v-else-if="item.icon === 'foundation'"><path d="M3 6h18M5 6v10l7 4 7-4V6M9 10v7M15 10v7M9 13h6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></template>
            <template v-else-if="item.icon === 'alarm'"><path d="M6 17V11a6 6 0 1112 0v6l1.6 2H4.4L6 17z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M10 20.5a2.2 2.2 0 004 0" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></template>
            <template v-else-if="item.icon === 'offline'"><path d="M8 4v13M8 4L5 7M8 4l3 3M16 20V7M16 20l-3-3M16 20l3-3" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></template>
            <template v-else><rect x="7" y="3.5" width="10" height="17" rx="2" stroke="currentColor" stroke-width="1.7"/><path d="M7 8h10M7 16h10M12 6v-2M12 20v1" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></template>
          </svg>
          <span>{{ item.label }}</span>
          <span class="nav-arrow">›</span>
        </router-link>

        <div class="nav-section-label mt">监测配置</div>
        <router-link
          v-for="item in monitorMenus"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: route.path === item.path }"
        >
          <svg viewBox="0 0 24 24" fill="none">
            <template v-if="item.icon === 'point'"><circle cx="12" cy="12" r="7.5" stroke="currentColor" stroke-width="1.7"/><circle cx="12" cy="12" r="2.4" stroke="currentColor" stroke-width="1.7"/><path d="M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></template>
            <template v-else><path d="M4 7h8M16 7h4M4 12h3M11 12h9M4 17h10M18 17h2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><circle cx="14" cy="7" r="2" stroke="currentColor" stroke-width="1.7"/><circle cx="9" cy="12" r="2" stroke="currentColor" stroke-width="1.7"/><circle cx="16" cy="17" r="2" stroke="currentColor" stroke-width="1.7"/></template>
          </svg>
          <span>{{ item.label }}</span>
          <span class="nav-arrow">›</span>
        </router-link>

        <div class="nav-section-label mt">施工环境</div>
        <router-link
          v-for="item in envMenus"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: route.path === item.path }"
        >
          <svg viewBox="0 0 24 24" fill="none">
            <template v-if="item.icon === 'realtime'"><path d="M3 12h3.5l2.3-6 4.2 12 2.5-6H21" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></template>
            <template v-else-if="item.icon === 'history'"><ellipse cx="12" cy="6" rx="7" ry="3" stroke="currentColor" stroke-width="1.7"/><path d="M5 6v5.5c0 1.7 3.1 3 7 3s7-1.3 7-3V6M5 12v5.5c0 1.7 3.1 3 7 3s7-1.3 7-3V12" stroke="currentColor" stroke-width="1.7"/></template>
            <template v-else-if="item.icon === 'task'"><circle cx="12" cy="12" r="8.5" stroke="currentColor" stroke-width="1.7"/><path d="M12 7.5V12l3 2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></template>
            <template v-else-if="item.icon === 'record'"><path d="M8 6h12M8 12h12M8 18h12" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><circle cx="4" cy="6" r="1.3" fill="currentColor"/><circle cx="4" cy="12" r="1.3" fill="currentColor"/><circle cx="4" cy="18" r="1.3" fill="currentColor"/></template>
            <template v-else><path d="M6 17V11a6 6 0 1112 0v6l1.6 2H4.4L6 17z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M10 20.5a2.2 2.2 0 004 0" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></template>
          </svg>
          <span>{{ item.label }}</span>
          <span class="nav-arrow">›</span>
        </router-link>
      </nav>

      <div class="sidebar-footer">
        <div class="status-pill">
          <span class="dot"></span>
          <div>
            <div class="pill-title">Mock 数据服务</div>
            <div class="pill-sub">本地模拟接口运行中</div>
          </div>
        </div>
        <div class="version">Safety Monitor · Vue 3</div>
      </div>
    </aside>

    <!-- 右侧主区域 -->
    <div class="app-main">
      <header class="app-header">
        <div class="header-left">
          <div class="crumb">
            <span>建筑安全智能监控平台</span>
            <span class="sep">/</span>
            <span class="current">{{ pageTitle }}</span>
          </div>
        </div>

        <div class="header-right">
          <div class="mock-badge" title="当前使用浏览器本地 Mock 接口，可无缝切换真实后端">
            <span class="dot"></span>
            Mock 模式
          </div>

          <el-dropdown trigger="click" @command="handleUserCommand">
            <div class="user-box">
              <img :src="avatar" alt="用户头像" />
              <div class="user-meta">
                <div class="user-name">{{ username }}</div>
                <div class="user-role">项目管理员</div>
              </div>
              <svg class="caret" viewBox="0 0 16 16" fill="none"><path d="M4 6l4 4 4-4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="home">返回首页</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="app-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script>
import logo from '@/assets/img/logo.svg'
import avatar from '@/assets/img/avatar.svg'
import { logout } from '@/api/login'
import { resetMockDb } from '@/mock'

export default {
  name: 'MainPage',
  data() {
    return {
      logo,
      avatar,
      siteMenus: [
        { path: '/videoSurveillance', label: '现场监控', icon: 'camera' },
        { path: '/videoManagement', label: '风险识别设置', icon: 'risk' },
        { path: '/videoAIHazardIdentification', label: 'AI风险识别与处理', icon: 'ai' }
      ],
      deviceMenus: [
        { path: '/equipmentType', label: '设备类型管理', icon: 'type' },
        { path: '/equipmentLocation', label: '设备位置管理', icon: 'location' },
        { path: '/equipmentAssets', label: '设备参数管理', icon: 'device' }
      ],
      equipMenus: [
        { path: '/equipmentOverview', label: '机械设备总览', icon: 'overview' },
        { path: '/equipmentTowerCraneMnt', label: '塔机监测分析', icon: 'tower' },
        { path: '/equipmentLiftMnt', label: '升降机监测分析', icon: 'lift' },
        { path: '/equipmentHighFormworkMnt', label: '高支模监测分析', icon: 'highform' },
        { path: '/equipmentDeepExcavationMnt', label: '深基坑监测分析', icon: 'foundation' },
        { path: '/equipmentAlarmRecord', label: '监测报警记录', icon: 'alarm' },
        { path: '/equipmentOnOfflineRecord', label: '设备上下线记录', icon: 'offline' }
      ],
      monitorMenus: [
        { path: '/deviceMonitoringPoint', label: '设备监测点管理', icon: 'point' },
        { path: '/environmentMonitoring', label: '环境监测管理', icon: 'env' }
      ],
      envMenus: [
        { path: '/environmentalMonitoring', label: '环境实时监测', icon: 'realtime' },
        { path: '/environmentalHistoryData', label: '环境监测历史数据', icon: 'history' },
        { path: '/environmentalSprayingTask', label: '喷淋任务', icon: 'task' },
        { path: '/environmentalSprayingRecord', label: '自动喷淋记录', icon: 'record' },
        { path: '/environmentalAlarmRecord', label: '环境监测报警记录', icon: 'alarm' }
      ]
    }
  },
  computed: {
    route() {
      return this.$route
    },
    isHome() {
      return this.$route.path === '/home'
    },
    pageTitle() {
      const map = {
        '/home': '首页看板',
        '/videoSurveillance': '现场监控',
        '/videoManagement': '风险识别设置',
        '/videoAIHazardIdentification': 'AI风险识别与处理',
        '/equipmentType': '设备类型管理',
        '/equipmentLocation': '设备位置管理',
        '/equipmentAssets': '设备参数管理',
        '/equipmentOverview': '机械设备总览',
        '/equipmentTowerCraneMnt': '塔机监测分析',
        '/equipmentLiftMnt': '升降机监测分析',
        '/equipmentHighFormworkMnt': '高支模监测分析',
        '/equipmentDeepExcavationMnt': '深基坑监测分析',
        '/equipmentAlarmRecord': '监测报警记录',
        '/equipmentOnOfflineRecord': '设备上下线记录',
        '/deviceMonitoringPoint': '设备监测点管理',
        '/environmentMonitoring': '环境监测管理',
        '/environmentalMonitoring': '环境实时监测',
        '/environmentalHistoryData': '环境监测历史数据',
        '/environmentalSprayingTask': '喷淋任务',
        '/environmentalSprayingRecord': '自动喷淋记录',
        '/environmentalAlarmRecord': '环境监测报警记录'
      }
      return map[this.$route.path] || '首页看板'
    },
    username() {
      return this.$store.state.user?.username || this.$store.getters.username || 'admin'
    }
  },
  methods: {
    async handleUserCommand(command) {
      if (command === 'home') {
        this.$router.push('/home')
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
        resetMockDb()
        this.$message.success('已安全退出')
        this.$router.replace('/login')
      }
    }
  }
}
</script>

<style scoped>
.app-shell {
  display: flex;
  min-height: 100vh;
  background: #f2f6fb;
}

/* 侧边栏 */
.app-sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  width: 232px;
  flex: none;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #0b2138 0%, #0e2a47 55%, #10345a 100%);
  color: #fff;
  box-shadow: 4px 0 20px rgba(11, 33, 56, 0.14);
  z-index: 20;
}
.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 20px 18px 18px;
  cursor: pointer;
  border-bottom: 1px solid rgba(148, 197, 255, 0.12);
}
.sidebar-brand img {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.3);
}
.brand-title {
  font-size: 16px;
  font-weight: 800;
  letter-spacing: 1px;
  color: #f0f9ff;
}
.brand-sub {
  margin-top: 3px;
  font-size: 9px;
  letter-spacing: 2px;
  color: #7fb0d8;
}

.sidebar-nav {
  flex: 1;
  overflow-y: auto;
  padding: 14px 12px;
}
.nav-section-label {
  padding: 6px 10px 8px;
  font-size: 11px;
  letter-spacing: 1.5px;
  color: #6f95b8;
  text-transform: uppercase;
}
.nav-section-label.mt {
  margin-top: 14px;
}
.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 12px;
  margin-bottom: 4px;
  border-radius: 10px;
  color: #b5cee6;
  font-size: 13.5px;
  text-decoration: none;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}
.nav-item svg {
  width: 19px;
  height: 19px;
  flex: none;
}
.nav-item:hover {
  background: rgba(125, 211, 252, 0.1);
  color: #e8f4ff;
}
.nav-item.active {
  background: linear-gradient(90deg, rgba(37, 99, 235, 0.85), rgba(14, 165, 233, 0.55));
  color: #fff;
  font-weight: 600;
  box-shadow: 0 8px 18px -8px rgba(14, 165, 233, 0.65);
}
.nav-item.active::before {
  content: '';
  position: absolute;
  left: -12px;
  top: 22%;
  bottom: 22%;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: #7dd3fc;
}
.nav-arrow {
  margin-left: auto;
  font-size: 16px;
  opacity: 0.55;
}

.sidebar-footer {
  padding: 14px 14px 16px;
  border-top: 1px solid rgba(148, 197, 255, 0.12);
}
.status-pill {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 10px 11px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(148, 197, 255, 0.12);
}
.status-pill .dot,
.mock-badge .dot {
  width: 8px;
  height: 8px;
  flex: none;
  border-radius: 50%;
  background: #34d399;
  box-shadow: 0 0 0 4px rgba(52, 211, 153, 0.16);
  animation: pulse 2s infinite;
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.45; }
}
.pill-title {
  font-size: 12px;
  font-weight: 600;
  color: #dbeafe;
}
.pill-sub {
  margin-top: 2px;
  font-size: 10.5px;
  color: #7fa3c4;
}
.version {
  margin-top: 10px;
  text-align: center;
  font-size: 10px;
  letter-spacing: 0.5px;
  color: #5f83a5;
}

/* 主区域 */
.app-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.app-header {
  position: sticky;
  top: 0;
  z-index: 15;
  height: 62px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #e2eaf4;
}
.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #8093a8;
}
.crumb .sep {
  color: #c0cddb;
}
.crumb .current {
  color: #17324f;
  font-weight: 700;
  font-size: 14px;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}
.mock-badge {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 5px 11px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  color: #0f766e;
  background: #e7faf5;
  border: 1px solid #bdeee2;
}
.mock-badge .dot {
  background: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.15);
}
.user-box {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 8px 4px 4px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.16s;
  outline: none;
}
.user-box:hover {
  background: #eef4fb;
}
.user-box img {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: #dbeafe;
}
.user-name {
  font-size: 13px;
  font-weight: 700;
  color: #17324f;
  line-height: 1.25;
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
.app-content {
  flex: 1;
  min-width: 0;
  padding: 20px 22px 28px;
}

@media (max-width: 900px) {
  .app-sidebar {
    width: 196px;
  }
  .app-content {
    padding: 14px;
  }
}
@media (max-width: 720px) {
  .app-shell {
    flex-direction: column;
  }
  .app-sidebar {
    position: static;
    width: 100%;
    height: auto;
  }
  .sidebar-nav {
    display: flex;
    gap: 6px;
    padding: 8px 10px;
    overflow-x: auto;
  }
  .nav-section-label,
  .nav-arrow,
  .sidebar-footer {
    display: none;
  }
  .nav-item {
    white-space: nowrap;
    margin-bottom: 0;
  }
  .nav-item.active::before {
    display: none;
  }
  .app-header {
    padding: 0 12px;
  }
  .crumb > span:first-child,
  .crumb .sep,
  .user-meta,
  .mock-badge {
    display: none;
  }
}
</style>