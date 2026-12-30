<template>
  <section class="plan-panel">
    <div class="plan-toolbar">
      <div class="plan-title">
        <span class="title-bar"></span>
        <div>
          <h3>项目平面布置图</h3>
          <p>{{ subtitleText }}</p>
        </div>
      </div>
      <div class="plan-counts">
        <span class="count-chip">
          <i class="dot online"></i>在线 {{ onlineCount }}
        </span>
        <span class="count-chip">
          <i class="dot offline"></i>离线 {{ items.length - onlineCount }}
        </span>
      </div>
    </div>

    <div class="plan-stage">
      <!-- 自绘施工总平面底图，避免依赖缺失的位图素材 -->
      <svg class="plan-svg" viewBox="0 0 900 620" preserveAspectRatio="xMidYMid meet" aria-hidden="true">
        <defs>
          <linearGradient id="planBg" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#f4f9ff" />
            <stop offset="55%" stop-color="#eaf3fd" />
            <stop offset="100%" stop-color="#e3effb" />
          </linearGradient>
          <linearGradient id="buildingFill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#e3efff" />
            <stop offset="100%" stop-color="#cfe2fb" />
          </linearGradient>
          <linearGradient id="pitFill" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#fff4ea" />
            <stop offset="100%" stop-color="#ffe6cf" />
          </linearGradient>
          <linearGradient id="yardFill" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#effaf2" />
            <stop offset="100%" stop-color="#dcf2e3" />
          </linearGradient>
          <pattern id="planGrid" width="30" height="30" patternUnits="userSpaceOnUse">
            <path d="M30 0H0V30" fill="none" stroke="#cfe0f2" stroke-width="0.7" opacity="0.55" />
          </pattern>
          <pattern id="hatch" width="10" height="10" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
            <line x1="0" y1="0" x2="0" y2="10" stroke="#e2a777" stroke-width="1.4" opacity="0.55" />
          </pattern>
          <filter id="softShadow" x="-20%" y="-20%" width="140%" height="140%">
            <feDropShadow dx="0" dy="4" stdDeviation="5" flood-color="#4d7cb3" flood-opacity="0.16" />
          </filter>
        </defs>

        <!-- 背景与场地边界 -->
        <rect x="0" y="0" width="900" height="620" fill="url(#planBg)" />
        <rect x="0" y="0" width="900" height="620" fill="url(#planGrid)" />
        <rect x="22" y="22" width="856" height="576" rx="18" fill="#fbfdff" stroke="#a9c9e9" stroke-width="2" filter="url(#softShadow)" />
        <rect x="32" y="32" width="836" height="556" rx="13" fill="none" stroke="#d5e6f7" stroke-width="1.4" stroke-dasharray="7 7" />

        <!-- 施工道路 -->
        <path d="M32 300H868V342H32Z" fill="#dde9f5" />
        <path d="M372 32H414V588H372Z" fill="#dde9f5" />
        <path d="M40 321H860" stroke="#ffffff" stroke-width="2.5" stroke-dasharray="18 14" opacity="0.9" />
        <path d="M393 38V582" stroke="#ffffff" stroke-width="2.5" stroke-dasharray="18 14" opacity="0.9" />
        <text x="780" y="326" fill="#89a4bf" font-size="12" font-weight="600">施工主路</text>

        <!-- 1#楼 -->
        <g>
          <rect x="92" y="72" width="236" height="188" rx="9" fill="url(#buildingFill)" stroke="#7fa9d9" stroke-width="2" />
          <rect x="106" y="86" width="208" height="160" rx="5" fill="none" stroke="#a8c7e9" stroke-width="1.2" stroke-dasharray="5 5" />
          <path d="M145 72V260M198 72V260M251 72V260M92 135H328M92 198H328" stroke="#b5d0ed" stroke-width="1.1" />
          <rect x="118" y="92" width="84" height="28" rx="6" fill="#ffffff" opacity="0.92" />
          <text x="160" y="111" text-anchor="middle" fill="#335a85" font-size="14" font-weight="700">1#楼</text>
          <text x="160" y="244" text-anchor="middle" fill="#6f92b8" font-size="11">主体结构施工区</text>
        </g>

        <!-- 2#楼 -->
        <g>
          <rect x="552" y="66" width="252" height="190" rx="9" fill="url(#buildingFill)" stroke="#7fa9d9" stroke-width="2" />
          <rect x="566" y="80" width="224" height="162" rx="5" fill="none" stroke="#a8c7e9" stroke-width="1.2" stroke-dasharray="5 5" />
          <path d="M605 66V256M660 66V256M715 66V256M552 130H804M552 192H804" stroke="#b5d0ed" stroke-width="1.1" />
          <rect x="586" y="86" width="84" height="28" rx="6" fill="#ffffff" opacity="0.92" />
          <text x="628" y="105" text-anchor="middle" fill="#335a85" font-size="14" font-weight="700">2#楼</text>
          <text x="680" y="240" text-anchor="middle" fill="#6f92b8" font-size="11">主体结构施工区</text>
        </g>

        <!-- 基坑作业区 -->
        <g>
          <rect x="66" y="392" width="278" height="176" rx="12" fill="url(#pitFill)" stroke="#df9f69" stroke-width="2" />
          <rect x="84" y="410" width="242" height="140" rx="8" fill="url(#hatch)" opacity="0.65" />
          <path d="M96 438L312 522M312 438L96 522" stroke="#e3ad7e" stroke-width="1.3" opacity="0.65" />
          <rect x="92" y="400" width="98" height="26" rx="6" fill="#ffffff" opacity="0.92" />
          <text x="141" y="418" text-anchor="middle" fill="#a85a1f" font-size="13" font-weight="700">深基坑作业区</text>
          <text x="205" y="552" text-anchor="middle" fill="#b97a48" font-size="11">支护结构 · 位移监测</text>
        </g>

        <!-- 材料堆场与加工区 -->
        <g>
          <rect x="556" y="392" width="248" height="176" rx="12" fill="url(#yardFill)" stroke="#8fc3a1" stroke-width="2" />
          <path d="M578 430h204M578 470h204M578 510h204" stroke="#bfdec9" stroke-width="1.2" stroke-dasharray="6 5" />
          <rect x="574" y="402" width="126" height="26" rx="6" fill="#ffffff" opacity="0.92" />
          <text x="637" y="420" text-anchor="middle" fill="#2f7d4d" font-size="13" font-weight="700">材料堆场与加工区</text>
          <text x="680" y="550" text-anchor="middle" fill="#5f9975" font-size="11">钢筋加工棚 · 周转材料</text>
        </g>

        <!-- 办公与出入口 -->
        <g>
          <rect x="84" y="542" width="0" height="0" />
          <rect x="616" y="574" width="126" height="18" rx="9" fill="#dceaf8" />
          <text x="679" y="586" text-anchor="middle" fill="#6a8bab" font-size="10">南门出入口</text>
          <text x="406" y="352" fill="#8aa7c4" font-size="10">塔吊作业区</text>
          <g transform="translate(824,74)">
            <circle cx="0" cy="0" r="24" fill="#ffffff" stroke="#c6dcf1" stroke-width="1.5" />
            <path d="M0 -15L6 6L0 2L-6 6Z" fill="#2f6fe0" />
            <text x="0" y="19" text-anchor="middle" fill="#567a9f" font-size="9" font-weight="700">N</text>
          </g>
          <g transform="translate(72,572)">
            <path d="M0 0H100" stroke="#7c9bb9" stroke-width="2" />
            <path d="M0 -4V4M50 -4V4M100 -4V4" stroke="#7c9bb9" stroke-width="2" />
            <text x="50" y="15" text-anchor="middle" fill="#7c9bb9" font-size="9">30m</text>
          </g>
        </g>
      </svg>

      <!-- 设备图标定位 -->
      <el-tooltip
        v-for="item in items"
        :key="item.assetId"
        effect="dark"
        placement="top"
        :show-after="120"
      >
        <template #content>
          <div class="marker-tip">
            <strong>{{ item.assetName }}</strong>
            <span>{{ item.assetCode || '—' }} · {{ typeLabel(item.typeId) }}</span>
            <span>{{ item.status === '1' ? '运行中' : '离线' }} · 点击定位</span>
          </div>
        </template>
        <button
          type="button"
          class="device-marker"
          :class="[markerClass(item), { active: isActive(item), offline: item.status !== '1' }]"
          :style="markerStyle(item)"
          :data-asset-id="item.assetId"
          :data-type-id="item.typeId"
          :aria-label="item.assetName"
          @click="$emit('select', item)"
        >
          <span v-if="item.status === '1'" class="marker-pulse"></span>
          <span class="marker-icon">
            <!-- 塔机 -->
            <svg v-if="Number(item.typeId) === 145" viewBox="0 0 24 24" fill="none">
              <path d="M6 21V5h11M6 5l12 3M17 5l3 1M17 5v4M10 5V3h4v2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
              <path d="M14 11v4M14 15h2.4M7.8 21h4.4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
              <path d="M7 9l11 0" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" />
            </svg>
            <!-- 升降机 -->
            <svg v-else-if="Number(item.typeId) === 115" viewBox="0 0 24 24" fill="none">
              <rect x="8" y="3.5" width="8" height="7.5" rx="1.2" stroke="currentColor" stroke-width="1.7" />
              <path d="M12 3.5v7.5M8 14h8v6.5H8zM6 20.5h12M12 11v3M9.5 16.5L12 14l2.5 2.5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <!-- 高支模 -->
            <svg v-else-if="Number(item.typeId) === 147" viewBox="0 0 24 24" fill="none">
              <path d="M4 19.5h16M5.5 19.5V6M18.5 19.5V6M5.5 6h13M5.5 10.5h13M5.5 15h13" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
              <path d="M5.5 6l13 13.5M18.5 6L5.5 19.5" stroke="currentColor" stroke-width="1.2" opacity="0.85" />
            </svg>
            <!-- 深基坑 -->
            <svg v-else viewBox="0 0 24 24" fill="none">
              <path d="M3.5 7h17M5 7l2.5 12h9L19 7M8 10.5l8 6M16 10.5l-8 6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
              <path d="M9 4.5h6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
            </svg>
          </span>
          <span class="marker-name">{{ item.assetName }}</span>
        </button>
      </el-tooltip>

      <div v-if="items.length === 0" class="plan-empty">
        <span>当前设备类型暂无接入设备</span>
      </div>

      <!-- 图例 -->
      <div class="plan-legend">
        <span class="legend-item"><i class="legend-dot tower"></i>塔机</span>
        <span class="legend-item"><i class="legend-dot elevator"></i>升降机</span>
        <span class="legend-item"><i class="legend-dot highform"></i>高支模</span>
        <span class="legend-item"><i class="legend-dot pit"></i>深基坑</span>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  items: {
    type: Array,
    default: () => []
  },
  selectedId: {
    type: [Number, String],
    default: null
  },
  subtitle: {
    type: String,
    default: ''
  }
})

