<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>风险识别设置</h1>
        <p>维护监控设备推流码、AI 识别类别与启停状态，配置结果同步应用于现场监控与 AI 风险识别</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag blue plain">AI 识别配置</span>
        <button type="button" class="biz-btn biz-btn-soft" :disabled="loading" @click="loadVideoDevices">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M20 11a8 8 0 1 0-2.3 6.3M20 5v6h-6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          {{ loading ? '刷新中...' : '刷新列表' }}
        </button>
      </div>
    </div>

    <!-- 筛选条件 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field" style="width: 220px">
          <label>设备名称</label>
          <input
            v-model.trim="filters.assetName"
            type="text"
            placeholder="请输入设备名称"
            class="biz-input"
            data-testid="video-filter-name"
            @keyup.enter="searchDevices"
          />
        </div>
        <div class="biz-field" style="width: 200px">
          <label>设备编号</label>
          <input
            v-model.trim="filters.assetCode"
            type="text"
            placeholder="请输入设备编号，如 C-001"
            class="biz-input"
            data-testid="video-filter-code"
            @keyup.enter="searchDevices"
          />
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" data-testid="video-search-btn" @click="searchDevices">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="video-reset-btn" @click="resetFilters">重置</button>
        </div>
      </div>
    </section>

    <!-- 设备表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          监控设备列表
          <small>按设备编号升序排列</small>
        </div>
        <div class="biz-table-meta">
          共 <strong>{{ pagination.total }}</strong> 台设备 · 本页在线 <strong class="online-num">{{ pageOnlineCount }}</strong> 台
        </div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table striped video-table" data-testid="video-table">
          <thead>
            <tr>
              <th style="width: 62px">序号</th>
              <th>设备名称</th>
              <th style="width: 112px">设备编号</th>
              <th style="width: 152px">推流码</th>
              <th style="width: 268px">AI识别类别</th>
              <th style="width: 104px">设备状态</th>
              <th style="width: 82px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && devices.length === 0">
              <td colspan="7">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>暂无监控设备，请调整筛选条件后重试</div>
                </div>
              </td>
            </tr>
            <tr
              v-for="(device, index) in devices"
              :key="device.id"
              :data-testid="`video-row-${device.id}`"
            >
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td>
                <div class="device-cell">
                  <span class="device-name" :title="device.assetName">{{ device.assetName || '--' }}</span>
                  <span class="device-location">{{ device.locationName || '未配置安装位置' }}</span>
                </div>
              </td>
              <td class="mono-cell">{{ device.assetCode || '--' }}</td>
              <td>
                <span class="stream-code" :title="device.wvpOpenUrl">{{ device.wvpOpenUrl || '--' }}</span>
              </td>
              <td>
                <div class="ai-tags">
                  <span v-if="!parseAiTypes(device.aiMonitorType).length" class="muted">未配置</span>
                  <span
                    v-for="type in parseAiTypes(device.aiMonitorType)"
                    :key="type"
                    class="ai-tag"
                  >{{ getAiCategoryLabel(type) }}</span>
                </div>
              </td>
              <td>
                <span class="state-pill" :class="String(device.status) === '1' ? 'online' : 'offline'">
                  <i class="state-dot"></i>{{ String(device.status) === '1' ? '在线' : '离线' }}
                </span>
              </td>
              <td>
                <button
                  type="button"
                  class="biz-btn-link edit-link"
                  :data-testid="`video-edit-${device.id}`"
                  @click="editDevice(device)"
                >
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                    <path d="M4 20h4l10.5-10.5a2.1 2.1 0 0 0-3-3L5 17v3Z" stroke-linejoin="round" />
                    <path d="m13.5 7.5 3 3" stroke-linecap="round" />
                  </svg>
                  修改
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <DataPager
        :current-page="pagination.currentPage"
        :page-size="pagination.pageSize"
        :total="pagination.total"
        :total-pages="pagination.totalPages"
        @change="goToPage"
      />
    </section>

    <!-- 设备编辑弹窗 -->
    <el-dialog
      v-model="showEditDialog"
      class="biz-dialog"
      width="760px"
      :close-on-click-modal="false"
      append-to-body
      @closed="resetEditState"
    >
      <template #header>
        <div>
          <div class="biz-dialog-title">修改设备信息</div>
          <p class="biz-dialog-sub">推流码需与流媒体服务保持一致，AI 识别类别决定该摄像头参与风险识别的场景</p>
        </div>
      </template>

      <div v-if="editForm.locationName" class="device-context">
        <span class="context-label">安装位置</span>
        <span class="context-value">{{ editForm.locationName }}</span>
        <span class="context-divider"></span>
        <span class="context-label">设备编号</span>
        <span class="context-value mono">{{ editForm.assetCode || '--' }}</span>
      </div>

      <div class="edit-grid" data-testid="video-edit-form">
        <!-- 左列 -->
        <div class="edit-col">
          <div class="biz-form-item">
            <label>设备名称</label>
            <input :value="editForm.assetName" type="text" class="biz-input" disabled />
          </div>
          <div class="biz-form-item">
            <label>设备编码</label>
            <input :value="editForm.assetCode" type="text" class="biz-input" disabled />
          </div>
          <div class="biz-form-item">
            <label><span class="req">*</span>推流码</label>
            <input
              v-model.trim="editForm.wvpOpenUrl"
              type="text"
              placeholder="请输入推流码，如 tower-01"
              class="biz-input"
              maxlength="40"
              data-testid="video-edit-stream"
            />
            <p class="field-hint">对应播放地址：/hls/{{ editForm.wvpOpenUrl || 'test1' }}/index.m3u8</p>
            <p v-if="editErrors.wvpOpenUrl" class="biz-inline-error" data-testid="video-error-stream">{{ editErrors.wvpOpenUrl }}</p>
          </div>
        </div>

        <!-- 右列 -->
        <div class="edit-col">
          <div class="biz-form-item">
            <label><span class="req">*</span>AI识别类别</label>
            <select
              v-model="categoryPicker"
              class="biz-select"
              data-testid="video-edit-category-select"
              @change="addAiCategory"
            >
              <option value="">请选择 AI 识别类别</option>
              <option
                v-for="category in availableAiCategories"
                :key="category.value"
                :value="category.value"
              >
                {{ category.label }}
              </option>
            </select>
            <div class="category-box" data-testid="video-edit-categories">
              <span v-if="!editForm.aiCategories.length" class="category-placeholder">暂未选择识别类别</span>
              <span
                v-for="(category, index) in editForm.aiCategories"
                :key="category"
                class="category-chip"
                data-testid="video-category-chip"
              >
                {{ getAiCategoryLabel(category) }}
                <button
                  type="button"
                  class="chip-remove"
                  :aria-label="`移除 ${getAiCategoryLabel(category)}`"
                  :data-testid="`video-category-remove-${index}`"
                  @click="removeAiCategory(index)"
                >×</button>
              </span>
            </div>
            <p v-if="editErrors.aiMonitorType" class="biz-inline-error" data-testid="video-error-category">{{ editErrors.aiMonitorType }}</p>
          </div>

          <div class="biz-form-item">
            <label>设备状态</label>
            <div class="radio-row">
              <label class="radio-item">
                <input v-model="editForm.status" type="radio" value="1" name="camera-status" />
                <span>在线</span>
              </label>
              <label class="radio-item">
                <input v-model="editForm.status" type="radio" value="0" name="camera-status" />
                <span>离线</span>
              </label>
            </div>
          </div>

          <div class="biz-form-item">
            <label>启用AI识别</label>
            <div class="radio-row">
              <label class="radio-item">
                <input v-model="editForm.isEnable" type="radio" value="1" name="camera-enable" />
                <span>启用</span>
              </label>
              <label class="radio-item">
                <input v-model="editForm.isEnable" type="radio" value="0" name="camera-enable" />
                <span>禁用</span>
              </label>
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <div class="biz-dialog-footer">
          <button type="button" class="biz-btn biz-btn-ghost" data-testid="video-edit-cancel" @click="showEditDialog = false">取消</button>
          <button
            type="button"
            class="biz-btn biz-btn-primary"
            :disabled="saving"
            data-testid="video-edit-save"
            @click="saveDevice"
          >
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import DataPager from '@/components/DataPager.vue'
import { selectVideoData, updVideoData } from '@/api/video'

