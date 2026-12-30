import { createRouter, createWebHistory } from 'vue-router'
import store from '@/store'
import MainPage from '@/components/MainPage.vue'

const routes = [
  {
    path: '/',
    redirect: '/home'
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false, title: '登录' }
  },
  {
    path: '/home',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { requiresAuth: true, title: '首页' }
  },
  {
    path: '/videoSurveillance',
    component: MainPage,
    meta: { requiresAuth: true, title: '现场监控' },
    children: [
      {
        path: '',
        name: 'VideoSurveillance',
        component: () => import('@/views/VideoSurveillance.vue'),
        meta: { requiresAuth: true, title: '现场监控' }
      }
    ]
  },
  {
    path: '/videoManagement',
    component: MainPage,
    meta: { requiresAuth: true, title: '风险识别设置' },
    children: [
      {
        path: '',
        name: 'VideoManagement',
        component: () => import('@/views/VideoManagement.vue'),
        meta: { requiresAuth: true, title: '风险识别设置' }
      }
    ]
  },
  {
    path: '/videoAIHazardIdentification',
    component: MainPage,
    meta: { requiresAuth: true, title: 'AI风险识别与处理' },
    children: [
      {
        path: '',
        name: 'VideoAIHazardIdentification',
        component: () => import('@/views/VideoAIHazardIdentification.vue'),
        meta: { requiresAuth: true, title: 'AI风险识别与处理' }
      }
    ]
  },
  {
    path: '/equipmentType',
    component: MainPage,
    meta: { requiresAuth: true, title: '设备类型管理' },
    children: [
      {
        path: '',
        name: 'EquipmentType',
        component: () => import('@/views/DeviceCategoryMng.vue'),
        meta: { requiresAuth: true, title: '设备类型管理' }
      }
    ]
  },
  {
    path: '/equipmentLocation',
    component: MainPage,
    meta: { requiresAuth: true, title: '设备位置管理' },
    children: [
      {
        path: '',
        name: 'EquipmentLocation',
        component: () => import('@/views/DeviceLocationMng.vue'),
        meta: { requiresAuth: true, title: '设备位置管理' }
      }
    ]
  },
  {
    path: '/equipmentAssets',
    component: MainPage,
    meta: { requiresAuth: true, title: '设备参数管理' },
    children: [
      {
        path: '',
        name: 'EquipmentAssets',
        component: () => import('@/views/DeviceParamMng.vue'),
        meta: { requiresAuth: true, title: '设备参数管理' }
      }
    ]
  },
  {
    path: '/deviceMonitoringPoint',
    component: MainPage,
    meta: { requiresAuth: true, title: '设备监测点管理' },
    children: [
      {
        path: '',
        name: 'DeviceMonitoringPoint',
        component: () => import('@/views/DeviceMonitoringPointMng.vue'),
        meta: { requiresAuth: true, title: '设备监测点管理' }
      }
    ]
  },
  {
    path: '/environmentMonitoring',
    component: MainPage,
    meta: { requiresAuth: true, title: '环境监测管理' },
    children: [
      {
        path: '',
        name: 'EnvironmentMonitoring',
        component: () => import('@/views/EnvironmentMonitoringMng.vue'),
        meta: { requiresAuth: true, title: '环境监测管理' }
      }
    ]
  },
  {
    path: '/environmentalMonitoring',
    component: MainPage,
    meta: { requiresAuth: true, title: '环境实时监测' },
    children: [
      {
        path: '',
        name: 'EnvironmentalMonitoring',
        component: () => import('@/views/EnvironmentalMonitoring.vue'),
        meta: { requiresAuth: true, title: '环境实时监测' }
      }
    ]
  },
  {
    path: '/environmentalHistoryData',
    component: MainPage,
    meta: { requiresAuth: true, title: '环境监测历史数据' },
    children: [
      {
        path: '',
        name: 'EnvironmentalHistoryData',
        component: () => import('@/views/EnvironmentalHistoryData.vue'),
        meta: { requiresAuth: true, title: '环境监测历史数据' }
      }
    ]
  },
  {
    path: '/environmentalSprayingTask',
    component: MainPage,
    meta: { requiresAuth: true, title: '喷淋任务' },
    children: [
      {
        path: '',
        name: 'EnvironmentalSprayingTask',
        component: () => import('@/views/EnvironmentalSprayingTask.vue'),
        meta: { requiresAuth: true, title: '喷淋任务' }
      }
    ]
  },
  {
    path: '/environmentalSprayingRecord',
    component: MainPage,
    meta: { requiresAuth: true, title: '自动喷淋记录' },
    children: [
      {
        path: '',
        name: 'EnvironmentalSprayingRecord',
        component: () => import('@/views/EnvironmentalSprayingRecord.vue'),
        meta: { requiresAuth: true, title: '自动喷淋记录' }
      }
    ]
  },
  {
    path: '/environmentalAlarmRecord',
    component: MainPage,
    meta: { requiresAuth: true, title: '环境监测报警记录' },
    children: [
      {
        path: '',
        name: 'EnvironmentalAlarmRecord',
        component: () => import('@/views/EnvironmentalAlarmRecord.vue'),
        meta: { requiresAuth: true, title: '环境监测报警记录' }
      }
    ]
  },
  {
    path: '/equipmentOverview',
    component: MainPage,
    meta: { requiresAuth: true, title: '机械设备总览' },
    children: [
      {
        path: '',
        name: 'EquipmentOverview',
        component: () => import('@/views/EquipmentOverview.vue'),
        meta: { requiresAuth: true, title: '机械设备总览' }
      }
    ]
  },
  {
    path: '/equipmentTowerCraneMnt',
    component: MainPage,
    meta: { requiresAuth: true, title: '塔机监测分析' },
    children: [
      {
        path: '',
        name: 'EquipmentTowerCraneMnt',
        component: () => import('@/views/EquipmentTowerCraneMnt.vue'),
        meta: { requiresAuth: true, title: '塔机监测分析' }
      }
    ]
  },
  {
    path: '/equipmentLiftMnt',
    component: MainPage,
    meta: { requiresAuth: true, title: '升降机监测分析' },
    children: [
      {
        path: '',
        name: 'EquipmentLiftMnt',
        component: () => import('@/views/EquipmentLiftMnt.vue'),
        meta: { requiresAuth: true, title: '升降机监测分析' }
      }
    ]
  },
  {
    path: '/equipmentHighFormworkMnt',
    component: MainPage,
    meta: { requiresAuth: true, title: '高支模监测分析' },
    children: [
      {
        path: '',
        name: 'EquipmentHighFormworkMnt',
        component: () => import('@/views/EquipmentHighFormworkMnt.vue'),
        meta: { requiresAuth: true, title: '高支模监测分析' }
      }
    ]
  },
  {
    path: '/equipmentDeepExcavationMnt',
    component: MainPage,
    meta: { requiresAuth: true, title: '深基坑监测分析' },
    children: [
      {
        path: '',
        name: 'EquipmentDeepExcavationMnt',
        component: () => import('@/views/EquipmentDeepExcavationMnt.vue'),
        meta: { requiresAuth: true, title: '深基坑监测分析' }
      }
    ]
  },
  {
    path: '/equipmentAlarmRecord',
    component: MainPage,
    meta: { requiresAuth: true, title: '监测报警记录' },
    children: [
      {
        path: '',
        name: 'EquipmentAlarmRecord',
        component: () => import('@/views/EquipmentAlarmRecord.vue'),
        meta: { requiresAuth: true, title: '监测报警记录' }
      }
    ]
  },
  {
    path: '/equipmentOnOfflineRecord',
    component: MainPage,
    meta: { requiresAuth: true, title: '设备上下线记录' },
    children: [
      {
        path: '',
        name: 'EquipmentOnOfflineRecord',
        component: () => import('@/views/EquipmentOnOfflineRecord.vue'),
        meta: { requiresAuth: true, title: '设备上下线记录' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/home'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  // Vuex 与 localStorage 双通道判断，防止刷新页面后状态不同步
  const token = store.state.token || localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    return next({ path: '/login', query: to.fullPath && to.fullPath !== '/home' ? { redirect: to.fullPath } : {} })
  }
  if (to.path === '/login' && token) {
    return next('/home')
  }
  return next()
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - 建筑安全智能监控平台` : '建筑安全智能监控平台'
})

export default router