defineEmits(['select'])

const onlineCount = computed(() => props.items.filter((item) => item.status === '1').length)
const subtitleText = computed(() => props.subtitle || `共接入 ${props.items.length} 台监测设备，点击图标可定位设备`)

function clamp(value, min, max) {
  return Math.max(min, Math.min(max, value))
}

// 兼容两类坐标：-50~50 的相对坐标、900×620 画布下的像素坐标
function parseCoordinate(value) {
  const parts = String(value || '')
    .trim()
    .split(/[, ]+/)
    .map((part) => Number(part))
  let x = Number.isFinite(parts[0]) ? parts[0] : 0
  let y = Number.isFinite(parts[1]) ? parts[1] : 0
  if (Math.abs(x) > 50 || Math.abs(y) > 50) {
    return {
      x: clamp((x / 900) * 100, 8, 92),
      y: clamp((y / 620) * 100, 8, 92)
    }
  }
  return {
    x: ((clamp(x, -50, 50) + 50) / 100) * 80 + 10,
    y: ((clamp(y, -50, 50) + 50) / 100) * 80 + 10
  }
}

function markerStyle(item) {
  const pos = parseCoordinate(item.planeCoordinatePc)
  return {
    left: `${pos.x}%`,
    top: `${pos.y}%`
  }
}