const aiCategoryOptions = [
  { value: 1, label: '未戴安全帽' },
  { value: 2, label: '未穿安全衣' },
  { value: 3, label: '工作现场抽烟' },
  { value: 4, label: '夜间施工' },
  { value: 5, label: '工作现场明烟' },
  { value: 6, label: '工作现场明火' }
]

function createEmptyFilters() {
  return { assetName: '', assetCode: '' }
}

function createEmptyEditForm() {
  return {
    id: '',
    assetId: '',
    assetName: '',
    assetCode: '',
    locationName: '',
    wvpOpenUrl: '',
    aiMonitorType: '',
    aiCategories: [],
    status: '1',
    isEnable: '1'
  }
}

const filters = ref(createEmptyFilters())
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0
})
const devices = ref([])
const loading = ref(false)
const saving = ref(false)
let requestSeq = 0

const showEditDialog = ref(false)
const editForm = ref(createEmptyEditForm())
const editErrors = reactive({ wvpOpenUrl: '', aiMonitorType: '' })
const categoryPicker = ref('')

const pageOnlineCount = computed(() => devices.value.filter((item) => String(item.status) === '1').length)
const availableAiCategories = computed(() => {
  return aiCategoryOptions.filter((item) => !editForm.value.aiCategories.includes(item.value))
})

