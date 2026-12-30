<template>
  <div class="multi-player-container" data-testid="flv-player">
    <div class="player-toolbar">
      <div class="player-toolbar-left">
        <span class="live-dot"></span>
        <span class="toolbar-title">实时视频画面</span>
        <span class="toolbar-sub">HLS 流媒体 · {{ onlineCount }} / {{ cameras.length }} 路在线</span>
      </div>
      <div class="player-toolbar-right">
        <span v-if="cameras.length > PREVIEW_SIZE" class="page-indicator">
          第 {{ pageStart + 1 }}-{{ pageEnd }} 路 / 共 {{ cameras.length }} 路
        </span>
        <button
          v-if="cameras.length > PREVIEW_SIZE"
          type="button"
          class="page-btn"
          data-testid="video-page-prev"
          :disabled="previewPage <= 0"
          @click="changePreviewPage(previewPage - 1)"
        >
          ‹ 上一组
        </button>
        <button
          v-if="cameras.length > PREVIEW_SIZE"
          type="button"
          class="page-btn"
          data-testid="video-page-next"
          :disabled="previewPage >= totalPages - 1"
          @click="changePreviewPage(previewPage + 1)"
        >
          下一组 ›
        </button>
        <span class="live-clock">{{ nowText }}</span>
      </div>
    </div>

    <div v-if="cameras.length" class="player-grid" :class="getGridClass()" data-testid="player-grid">
      <div
        v-for="(camera, index) in visibleCameras"
        :key="camera.id || index"
        class="player-cell"
        :class="{ 'selected-video': fullscreenCameraId !== null && fullscreenCameraId === camera.id }"
        :data-camera-id="camera.id"
        :data-grid-slot="index"
      >
        <div class="player-wrapper">
          <div class="player-header">
            <div class="player-title-wrap">
              <span class="cam-name" :title="camera.assetName">{{ camera.assetName || `摄像头 ${pageStart + index + 1}` }}</span>
              <span class="cam-code">{{ camera.assetCode || camera.wvpOpenUrl || '--' }}</span>
            </div>
            <div class="player-header-right">
              <span class="signal-pill" :class="camera.status === '1' ? 'is-online' : 'is-offline'">
                <i></i>{{ camera.status === '1' ? '在线' : '离线' }}
              </span>
            </div>
          </div>

          <div class="player-container">
            <div class="player-backdrop"></div>
            <video
              :ref="(el) => setVideoRef(el, index)"
              class="video-element"
              muted
              playsinline
              preload="metadata"
              :aria-label="camera.assetName || `摄像头 ${index + 1}`"
            ></video>

            <!-- 未出流时的占位信息 -->
            <div v-if="playStates[index] === 'idle' && !loadingStates[index]" class="player-placeholder">
              <div class="placeholder-icon">
                <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" stroke-width="1.6">
                  <path d="M3 7.5A2.5 2.5 0 0 1 5.5 5h8A2.5 2.5 0 0 1 16 7.5v9a2.5 2.5 0 0 1-2.5 2.5h-8A2.5 2.5 0 0 1 3 16.5v-9Z" />
                  <path d="m16 10 5-3v10l-5-3" />
                </svg>
              </div>
              <span>等待视频流接入</span>
            </div>

            <!-- 加载中 -->
            <div v-if="loadingStates[index]" class="loading-indicator" data-testid="player-loading">
              <span class="spinner-border"></span>
              <span class="loading-copy">
                <strong>视频流加载中...</strong>
                <small>{{ camera.wvpOpenUrl || 'test1' }} · HLS</small>
              </span>
            </div>

            <!-- 离线 -->
            <div v-if="playStates[index] === 'offline'" class="player-state state-offline" data-testid="player-offline">
              <div class="state-icon">
                <svg viewBox="0 0 24 24" width="30" height="30" fill="none" stroke="currentColor" stroke-width="1.7">
                  <path d="M3 7.5A2.5 2.5 0 0 1 5.5 5h8A2.5 2.5 0 0 1 16 7.5v9a2.5 2.5 0 0 1-2.5 2.5h-8A2.5 2.5 0 0 1 3 16.5v-9Z" />
                  <path d="m16 10 5-3v10l-5-3M4 4l16 16" />
                </svg>
              </div>
              <strong>摄像头离线</strong>
              <span>{{ camera.locationName || '现场监控点位' }} · 请检查设备供电与网络</span>
            </div>

            <!-- 视频流异常（真实 HLS 请求失败时降级展示） -->
            <div v-if="playStates[index] === 'error'" class="player-state state-error" data-testid="player-error">
              <div class="state-icon">
                <svg viewBox="0 0 24 24" width="30" height="30" fill="none" stroke="currentColor" stroke-width="1.7">
                  <path d="M12 9v4M12 17h.01M10.3 3.9 2.5 17.4A2 2 0 0 0 4.2 20.4h15.6a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0Z" />
                </svg>
              </div>
              <strong>视频流暂不可用</strong>
              <span>{{ errorMessages[index] || '未获取到监控流，请检查推流码或流媒体服务' }}</span>
              <button type="button" class="retry-btn" data-testid="player-retry" @click.stop="retrySlot(index)">重新连接</button>
            </div>

            <!-- 信号状态标签 -->
            <div class="stream-status">
              <span class="stream-dot" :class="statusClass(index)"></span>
              {{ statusLabel(index) }}
            </div>

            <button
              type="button"
              class="fullscreen-btn"
              :title="`全屏查看 ${camera.assetName || ''}`"
              :aria-label="`全屏查看 ${camera.assetName || ''}`"
              data-testid="player-fullscreen-btn"
              @click.stop="toggleFullscreen(pageStart + index + 1)"
            >
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1">
                <path d="M8 3H5a2 2 0 0 0-2 2v3m18 0V5a2 2 0 0 0-2-2h-3m0 18h3a2 2 0 0 0 2-2v-3M3 16v3a2 2 0 0 0 2 2h3"></path>
              </svg>
            </button>
          </div>
        </div>
      </div>
    </div>

    <div v-else class="player-empty">
      <div class="empty-icon">
        <svg viewBox="0 0 24 24" width="38" height="38" fill="none" stroke="currentColor" stroke-width="1.5">
          <path d="M3 7.5A2.5 2.5 0 0 1 5.5 5h8A2.5 2.5 0 0 1 16 7.5v9a2.5 2.5 0 0 1-2.5 2.5h-8A2.5 2.5 0 0 1 3 16.5v-9Z" />
          <path d="m16 10 5-3v10l-5-3" />
        </svg>
      </div>
      <strong>暂无摄像头设备</strong>
      <span>请在“风险识别设置”中维护摄像头及推流码信息</span>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import Hls from 'hls.js'