function markerClass(item) {
  const typeId = Number(item.typeId)
  if (typeId === 145) return 'type-tower'
  if (typeId === 115) return 'type-elevator'
  if (typeId === 147) return 'type-highform'
  return 'type-pit'
}

function isActive(item) {
  return props.selectedId !== null && Number(props.selectedId) === Number(item.assetId)
}

function typeLabel(typeId) {
  const map = { 145: '塔机', 115: '升降机', 147: '高支模', 148: '深基坑' }
  return map[Number(typeId)] || '机械设备'
}
</script>

<style scoped>
.plan-panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
  background: #fff;
  border: 1px solid #e4edf7;
  border-radius: 14px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  overflow: hidden;
}

.plan-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 13px 16px;
  border-bottom: 1px solid #edf3f9;
  background: linear-gradient(180deg, #fbfdff, #ffffff);
}
.plan-title {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.title-bar {
  width: 4px;
  height: 28px;
  border-radius: 4px;
  background: linear-gradient(180deg, #38bdf8, #2563eb);
  flex: none;
}
.plan-title h3 {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  color: #17324f;
  line-height: 1.35;
}
.plan-title p {
  margin: 2px 0 0;
  font-size: 11.5px;
  color: #8b9eb2;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.plan-counts {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: none;
}
.count-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 9px;
  border-radius: 999px;
  background: #f2f7fd;
  color: #5e7892;
  font-size: 11.5px;
  font-weight: 600;
}
.count-chip .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.count-chip .dot.online {
  background: #10b981;
}
.count-chip .dot.offline {
  background: #94a3b8;
}

.plan-stage {
  position: relative;
  width: 100%;
  aspect-ratio: 900 / 620;
  min-height: 420px;
  background: #edf5fd;
  overflow: hidden;
}
.plan-svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
}

