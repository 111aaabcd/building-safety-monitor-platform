<template>
  <div class="biz-page surveillance-page">
    <div class="biz-head">
      <div>
        <h1>现场监控</h1>
        <p>施工场地多路摄像头实时视频巡查，支持动态分屏预览与单路全屏查看</p>
      </div>
      <div class="biz-head-actions">
        <span class="overview-chip">
          <i class="chip-dot online"></i>在线 {{ onlineCount }} 路
        </span>
        <span class="overview-chip">
          <i class="chip-dot offline"></i>离线 {{ offlineCount }} 路
        </span>
        <button type="button" class="biz-btn biz-btn-soft" :disabled="loading" @click="loadData">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M20 11a8 8 0 1 0-2.3 6.3M20 5v6h-6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          {{ loading ? '刷新中...' : '刷新设备' }}
        </button>
      </div>
    </div>

    <div class="surveillance-layout">
      <!-- 左侧摄像头列表 -->
      <aside class="biz-card camera-panel">
        <div class="camera-panel-head">
          <div>
            <h2>摄像头列表</h2>
            <span>共 {{ cameras.length }} 个监控点位</span>
          </div>
          <span class="panel-badge">{{ onlineCount }} 在线</span>
        </div>

        <div class="camera-search">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <circle cx="11" cy="11" r="6.5" />
            <path d="m16 16 4 4" stroke-linecap="round" />
          </svg>
          <input v-model.trim="keyword" type="text" placeholder="搜索摄像头名称 / 编号 / 位置" aria-label="搜索摄像头" />
        </div>

        <div v-loading="loading" class="camera-list">
          <template v-if="filteredCameras.length">
            <button
              v-for="camera in filteredCameras"
              :key="camera.id"
              type="button"
              class="camera-item"
              :class="{ active: selectedCameraId === camera.id, offline: String(camera.status) !== '1' }"
              :data-testid="`camera-item-${camera.id}`"
              @click="selectCamera(camera.id)"
            >
              <div class="camera-item-top">
                <span class="camera-item-name">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                    <path d="M3 7.5A2.5 2.5 0 0 1 5.5 5h8A2.5 2.5 0 0 1 16 7.5v9a2.5 2.5 0 0 1-2.5 2.5h-8A2.5 2.5 0 0 1 3 16.5v-9Z" />
                    <path d="m16 10 5-3v10l-5-3" stroke-linejoin="round" />
                  </svg>
                  <span>{{ camera.assetName }}</span>
                </span>
                <span class="status-pill" :class="String(camera.status) === '1' ? 'is-online' : 'is-offline'">
                  <i></i>{{ String(camera.status) === '1' ? '在线' : '离线' }}
                </span>
              </div>
              <div class="camera-item-meta">
                <span class="meta-location">{{ camera.locationName || '未配置位置' }}</span>
                <span class="meta-code">{{ camera.assetCode }}</span>
              </div>
              <div class="camera-item-foot">
                <span class="stream-code">推流码：{{ camera.wvpOpenUrl || 'test1' }}</span>
                <span class="fullscreen-link">全屏查看 ›</span>
              </div>
            </button>
          </template>
          <div v-else-if="!loading" class="camera-empty">
            <span>没有匹配的摄像头</span>
            <button v-if="keyword" type="button" class="biz-btn-link" @click="keyword = ''">清空搜索</button>
          </div>
        </div>

        <div class="camera-panel-foot">
          <div class="stream-tip">
            <span class="tip-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
                <circle cx="12" cy="12" r="8.5" />
                <path d="M12 11v5M12 7.8h.01" stroke-linecap="round" />
              </svg>
            </span>
            <p>点击左侧任意摄像头可切换并全屏播放；视频流基于 HLS（.m3u8）通过 nginx 推拉流服务分发。</p>
          </div>
        </div>
      </aside>

      <!-- 右侧视频播放区域 -->
      <section class="biz-card player-panel">
        <FlvLivePlayer
          ref="flvPlayerRef"
          :selectedVideo="selectedVideoIndex"
          :cameras="cameras"
        />
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import FlvLivePlayer from '@/components/FlvLivePlayer.vue'
import { selectVideoData } from '@/api/video'

const loading = ref(false)
const cameras = ref([])
const keyword = ref('')
const selectedCameraId = ref(0)
const selectedVideoIndex = ref(1)
const flvPlayerRef = ref(null)

const onlineCount = computed(() => cameras.value.filter((item) => String(item.status) === '1').length)
const offlineCount = computed(() => cameras.value.filter((item) => String(item.status) !== '1').length)

const filteredCameras = computed(() => {
  const kw = keyword.value.toLowerCase()
  if (!kw) return cameras.value
  return cameras.value.filter((item) => {
    return [item.assetName, item.assetCode, item.locationName, item.wvpOpenUrl]
      .some((field) => String(field || '').toLowerCase().includes(kw))
  })
})

async function loadData() {
  loading.value = true
  try {
    const data = await selectVideoData()
    const records = Array.isArray(data?.records) ? data.records : Array.isArray(data) ? data : []
    cameras.value = records
    if (!records.some((item) => item.id === selectedCameraId.value)) {
      selectedCameraId.value = records[0]?.id ?? 0
      selectedVideoIndex.value = 1
    }
  } catch (error) {
    cameras.value = []
  } finally {
    loading.value = false
  }
}

