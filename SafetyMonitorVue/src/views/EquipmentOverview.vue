<template>
  <div class="biz-page equipment-overview-page">
    <div class="biz-head">
      <div>
        <h1>机械设备总览</h1>
        <p>集中监控塔机、升降机、深基坑与高支模设备，支持按设备类型切换平面定位、今日统计与实时运行列表</p>
      </div>
      <div class="biz-head-actions">
        <span class="live-chip"><span class="live-dot"></span>每 30 秒自动刷新</span>
        <span class="biz-tag blue plain">施工设备</span>
      </div>
    </div>

    <div class="overview-workspace">
      <!-- 左侧设备类型导航 -->
      <aside class="type-rail" aria-label="设备类型切换">
        <div class="rail-caption">设备类型</div>
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          class="rail-btn"
          :class="{ active: type === tab.value }"
          :data-testid="`overview-tab-${tab.key}`"
          @click="equipmentSwitch(tab.value)"
        >
          <span class="rail-icon">
            <!-- 总览 -->
            <svg v-if="tab.value === 5" viewBox="0 0 24 24" fill="none">
              <rect x="3.5" y="3.5" width="7" height="7" rx="1.6" stroke="currentColor" stroke-width="1.7" />
              <rect x="13.5" y="3.5" width="7" height="7" rx="1.6" stroke="currentColor" stroke-width="1.7" />
              <rect x="3.5" y="13.5" width="7" height="7" rx="1.6" stroke="currentColor" stroke-width="1.7" />
              <rect x="13.5" y="13.5" width="7" height="7" rx="1.6" stroke="currentColor" stroke-width="1.7" />
            </svg>
            <!-- 塔吊 -->
            <svg v-else-if="tab.value === 1" viewBox="0 0 24 24" fill="none">
              <path d="M6 21V5h11M6 5l12 3M17 5l3 1M17 5v4M10 5V3h4v2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
              <path d="M14 11v4M14 15h2.4M7.8 21h4.4M7 9h11" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
            </svg>
            <!-- 升降机 -->
            <svg v-else-if="tab.value === 2" viewBox="0 0 24 24" fill="none">
              <rect x="8" y="3.5" width="8" height="7.5" rx="1.2" stroke="currentColor" stroke-width="1.7" />
              <path d="M12 3.5v7.5M8 14h8v6.5H8zM6 20.5h12M12 11v3M9.5 16.5L12 14l2.5 2.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <!-- 深基坑 -->
            <svg v-else-if="tab.value === 3" viewBox="0 0 24 24" fill="none">
              <path d="M3.5 7h17M5 7l2.5 12h9L19 7M8 10.5l8 6M16 10.5l-8 6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
              <path d="M9 4.5h6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
            </svg>
            <!-- 高支模 -->
            <svg v-else viewBox="0 0 24 24" fill="none">
              <path d="M4 19.5h16M5.5 19.5V6M18.5 19.5V6M5.5 6h13M5.5 10.5h13M5.5 15h13" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
              <path d="M5.5 6l13 13.5M18.5 6L5.5 19.5" stroke="currentColor" stroke-width="1.2" opacity="0.85" />
            </svg>
          </span>
          <span class="rail-label">{{ tab.label }}</span>
          <span v-if="type === tab.value" class="rail-indicator"></span>
        </button>
      </aside>

      <!-- 右侧动态设备总览组件 -->
      <div class="overview-content">
        <component :is="currentComponent" :key="type" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import AllOverview from '@/components/equipment/AllOverview.vue'
import TowerCraneOverview from '@/components/equipment/TowerCraneOverview.vue'
import ElevatorOverview from '@/components/equipment/ElevatorOverview.vue'
import DeepFoundationPitOverview from '@/components/equipment/DeepFoundationPitOverview.vue'
import HighFormworkSupportOverview from '@/components/equipment/HighFormworkSupportOverview.vue'

// 1 塔吊 / 2 升降机 / 3 深基坑 / 4 高支模 / 5 总览
const type = ref(5)
const tabs = [
  { value: 5, key: 'all', label: '总览' },
  { value: 1, key: 'tower', label: '塔吊' },
  { value: 2, key: 'elevator', label: '升降机' },
  { value: 3, key: 'pit', label: '深基坑' },
  { value: 4, key: 'highform', label: '高支模' }
]

const componentMap = {
  1: TowerCraneOverview,
  2: ElevatorOverview,
  3: DeepFoundationPitOverview,
  4: HighFormworkSupportOverview,
  5: AllOverview
}

const currentComponent = computed(() => componentMap[type.value] || AllOverview)

const equipmentSwitch = (val) => {
  type.value = val
}

defineExpose({ type, equipmentSwitch })
</script>

<style scoped>
.equipment-overview-page {
  gap: 16px;
}
.overview-workspace {
  display: grid;
  grid-template-columns: 88px minmax(0, 1fr);
  gap: 14px;
  align-items: start;
}
.type-rail {
  display: flex;
  flex-direction: column;
  gap: 9px;
  padding: 11px 8px;
  background: #fff;
  border: 1px solid #e4edf7;
  border-radius: 14px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
}
.rail-caption {
  padding: 2px 0 3px;
  text-align: center;
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #90a4b9;
}
.rail-btn {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 7px;
  width: 100%;
  height: 76px;
  padding: 8px 4px;
  border: 1px solid #e7f0fa;
  border-radius: 11px;
  background: linear-gradient(180deg, #fbfdff, #f3f8fe);
  color: #4f6d8c;
  cursor: pointer;
  box-shadow: 0 5px 12px -9px rgba(37, 99, 235, 0.5);
  transition: all 0.18s ease;
}
.rail-btn:hover {
  border-color: #bfd8f5;
  color: #1d4ed8;
  transform: translateY(-1px);
}
.rail-btn.active {
  border-color: #1e3a5f;
  background: linear-gradient(160deg, #1b3a5d 0%, #102c4a 65%, #0d2540 100%);
  color: #fff;
  box-shadow: 0 12px 20px -10px rgba(13, 37, 64, 0.7);
  transform: none;
}
.rail-icon {
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
}
.rail-icon svg {
  width: 24px;
  height: 24px;
}
.rail-btn.active .rail-icon {
  color: #7dd3fc;
}
.rail-label {
  font-size: 12px;
  font-weight: 700;
  line-height: 1.2;
  white-space: nowrap;
}
.rail-indicator {
  position: absolute;
  right: 5px;
  top: 50%;
  width: 3px;
  height: 18px;
  border-radius: 3px;
  background: #7dd3fc;
  transform: translateY(-50%);
}
.overview-content {
  min-width: 0;
}

@media (max-width: 860px) {
  .overview-workspace {
    grid-template-columns: minmax(0, 1fr);
  }
  .type-rail {
    flex-direction: row;
    overflow-x: auto;
    padding: 8px;
  }
  .rail-caption {
    display: none;
  }
  .rail-btn {
    flex: 1 0 68px;
    height: 64px;
  }
  .rail-indicator {
    display: none;
  }
}
</style>