function parseAiTypes(value) {
  if (value === null || value === undefined || value === '') return []
  return String(value)
    .split(',')
    .map((item) => parseInt(item.trim(), 10))
    .filter((item) => !Number.isNaN(item))
}

function getAiCategoryLabel(value) {
  const target = Number(value)
  const category = aiCategoryOptions.find((item) => item.value === target)
  return category ? category.label : ''
}

function getAiMonitorTypeLabels(aiMonitorType) {
  return parseAiTypes(aiMonitorType)
    .map((type) => getAiCategoryLabel(type))
    .filter(Boolean)
    .join('、')
}

function clearEditErrors() {
  editErrors.wvpOpenUrl = ''
  editErrors.aiMonitorType = ''
}

watch(
  () => [editForm.value.wvpOpenUrl, editForm.value.aiCategories.length],
  () => {
    if (editErrors.wvpOpenUrl || editErrors.aiMonitorType) clearEditErrors()
  }
)

async function loadVideoDevices() {
  const seq = ++requestSeq
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize
    }
    if (filters.value.assetName) requestData.assetName = filters.value.assetName
    if (filters.value.assetCode) requestData.assetCode = filters.value.assetCode

    const response = await selectVideoData(requestData)
    if (seq !== requestSeq) return

    let records = []
    let total = 0
    if (response && Array.isArray(response.records)) {
      records = response.records
      total = Number(response.total) || 0
    } else if (Array.isArray(response)) {
      records = response
      total = response.length
    }
    devices.value = records.map((item) => ({ ...item, selected: false }))
    pagination.total = total
    pagination.totalPages = Math.ceil(total / pagination.pageSize)
    if (pagination.currentPage > pagination.totalPages && pagination.totalPages > 0) {
      pagination.currentPage = pagination.totalPages
      await loadVideoDevices()
    }
  } catch (error) {
    if (seq === requestSeq) {
      devices.value = []
      pagination.total = 0
      pagination.totalPages = 0
    }
  } finally {
    if (seq === requestSeq) loading.value = false
  }
}

function searchDevices() {
  pagination.currentPage = 1
  loadVideoDevices()
}

function resetFilters() {
  filters.value = createEmptyFilters()
  pagination.currentPage = 1
  loadVideoDevices()
}

function goToPage(page) {
  if (page < 1 || page > pagination.totalPages) return
  pagination.currentPage = page
  loadVideoDevices()
}

function editDevice(device) {
  clearEditErrors()
  categoryPicker.value = ''
  editForm.value = {
    id: device.id || '',
    assetId: device.assetId || '',
    assetName: device.assetName || '',
    assetCode: device.assetCode || '',
    locationName: device.locationName || '',
    wvpOpenUrl: device.wvpOpenUrl || '',
    aiMonitorType: device.aiMonitorType ? String(device.aiMonitorType) : '',
    aiCategories: parseAiTypes(device.aiMonitorType),
    status: String(device.status ?? '0'),
    isEnable: String(device.isEnable ?? '0')
  }
  showEditDialog.value = true
}

function addAiCategory() {
  if (categoryPicker.value === '') return
  const value = Number(categoryPicker.value)
  if (!Number.isNaN(value) && !editForm.value.aiCategories.includes(value)) {
    editForm.value.aiCategories.push(value)
  }
  categoryPicker.value = ''
  editErrors.aiMonitorType = ''
}

function removeAiCategory(index) {
  editForm.value.aiCategories.splice(index, 1)
}

function closeEditModal() {
  showEditDialog.value = false
}

function resetEditState() {
  editForm.value = createEmptyEditForm()
  categoryPicker.value = ''
  clearEditErrors()
}

function validateEditForm() {
  clearEditErrors()
  let valid = true
  const streamCode = String(editForm.value.wvpOpenUrl || '').trim()
  if (!streamCode) {
    editErrors.wvpOpenUrl = '推流码不能为空'
    valid = false
  } else if (!/^[A-Za-z0-9_-]+$/.test(streamCode)) {
    editErrors.wvpOpenUrl = '推流码仅支持字母、数字、短横线和下划线'
    valid = false
  }
  if (!editForm.value.aiCategories.length) {
    editErrors.aiMonitorType = '请至少选择一个 AI 识别类别'
    valid = false
  }
  return valid
}