const props = defineProps({
  selectedVideo: {
    type: Number,
    default: 1
  },
  cameras: {
    type: Array,
    default: () => []
  }
})

const PREVIEW_SIZE = 4
const HLS_BASE_URL = (import.meta.env.VITE_HLS_BASE_URL || 'http://192.168.69.94:8068/hls').replace(/\/+$/, '')

const videoRefs = ref([])
const loadingStates = ref([])
const playStates = ref([])
const errorMessages = ref([])
const previewPage = ref(0)

const isFullscreen = ref(false)
const fullscreenPlayer = ref(null)
const fullscreenCameraId = ref(null)
const nowText = ref('')

let hlsInstances = []
let retryTimers = []
let clockTimer = null

const totalPages = computed(() => Math.max(1, Math.ceil(props.cameras.length / PREVIEW_SIZE)))
const visibleCameras = computed(() => {
  const start = previewPage.value * PREVIEW_SIZE
  return props.cameras.slice(start, start + PREVIEW_SIZE)
})
const onlineCount = computed(() => props.cameras.filter((item) => String(item.status) === '1').length)
const pageStart = computed(() => previewPage.value * PREVIEW_SIZE)
const pageEnd = computed(() => Math.min(props.cameras.length, pageStart.value + visibleCameras.value.length))

watch(
  () => props.selectedVideo,
  (newVal) => {
    const index = Number(newVal) - 1
    if (index >= 0 && index < props.cameras.length) {
      const targetPage = Math.floor(index / PREVIEW_SIZE)
      if (targetPage !== previewPage.value) previewPage.value = targetPage
    }
  }
)

watch(
  () => props.cameras,
  async () => {
    if (previewPage.value > totalPages.value - 1) previewPage.value = 0
    await bindVisiblePlayers()
  },
  { deep: false }
)

watch(previewPage, async () => {
  await bindVisiblePlayers()
})

function getGridClass() {
  const count = visibleCameras.value.length
  if (count <= 1) return 'grid-1'
  if (count === 2) return 'grid-2'
  if (count === 3) return 'grid-3'
  return 'grid-4'
}