.device-marker {
  position: absolute;
  z-index: 5;
  width: 42px;
  height: 42px;
  padding: 0;
  border: 2px solid #fff;
  border-radius: 50%;
  transform: translate(-50%, -50%);
  display: grid;
  place-items: center;
  color: #fff;
  cursor: pointer;
  box-shadow: 0 8px 18px -6px rgba(15, 45, 74, 0.55);
  transition: transform 0.18s ease, box-shadow 0.18s ease, filter 0.18s ease;
}
.device-marker:hover,
.device-marker.active {
  transform: translate(-50%, -50%) scale(1.12);
  z-index: 9;
  box-shadow: 0 12px 24px -8px rgba(15, 45, 74, 0.72);
}
.device-marker.active {
  outline: 3px solid rgba(37, 99, 235, 0.22);
}
.device-marker.offline {
  filter: grayscale(0.85);
  opacity: 0.82;
}
.device-marker.type-tower {
  background: linear-gradient(145deg, #3b82f6, #1d4ed8);
}
.device-marker.type-elevator {
  background: linear-gradient(145deg, #14b8a6, #0f766e);
}
.device-marker.type-highform {
  background: linear-gradient(145deg, #f59e0b, #c2620a);
}
.device-marker.type-pit {
  background: linear-gradient(145deg, #8b5cf6, #6d28d9);
}
.marker-icon {
  width: 24px;
  height: 24px;
  display: grid;
  place-items: center;
}
.marker-icon svg {
  width: 23px;
  height: 23px;
}
.marker-pulse {
  position: absolute;
  inset: -6px;
  border-radius: 50%;
  border: 2px solid currentColor;
  opacity: 0.35;
  animation: markerPulse 2.4s ease-out infinite;
  pointer-events: none;
}
.device-marker.type-tower .marker-pulse { color: #2563eb; }
.device-marker.type-elevator .marker-pulse { color: #0d9488; }
.device-marker.type-highform .marker-pulse { color: #d97706; }
.device-marker.type-pit .marker-pulse { color: #7c3aed; }
@keyframes markerPulse {
  0% { transform: scale(0.82); opacity: 0.5; }
  100% { transform: scale(1.45); opacity: 0; }
}
.marker-name {
  position: absolute;
  top: calc(100% + 5px);
  left: 50%;
  transform: translateX(-50%);
  padding: 1px 6px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid #dce8f5;
  color: #29445f;
  font-size: 10.5px;
  font-weight: 700;
  line-height: 16px;
  white-space: nowrap;
  box-shadow: 0 2px 6px rgba(15, 45, 74, 0.12);
  pointer-events: none;
}

.marker-tip {
  display: flex;
  flex-direction: column;
  gap: 2px;
  line-height: 1.45;
  font-size: 12px;
}
.marker-tip strong {
  font-size: 12.5px;
}
.marker-tip span {
  opacity: 0.82;
  font-size: 11px;
}

.plan-empty {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: #90a5bb;
  font-size: 13px;
  background: rgba(244, 249, 255, 0.7);
}

.plan-legend {
  position: absolute;
  left: 14px;
  bottom: 12px;
  z-index: 4;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 10px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid #dce8f5;
  box-shadow: 0 4px 12px rgba(15, 45, 74, 0.1);
  backdrop-filter: blur(4px);
}
.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 10.5px;
  font-weight: 600;
  color: #4f6a85;
  white-space: nowrap;
}
.legend-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}
.legend-dot.tower { background: #2563eb; }
.legend-dot.elevator { background: #0d9488; }
.legend-dot.highform { background: #d97706; }
.legend-dot.pit { background: #7c3aed; }

@media (max-width: 900px) {
  .plan-stage {
    min-height: 360px;
  }
  .marker-name {
    display: none;
  }
}
</style>