async function saveDevice() {
  if (saving.value) return
  if (!validateEditForm()) {
    ElMessage.warning('请完善设备配置信息')
    return
  }
  saving.value = true
  try {
    const payload = {
      id: editForm.value.id,
      assetId: editForm.value.assetId,
      assetName: editForm.value.assetName,
      assetCode: editForm.value.assetCode,
      locationName: editForm.value.locationName,
      wvpOpenUrl: editForm.value.wvpOpenUrl.trim(),
      aiMonitorType: editForm.value.aiCategories.join(','),
      status: String(editForm.value.status),
      isEnable: String(editForm.value.isEnable)
    }
    const response = await updVideoData(payload)
    if (response && response.code === 0) {
      ElMessage.success('设备信息已保存')
      showEditDialog.value = false
      await loadVideoDevices()
    } else {
      ElMessage.error(response?.msg || '保存失败')
    }
  } catch (error) {
    // 请求异常已由请求拦截器统一提示
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadVideoDevices()
})
</script>

<style scoped>
.online-num {
  color: #0f8a5f;
}
.video-table {
  width: 100%;
  min-width: 980px;
  table-layout: fixed;
}
.video-table th,
.video-table td {
  padding-left: 10px;
  padding-right: 10px;
}
.device-cell {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.device-name {
  color: #17324f;
  font-weight: 700;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.device-location {
  color: #8a9eb2;
  font-size: 11.5px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.mono-cell {
  color: #4b6580;
  font-family: Consolas, monospace;
  font-size: 12px;
  white-space: nowrap;
}
.stream-code {
  display: inline-block;
  max-width: 100%;
  padding: 2px 7px;
  border: 1px solid #e2ebf5;
  border-radius: 6px;
  background: #f3f8fe;
  color: #1d4ed8;
  font-family: Consolas, monospace;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: middle;
}
.ai-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}
.ai-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 6px;
  background: #e8f1ff;
  color: #1d4ed8;
  font-size: 11.5px;
  font-weight: 600;
  line-height: 1.55;
  white-space: nowrap;
}
.muted {
  color: #a3b4c6;
  font-size: 12px;
}
.state-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 9px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 700;
  white-space: nowrap;
}
.state-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.state-pill.online {
  color: #0f8a5f;
  background: #dcfce7;
}
.state-pill.offline {
  color: #dc2626;
  background: #fee2e2;
}
.edit-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
}
.edit-link svg {
  width: 13px;
  height: 13px;
}

.device-context {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 16px;
  padding: 10px 13px;
  border: 1px solid #e6eff8;
  border-radius: 10px;
  background: #f7fafd;
  font-size: 12.5px;
}
.context-label {
  color: #8a9db1;
}
.context-value {
  color: #2b4762;
  font-weight: 700;
}
.context-value.mono {
  font-family: Consolas, monospace;
}
.context-divider {
  width: 1px;
  height: 12px;
  background: #dce7f3;
  margin: 0 2px;
}
.edit-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px 24px;
}
.edit-col {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.field-hint {
  margin: 2px 0 0;
  color: #93a5b9;
  font-size: 11px;
  line-height: 1.5;
  word-break: break-all;
}
.category-box {
  display: flex;
  flex-wrap: wrap;
  align-content: flex-start;
  gap: 7px;
  min-height: 48px;
  margin-top: 8px;
  padding: 8px 9px;
  border: 1px solid #d4e0ed;
  border-radius: 8px;
  background: #f8fbff;
}
.category-placeholder {
  color: #a3b4c6;
  font-size: 12px;
  line-height: 28px;
}
.category-chip {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 3px 6px 3px 9px;
  border-radius: 999px;
  background: #e3efff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.4;
}
.chip-remove {
  display: grid;
  place-items: center;
  width: 17px;
  height: 17px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: #5b84c4;
  font-size: 15px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}
.chip-remove:hover {
  background: #bfd8ff;
  color: #173f8a;
}
.radio-row {
  display: flex;
  align-items: center;
  gap: 24px;
  min-height: 36px;
  padding: 0 2px;
}
.radio-item {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: #35516d;
  font-size: 13px;
  cursor: pointer;
}
.radio-item input {
  width: 15px;
  height: 15px;
  accent-color: #2563eb;
  cursor: pointer;
}

@media (max-width: 720px) {
  .edit-grid {
    grid-template-columns: 1fr;
  }
}
</style>