async function selectCamera(cameraId) {
  selectedCameraId.value = cameraId
  const cameraIndex = cameras.value.findIndex((camera) => camera.id === cameraId)
  if (cameraIndex === -1) return
  selectedVideoIndex.value = cameraIndex + 1
  if (flvPlayerRef.value) {
    await flvPlayerRef.value.toggleFullscreen(cameraIndex + 1)
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.surveillance-page {
  height: calc(100vh - 96px);
  min-height: 640px;
}
.overview-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 11px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #e1ebf6;
  color: #4b6580;
  font-size: 12.5px;
  font-weight: 600;
}
.chip-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}
.chip-dot.online { background: #16a34a; }
.chip-dot.offline { background: #dc2626; }

.surveillance-layout {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 14px;
}
.camera-panel {
  width: 304px;
  flex-shrink: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.camera-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 15px 16px 11px;
  border-bottom: 1px solid #edf3fa;
}
.camera-panel-head h2 {
  margin: 0;
  color: #17324f;
  font-size: 15px;
  font-weight: 800;
  letter-spacing: 0.3px;
}
.camera-panel-head span:not(.panel-badge) {
  display: block;
  margin-top: 4px;
  color: #8a9eb2;
  font-size: 11.5px;
}
.panel-badge {
  padding: 3px 9px;
  border-radius: 999px;
  background: #eaf9f0;
  color: #0f8a5f;
  font-size: 11px;
  font-weight: 700;
  white-space: nowrap;
}
.camera-search {
  position: relative;
  margin: 12px 14px 10px;
  flex-shrink: 0;
}
.camera-search svg {
  position: absolute;
  top: 50%;
  left: 10px;
  width: 15px;
  height: 15px;
  color: #95a9be;
  transform: translateY(-50%);
}
.camera-search input {
  width: 100%;
  height: 34px;
  padding: 0 11px 0 32px;
  border: 1px solid #d9e5f2;
  border-radius: 8px;
  background: #f8fbff;
  color: #29445f;
  font-size: 12.5px;
  outline: none;
  transition: border-color 0.16s, box-shadow 0.16s, background 0.16s;
}
.camera-search input:focus {
  border-color: #60a5fa;
  background: #fff;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.11);
}
.camera-search input::placeholder {
  color: #a3b4c6;
}
.camera-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 10px 10px;
}
.camera-item {
  width: 100%;
  display: block;
  margin-bottom: 8px;
  padding: 10px 11px;
  border: 1px solid #e6eef8;
  border-radius: 10px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.18s, background 0.18s, box-shadow 0.18s, transform 0.18s;
}
.camera-item:hover {
  border-color: #b9d4f8;
  background: #f8fbff;
  box-shadow: 0 8px 18px -14px rgba(37, 99, 235, 0.55);
  transform: translateY(-1px);
}
.camera-item.active {
  border-color: #6ea8f8;
  background: #f0f7ff;
  box-shadow: inset 3px 0 0 #2563eb;
}
.camera-item.offline {
  background: #fcfdfe;
}
.camera-item-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}
.camera-item-name {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #1b3652;
  font-size: 13px;
  font-weight: 700;
  line-height: 1.45;
}
.camera-item-name svg {
  width: 15px;
  height: 15px;
  flex-shrink: 0;
  color: #4b7bb8;
}
.camera-item-name span {
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.status-pill {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 7px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 700;
  white-space: nowrap;
}
.status-pill i {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: currentColor;
}
.status-pill.is-online {
  color: #0f8a5f;
  background: #e4f8ee;
}
.status-pill.is-offline {
  color: #dc2626;
  background: #feecec;
}
.camera-item-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 5px;
  padding-left: 21px;
  color: #7f94aa;
  font-size: 11.5px;
}
.meta-location {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.meta-code {
  flex-shrink: 0;
  color: #5b7692;
  font-family: Consolas, monospace;
  font-size: 11px;
}
.camera-item-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 6px;
  padding-left: 21px;
}
.stream-code {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #90a3b7;
  font-family: Consolas, monospace;
  font-size: 10.5px;
}
.fullscreen-link {
  flex-shrink: 0;
  color: #2563eb;
  font-size: 11px;
  font-weight: 600;
}
.camera-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 40px 12px;
  color: #8fa3b8;
  font-size: 12.5px;
}
.camera-panel-foot {
  flex-shrink: 0;
  padding: 11px 13px;
  border-top: 1px solid #edf3fa;
  background: #f9fcff;
}
.stream-tip {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}
.tip-icon {
  flex-shrink: 0;
  color: #5b8ee0;
}
.tip-icon svg {
  width: 16px;
  height: 16px;
  display: block;
}
.stream-tip p {
  margin: 0;
  color: #7f95ab;
  font-size: 11px;
  line-height: 1.65;
}
.player-panel {
  flex: 1;
  min-width: 0;
  min-height: 0;
  padding: 14px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

@media (max-width: 1024px) {
  .surveillance-page {
    height: auto;
  }
  .surveillance-layout {
    flex-direction: column;
  }
  .camera-panel {
    width: 100%;
    max-height: 310px;
  }
  .player-panel {
    height: 640px;
  }
}
</style>