function setVideoRef(el, index) {
  if (el) videoRefs.value[index] = el
}

function getDefaultVideoSource() {
  return 'test1'
}

function buildStreamUrl(camera) {
  const raw = String(camera?.wvpOpenUrl || '').trim() || getDefaultVideoSource()
  if (/^https?:\/\//i.test(raw)) return raw
  return `${HLS_BASE_URL}/${raw.replace(/^\/+|\/+$/g, '')}/index.m3u8`
}

function updateClock() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  nowText.value = `${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

function statusClass(index) {
  if (playStates.value[index] === 'playing') return 'is-playing'
  if (playStates.value[index] === 'error') return 'is-error'
  if (playStates.value[index] === 'offline') return 'is-offline'
  return 'is-loading'
}

function statusLabel(index) {
  if (playStates.value[index] === 'playing') return '实时播放'
  if (playStates.value[index] === 'error') return '信号重连中'
  if (playStates.value[index] === 'offline') return '设备离线'
  if (loadingStates.value[index]) return '加载中'
  return '待接入'
}

function clearRetryTimer(slot) {
  if (retryTimers[slot]) {
    clearTimeout(retryTimers[slot])
    retryTimers[slot] = null
  }
}

function destroySlot(slot) {
  clearRetryTimer(slot)
  if (hlsInstances[slot]) {
    try {
      hlsInstances[slot].destroy()
    } catch (e) {
      // 播放器实例已销毁时忽略
    }
    hlsInstances[slot] = null
  }
  const videoElement = videoRefs.value[slot]
  if (videoElement) {
    videoElement.pause()
    videoElement.removeAttribute('src')
    videoElement.load()
  }
}

function destroyAllPlayers() {
  const total = Math.max(videoRefs.value.length, hlsInstances.length, PREVIEW_SIZE)
  for (let i = 0; i < total; i++) destroySlot(i)
  hlsInstances = []
  retryTimers = []
}

function initVideoEventListeners(videoElement, slot) {
  if (!videoElement) return
  if (videoElement.__bizListeners) {
    Object.entries(videoElement.__bizListeners).forEach(([name, handler]) => {
      videoElement.removeEventListener(name, handler)
    })
  }
  const listeners = {
    waiting: () => {
      if (playStates.value[slot] === 'offline') return
      loadingStates.value[slot] = true
      if (playStates.value[slot] !== 'error') playStates.value[slot] = 'loading'
    },
    playing: () => {
      loadingStates.value[slot] = false
      playStates.value[slot] = 'playing'
    },
    canplay: () => {
      loadingStates.value[slot] = false
      if (playStates.value[slot] === 'loading') playStates.value[slot] = 'ready'
    },
    stalled: () => {
      if (playStates.value[slot] === 'offline' || playStates.value[slot] === 'error') return
      loadingStates.value[slot] = true
    }
  }
  videoElement.__bizListeners = listeners
  Object.entries(listeners).forEach(([name, handler]) => {
    videoElement.addEventListener(name, handler)
  })
}

function initHlsPlayer(videoElement, sourceUrl, slot, camera) {
  if (!videoElement) return
  clearRetryTimer(slot)
  if (hlsInstances[slot]) {
    try {
      hlsInstances[slot].destroy()
    } catch (e) {
      // 忽略销毁异常
    }
    hlsInstances[slot] = null
  }

  loadingStates.value[slot] = false
  errorMessages.value[slot] = ''

  if (String(camera?.status) !== '1') {
    playStates.value[slot] = 'offline'
    return
  }

  playStates.value[slot] = 'loading'
  loadingStates.value[slot] = true

  if (Hls.isSupported()) {
    const hls = new Hls({
      debug: false,
      enableWorker: true,
      lowLatencyMode: true,
      backBufferLength: 90,
      manifestLoadingTimeOut: 3500,
      manifestLoadingMaxRetry: 1,
      levelLoadingTimeOut: 3500,
      levelLoadingMaxRetry: 1,
      fragLoadingTimeOut: 5000,
      fragLoadingMaxRetry: 1
    })
    hlsInstances[slot] = hls
    let mediaRecovered = false

    hls.loadSource(sourceUrl)
    hls.attachMedia(videoElement)

    hls.on(Hls.Events.MANIFEST_PARSED, () => {
      if (hlsInstances[slot] !== hls) return
      videoElement.play().catch(() => {
        // 浏览器禁止自动播放时保持静音预览，等待用户交互
        loadingStates.value[slot] = false
        playStates.value[slot] = playStates.value[slot] === 'error' ? 'error' : 'ready'
      })
    })

    hls.on(Hls.Events.ERROR, (event, data) => {
      if (!data || !data.fatal || hlsInstances[slot] !== hls) return
      if (data.type === Hls.ErrorTypes.NETWORK_ERROR) {
        playStates.value[slot] = 'error'
        loadingStates.value[slot] = false
        errorMessages.value[slot] = `无法连接 ${sourceUrl}，3 秒后自动重试`
        clearRetryTimer(slot)
        retryTimers[slot] = setTimeout(() => {
          if (hlsInstances[slot] !== hls) return
          hls.startLoad()
        }, 3000)
      } else if (data.type === Hls.ErrorTypes.MEDIA_ERROR) {
        if (mediaRecovered) {
          playStates.value[slot] = 'error'
          loadingStates.value[slot] = false
          errorMessages.value[slot] = '媒体解码异常，请点击重新连接'
        } else {
          mediaRecovered = true
          hls.recoverMediaError()
        }
      } else {
        playStates.value[slot] = 'error'
        loadingStates.value[slot] = false
        errorMessages.value[slot] = '播放器发生不可恢复错误'
        hls.destroy()
        hlsInstances[slot] = null
      }
    })
  } else if (videoElement.canPlayType('application/vnd.apple.mpegurl')) {
    // Safari 等原生支持 HLS 的浏览器
    videoElement.src = sourceUrl
    const onCanPlay = () => {
      videoElement.removeEventListener('canplay', onCanPlay)
      videoElement.play().catch(() => {
        loadingStates.value[slot] = false
        playStates.value[slot] = 'ready'
      })
    }
    videoElement.addEventListener('canplay', onCanPlay)
    const onNativeError = () => {
      playStates.value[slot] = 'error'
      loadingStates.value[slot] = false
      errorMessages.value[slot] = '原生 HLS 播放失败，请检查流地址'
    }
    videoElement.addEventListener('error', onNativeError, { once: true })
  } else {
    playStates.value[slot] = 'error'
    loadingStates.value[slot] = false
    errorMessages.value[slot] = '当前浏览器不支持 HLS 播放'
  }
}

async function bindVisiblePlayers() {
  destroyAllPlayers()
  await nextTick()
  const cameras = visibleCameras.value
  const count = cameras.length
  loadingStates.value = Array(count).fill(false)
  playStates.value = Array(count).fill('idle')
  errorMessages.value = Array(count).fill('')
  hlsInstances = Array(count).fill(null)
  retryTimers = Array(count).fill(null)

  cameras.forEach((camera, index) => {
    const videoElement = videoRefs.value[index]
    if (!videoElement) return
    const sourceUrl = buildStreamUrl(camera)
    initHlsPlayer(videoElement, sourceUrl, index, camera)
    initVideoEventListeners(videoElement, index)
  })
}

function retrySlot(slot) {
  const camera = visibleCameras.value[slot]
  const videoElement = videoRefs.value[slot]
  if (!camera || !videoElement) return
  clearRetryTimer(slot)
  initHlsPlayer(videoElement, buildStreamUrl(camera), slot, camera)
  initVideoEventListeners(videoElement, slot)
}

function changePreviewPage(page) {
  if (page < 0 || page > totalPages.value - 1 || page === previewPage.value) return
  previewPage.value = page
}

function exitFullscreen() {
  if (document.exitFullscreen) {
    document.exitFullscreen().catch(() => {})
  } else if (document.webkitExitFullscreen) {
    document.webkitExitFullscreen()
  } else if (document.msExitFullscreen) {
    document.msExitFullscreen()
  }
  isFullscreen.value = false
  fullscreenPlayer.value = null
  fullscreenCameraId.value = null
}

async function toggleFullscreen(playerId) {
  const globalIndex = Number(playerId) - 1
  if (globalIndex < 0 || globalIndex >= props.cameras.length) return

  if (isFullscreen.value) {
    exitFullscreen()
    return
  }

  const targetPage = Math.floor(globalIndex / PREVIEW_SIZE)
  if (targetPage !== previewPage.value) {
    previewPage.value = targetPage
    await nextTick()
    await nextTick()
  }

  const slot = globalIndex % PREVIEW_SIZE
  const videoElement = videoRefs.value[slot]
  if (!videoElement) return

  if (videoElement.requestFullscreen) {
    videoElement.requestFullscreen().catch(() => {})
  } else if (videoElement.webkitRequestFullscreen) {
    videoElement.webkitRequestFullscreen()
  } else if (videoElement.msRequestFullscreen) {
    videoElement.msRequestFullscreen()
  }
  isFullscreen.value = true
  fullscreenPlayer.value = Number(playerId)
  fullscreenCameraId.value = props.cameras[globalIndex]?.id ?? null
}

function handleFullscreenChange() {
  if (!document.fullscreenElement && !document.webkitFullscreenElement && !document.msFullscreenElement) {
    isFullscreen.value = false
    fullscreenPlayer.value = null
    fullscreenCameraId.value = null
  }
}

defineExpose({
  toggleFullscreen
})

onMounted(async () => {
  updateClock()
  clockTimer = setInterval(updateClock, 1000)
  document.addEventListener('fullscreenchange', handleFullscreenChange)
  document.addEventListener('webkitfullscreenchange', handleFullscreenChange)
  document.addEventListener('msfullscreenchange', handleFullscreenChange)
  await bindVisiblePlayers()
})

onUnmounted(() => {
  if (clockTimer) clearInterval(clockTimer)
  document.removeEventListener('fullscreenchange', handleFullscreenChange)
  document.removeEventListener('webkitfullscreenchange', handleFullscreenChange)
  document.removeEventListener('msfullscreenchange', handleFullscreenChange)
  destroyAllPlayers()
})
</script>

<style scoped>
.multi-player-container {
  width: 100%;
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.player-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  padding: 0 2px;
}
.player-toolbar-left,
.player-toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}
.live-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 4px rgba(34, 197, 94, 0.16);
}
.toolbar-title {
  color: #17324f;
  font-size: 14px;
  font-weight: 700;
}
.toolbar-sub {
  color: #8195aa;
  font-size: 12px;
}
.live-clock {
  padding: 4px 9px;
  border-radius: 7px;
  background: #edf4fd;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.page-indicator {
  color: #6b829a;
  font-size: 12px;
}
.page-btn {
  padding: 4px 10px;
  border: 1px solid #d8e4f2;
  border-radius: 7px;
  background: #fff;
  color: #35516d;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.page-btn:hover:not(:disabled) {
  border-color: #9fc1f7;
  background: #f1f7ff;
  color: #1d4ed8;
}
.page-btn:disabled {
  opacity: 0.42;
  cursor: not-allowed;
}

.player-grid {
  display: grid;
  gap: 14px;
  flex: 1;
  min-height: 0;
}
.player-grid.grid-1 {
  grid-template-rows: 1fr;
  grid-template-columns: 1fr;
}
.player-grid.grid-2 {
  grid-template-rows: 1fr;
  grid-template-columns: 1fr 1fr;
}
.player-grid.grid-3,
.player-grid.grid-4 {
  grid-template-rows: 1fr 1fr;
  grid-template-columns: 1fr 1fr;
}

.player-cell {
  position: relative;
  min-width: 0;
  min-height: 0;
  border: 2px solid transparent;
  border-radius: 12px;
  overflow: hidden;
  background: #101b2d;
  box-shadow: 0 8px 22px rgba(15, 35, 65, 0.12);
  transition: border-color 0.25s ease, box-shadow 0.25s ease;
}
.player-cell.selected-video {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.22);
}
.player-wrapper {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.player-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 12px;
  background: linear-gradient(90deg, #1e3a5f 0%, #17304f 100%);
  color: #fff;
}
.player-title-wrap {
  min-width: 0;
  display: flex;
  align-items: baseline;
  gap: 8px;
}
.cam-name {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  font-weight: 700;
}
.cam-code {
  flex-shrink: 0;
  color: #9fc4f5;
  font-size: 11px;
  font-family: Consolas, monospace;
}
.player-header-right {
  flex-shrink: 0;
}
.signal-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}
.signal-pill i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.signal-pill.is-online {
  color: #86efac;
  background: rgba(22, 163, 74, 0.22);
}
.signal-pill.is-offline {
  color: #fca5a5;
  background: rgba(220, 38, 38, 0.22);
}
.player-container {
  position: relative;
  flex: 1;
  min-height: 0;
  background: #060b14;
  overflow: hidden;
}
.player-backdrop {
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(circle at 50% 42%, rgba(37, 99, 235, 0.13), transparent 54%),
    linear-gradient(rgba(96, 132, 176, 0.07) 1px, transparent 1px),
    linear-gradient(90deg, rgba(96, 132, 176, 0.07) 1px, transparent 1px);
  background-size: 100% 100%, 28px 28px, 28px 28px;
  pointer-events: none;
}
.video-element {
  position: relative;
  z-index: 1;
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  background: transparent;
}
.player-placeholder {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #627d9d;
  font-size: 12px;
  pointer-events: none;
}
.placeholder-icon {
  opacity: 0.72;
}
.loading-indicator {
  position: absolute;
  z-index: 4;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 14px;
  border: 1px solid rgba(147, 197, 253, 0.25);
  border-radius: 10px;
  background: rgba(8, 17, 32, 0.82);
  color: #e5effb;
  backdrop-filter: blur(6px);
}
.spinner-border {
  width: 17px;
  height: 17px;
  border: 2px solid rgba(147, 197, 253, 0.25);
  border-top-color: #60a5fa;
  border-radius: 50%;
  animation: biz-spin 0.8s linear infinite;
}
@keyframes biz-spin {
  to { transform: rotate(360deg); }
}
.loading-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  line-height: 1.25;
}
.loading-copy strong {
  font-size: 12.5px;
  font-weight: 700;
}
.loading-copy small {
  color: #8fa9c7;
  font-size: 10.5px;
  font-family: Consolas, monospace;
}
.player-state {
  position: absolute;
  z-index: 4;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 7px;
  padding: 14px;
  text-align: center;
  color: #dbe8f8;
  background: rgba(6, 13, 25, 0.76);
  backdrop-filter: blur(2px);
}
.player-state strong {
  font-size: 13.5px;
  font-weight: 700;
}
.player-state span {
  max-width: 92%;
  color: #94acc7;
  font-size: 11.5px;
  line-height: 1.55;
  word-break: break-all;
}
.state-icon {
  display: grid;
  place-items: center;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  margin-bottom: 2px;
}
.state-offline .state-icon {
  color: #94a3b8;
  background: rgba(100, 116, 139, 0.2);
}
.state-error .state-icon {
  color: #fbbf24;
  background: rgba(245, 158, 11, 0.16);
}
.retry-btn {
  margin-top: 4px;
  padding: 5px 13px;
  border: 1px solid rgba(96, 165, 250, 0.5);
  border-radius: 7px;
  background: rgba(37, 99, 235, 0.28);
  color: #bfdbfe;
  font-size: 11.5px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.retry-btn:hover {
  background: rgba(37, 99, 235, 0.5);
  color: #fff;
}
.stream-status {
  position: absolute;
  left: 9px;
  bottom: 8px;
  z-index: 5;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 8px;
  border-radius: 6px;
  background: rgba(3, 10, 22, 0.68);
  color: #b8cce4;
  font-size: 10.5px;
  backdrop-filter: blur(4px);
}
.stream-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.stream-dot.is-playing { color: #22c55e; }
.stream-dot.is-error { color: #f59e0b; }
.stream-dot.is-offline { color: #ef4444; }
.stream-dot.is-loading { color: #60a5fa; }
.fullscreen-btn {
  position: absolute;
  top: 9px;
  right: 9px;
  z-index: 6;
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  padding: 0;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 8px;
  background: rgba(3, 10, 22, 0.62);
  color: #f1f7ff;
  cursor: pointer;
  transition: background-color 0.2s ease, transform 0.2s ease;
}
.fullscreen-btn:hover {
  background: rgba(37, 99, 235, 0.85);
  transform: translateY(-1px);
}
.fullscreen-btn svg {
  display: block;
}
.player-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 1px dashed #cddcec;
  border-radius: 12px;
  background: #f8fbff;
  color: #7b91a8;
}
.player-empty strong {
  color: #35516d;
  font-size: 14px;
}
.player-empty span {
  font-size: 12px;
}
.empty-icon {
  color: #a9bdd3;
}

@media (max-width: 1180px) {
  .player-grid.grid-2,
  .player-grid.grid-3,
  .player-grid.grid-4 {
    grid-template-columns: 1fr;
    grid-template-rows: repeat(auto-fit, minmax(230px, 1fr));
  }
}
@media (max-width: 768px) {
  .player-grid {
    gap: 10px;
  }
  .page-indicator,
  .toolbar-sub {
    display: none;
  }
}
</style>