<template>
  <div class="biz-page">
    <div class="biz-head">
      <div>
        <h1>设备监测点管理</h1>
        <p>对设备上的各类监测点进行精细化管理，支持按类型、名称与所属设备组合筛选及动态配置监测参数</p>
      </div>
      <div class="biz-head-actions">
        <span class="biz-tag blue plain">监测配置</span>
      </div>
    </div>

    <!-- 筛选条件 -->
    <section class="biz-card biz-filter-card">
      <div class="biz-filter-row">
        <div class="biz-field" style="width: 200px">
          <label>监测点类型</label>
          <select v-model="searchmonitorType" class="biz-select" data-testid="point-type-filter">
            <option value="">请选择监测点类型</option>
            <option v-for="type in monitorTypeLinkageData" :key="type.value" :value="type.value">{{ type.label }}</option>
          </select>
        </div>
        <div class="biz-field" style="width: 200px">
          <label>所属设备</label>
          <select v-model="searchEquipmentId" class="biz-select" data-testid="point-equipment-filter">
            <option value="">请选择所属设备</option>
            <option v-for="device in allDevices" :key="device.assetId" :value="device.assetId">{{ device.assetName }}</option>
          </select>
        </div>
        <div class="biz-field grow">
          <label>监测点名称</label>
          <input
            v-model.trim="searchmonitorName"
            type="text"
            placeholder="请输入监测点名称"
            class="biz-input"
            data-testid="point-name-filter"
            @keyup.enter="handleSearch"
          />
        </div>
        <div class="biz-filter-actions">
          <button type="button" class="biz-btn biz-btn-primary" @click="handleSearch">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="11" cy="11" r="6.5" stroke="currentColor" stroke-width="1.8" /><path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            搜索
          </button>
          <button type="button" class="biz-btn biz-btn-ghost" @click="handleReset">重置</button>
          <button type="button" class="biz-btn biz-btn-primary" data-testid="point-add-btn" @click="openEditModal(null)">
            <svg viewBox="0 0 20 20" fill="none"><path d="M10 4.5v11M4.5 10h11" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            新增监测点
          </button>
        </div>
      </div>
    </section>

    <!-- 数据表格 -->
    <section class="biz-card">
      <div class="biz-table-toolbar">
        <div class="biz-table-title">
          监测点列表
          <small>按排序值升序展示</small>
        </div>
        <div class="biz-table-meta">共 <strong>{{ pagination.total }}</strong> 个监测点</div>
      </div>

      <div v-loading="loading" class="biz-table-wrap">
        <table class="biz-table" data-testid="point-table">
          <thead>
            <tr>
              <th style="width: 64px">序号</th>
              <th>监测点类型</th>
              <th>监测点编号</th>
              <th>监测点名称</th>
              <th>设备名称</th>
              <th>单位</th>
              <th>预警上限阈值</th>
              <th>预警下限阈值</th>
              <th>排序</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && monitoringPoints.length === 0">
              <td colspan="10">
                <div class="biz-empty">
                  <div class="biz-empty-icon">∅</div>
                  <div>{{ hasActiveFilter ? '没有符合条件的监测点，试试调整筛选条件' : '暂无监测点，点击右上角“新增监测点”开始配置' }}</div>
                </div>
              </td>
            </tr>
            <tr v-for="(item, index) in monitoringPoints" :key="item.id">
              <td class="num">{{ (pagination.currentPage - 1) * pagination.pageSize + index + 1 }}</td>
              <td>
                <span class="cell-main">{{ getMonitorTypeLabel(item.monitorType) }}</span>
                <span v-if="getMonitorSubTypeLabel(item.monitorSonType)" class="cell-sub">{{ getMonitorSubTypeLabel(item.monitorSonType) }}</span>
              </td>
              <td class="strong">{{ item.pointCode }}</td>
              <td>{{ item.pointName }}</td>
              <td>{{ item.equipmentName || '--' }}</td>
              <td>{{ item.unit || '--' }}</td>
              <td>{{ formatThreshold(item.warnUpper) }}</td>
              <td>{{ formatThreshold(item.warnLower) }}</td>
              <td class="num">{{ item.sort }}</td>
              <td>
                <div class="link-actions">
                  <button type="button" class="biz-btn-link" @click="openEditModal(item)">修改</button>
                  <button type="button" class="biz-btn-link danger" @click="deletePoints(item)">删除</button>
                </div>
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
        @change="handlePageChange"
      />
    </section>

    <!-- 新增 / 编辑监测点弹窗 -->
    <el-dialog
      v-model="showEditModal"
      class="biz-dialog"
      width="900px"
      :close-on-click-modal="false"
      append-to-body
      @closed="handleDialogClosed"
    >
      <template #header>
        <div>
          <div class="biz-dialog-title">
            {{ addPointsFlag ? '新增监测点' : '修改监测点' }}
            <span class="mode-tag">{{ addPointsFlag ? '新增模式' : '编辑模式' }}</span>
          </div>
          <p class="biz-dialog-sub">
            {{ addPointsFlag ? '选择监测点类型与子类型后自动带出设备数据参数，完善位置与预警阈值' : '修改监测点基础信息、位置坐标、预警阈值及喷淋联动配置' }}
          </p>
        </div>
      </template>

      <el-form ref="pointFormRef" :model="editForm" :rules="formRules" label-position="top" @submit.prevent>
        <!-- 基本信息 -->
        <div class="biz-section">
          <div class="biz-section-head">
            <span class="biz-section-bar"></span>
            <h3 class="biz-section-title">基本信息</h3>
            <span class="biz-section-sub">监测点标识、类型联动与所属设备</span>
          </div>
          <div class="biz-form-grid">
            <el-form-item label="监测点编号" prop="pointCode">
              <el-input v-model.trim="editForm.pointCode" placeholder="例如：T1-WEIGHT" maxlength="30" clearable />
            </el-form-item>
            <el-form-item label="监测点名称" prop="pointName">
              <el-input v-model.trim="editForm.pointName" placeholder="例如：1#塔吊-吊重" maxlength="40" clearable />
            </el-form-item>
            <el-form-item label="监测点类型" prop="monitorType">
              <el-select v-model="editForm.monitorType" placeholder="请选择监测点类型" style="width: 100%" @change="handleMonitorTypeChange">
                <el-option v-for="type in monitorTypeLinkageData" :key="type.value" :value="type.value" :label="type.label" />
              </el-select>
            </el-form-item>
            <el-form-item label="监测点子类型" prop="monitorSonType">
              <el-select
                v-model="editForm.monitorSonType"
                placeholder="请选择监测点子类型"
                style="width: 100%"
                :disabled="!editForm.monitorType"
                @change="handleSubTypeChange"
              >
                <el-option v-for="subType in availableSubTypes" :key="subType.value" :value="subType.value" :label="subType.label" />
              </el-select>
            </el-form-item>
            <el-form-item label="所属设备" prop="equipmentId">
              <el-select v-model="editForm.equipmentId" placeholder="请选择所属设备" style="width: 100%" @change="handleEquipmentChange">
                <el-option v-for="device in allDevices" :key="device.assetId" :value="device.assetId" :label="device.assetName" />
              </el-select>
            </el-form-item>
            <el-form-item label="设备数据参数" prop="deviceCode">
              <el-input v-model.trim="editForm.deviceCode" placeholder="选择子类型后自动带出，可手动修改" maxlength="40" />
            </el-form-item>
            <el-form-item label="统计类型" prop="statisticalType">
              <el-select v-model="editForm.statisticalType" placeholder="请选择统计类型" style="width: 100%">
                <el-option value="1" label="平均" />
                <el-option value="2" label="最大值" />
                <el-option value="3" label="最小值" />
                <el-option value="4" label="总和" />
              </el-select>
            </el-form-item>
            <el-form-item label="单位" prop="unit">
              <el-input v-model.trim="editForm.unit" placeholder="例如：μg/m³、dB、t" maxlength="20" clearable />
            </el-form-item>
            <el-form-item label="排序" prop="sort">
              <el-input v-model="editForm.sort" type="number" placeholder="数值越小越靠前" />
            </el-form-item>
          </div>
        </div>

        <!-- 位置信息 -->
        <div class="biz-section">
          <div class="biz-section-head">
            <span class="biz-section-bar"></span>
            <h3 class="biz-section-title">位置信息</h3>
            <span class="biz-section-sub">监测点在组态画面中的相对坐标（单位：px）</span>
          </div>
          <div class="biz-form-grid biz-form-grid-3">
            <el-form-item label="相对位置 X 轴（px）" prop="pointLocation_x">
              <el-input v-model="editForm.pointLocation_x" type="number" placeholder="例如：120" />
            </el-form-item>
            <el-form-item label="相对位置 Y 轴（px）" prop="pointLocation_y">
              <el-input v-model="editForm.pointLocation_y" type="number" placeholder="请输入相对位置 Y 轴" />
            </el-form-item>
            <el-form-item label="相对位置 Z 轴（px）" prop="pointLocation_z">
              <el-input v-model="editForm.pointLocation_z" type="number" placeholder="请输入相对位置 Z 轴" />
            </el-form-item>
          </div>
        </div>

        <!-- 预警信息 -->
        <div class="biz-section">
          <div class="biz-section-head">
            <span class="biz-section-bar"></span>
            <h3 class="biz-section-title">预警信息</h3>
            <span class="biz-section-sub">预警阈值用于提示，报警阈值触发告警</span>
          </div>
          <div class="biz-form-grid">
            <el-form-item label="预警上限阈值" prop="warnUpper">
              <el-input v-model="editForm.warnUpper" type="number" placeholder="请输入预警上限阈值" />
            </el-form-item>
            <el-form-item label="预警下限阈值" prop="warnLower">
              <el-input v-model="editForm.warnLower" type="number" placeholder="请输入预警下限阈值" />
            </el-form-item>
            <el-form-item label="报警上限阈值" prop="alarmUpper">
              <el-input v-model="editForm.alarmUpper" type="number" placeholder="请输入报警上限阈值" />
            </el-form-item>
            <el-form-item label="报警下限阈值" prop="alarmLower">
              <el-input v-model="editForm.alarmLower" type="number" placeholder="请输入报警下限阈值" />
            </el-form-item>
            <el-form-item label="接警持续时间阈值（秒）" prop="rangeTime">
              <el-input v-model="editForm.rangeTime" type="number" placeholder="为 0 时立即报警" />
            </el-form-item>
          </div>
        </div>

        <!-- 喷淋信息 -->
        <div class="biz-section">
          <div class="biz-section-head">
            <span class="biz-section-bar"></span>
            <h3 class="biz-section-title">喷淋信息</h3>
            <span class="biz-section-sub">监测值达到阈值时可自动联动喷淋降尘</span>
          </div>
          <div class="biz-form-grid">
            <el-form-item label="是否关联喷淋系统" prop="isSpraySystem">
              <el-select v-model="editForm.isSpraySystem" placeholder="请选择" style="width: 100%">
                <el-option value="0" label="否" />
                <el-option value="1" label="是" />
              </el-select>
            </el-form-item>
            <div></div>
            <el-form-item label="启动喷淋阈值" prop="startSprayValue">
              <el-input v-model="editForm.startSprayValue" type="number" placeholder="请输入启动喷淋阈值" :disabled="editForm.isSpraySystem !== '1'" />
            </el-form-item>
            <el-form-item label="关闭喷淋阈值" prop="closeSprayValue">
              <el-input v-model="editForm.closeSprayValue" type="number" placeholder="请输入关闭喷淋阈值" :disabled="editForm.isSpraySystem !== '1'" />
            </el-form-item>
          </div>
        </div>
      </el-form>

      <template #footer>
        <div class="biz-dialog-footer">
          <button type="button" class="biz-btn biz-btn-ghost" @click="closeEditModal">取消</button>
          <button type="button" class="biz-btn biz-btn-primary" :disabled="saving" @click="saveEdit">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import DataPager from '@/components/DataPager.vue'
import { monitorTypeLinkageData, getMonitorTypeLabel, getMonitorSubTypeLabel } from '@/constants/monitorTypes'
import { selectPointData, selectDeviceData, addPoint, delPoint } from '@/api/deviceMntPoint'

function createEmptyForm() {
  return {
    id: null,
    pointCode: '',
    pointName: '',
    deviceCode: '',
    monitorType: '',
    monitorSonType: '',
    equipmentId: '',
    equipmentName: '',
    statisticalType: '1',
    unit: '',
    sort: 0,
    warnUpper: '',
    warnLower: '',
    alarmUpper: '',
    alarmLower: '',
    rangeTime: 0,
    isSpraySystem: '0',
    startSprayValue: '',
    closeSprayValue: '',
    pointLocation: '',
    pointLocation_x: '',
    pointLocation_y: '',
    pointLocation_z: '',
    status: '1',
    value: null
  }
}

// 列表与筛选状态
const monitoringPoints = ref([])
const loading = ref(false)
const saving = ref(false)
const addPointsFlag = ref(false)
const showEditModal = ref(false)
const searchmonitorType = ref('')
const searchmonitorName = ref('')
const searchEquipmentId = ref('')
const allDevices = ref([])
const pointFormRef = ref(null)
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0
})

const editForm = reactive(createEmptyForm())

const hasActiveFilter = computed(
  () => searchmonitorType.value !== '' || searchmonitorName.value !== '' || searchEquipmentId.value !== ''
)

const availableSubTypes = computed(() => {
  if (!editForm.monitorType) return []
  const selectedType = monitorTypeLinkageData.find((item) => item.value === Number(editForm.monitorType))
  return selectedType?.children || []
})

// 必填校验：兼容数字 0（例如排序为 0、位置坐标为 0）
function validateNotEmpty(label, numeric = false) {
  return (rule, value, callback) => {
    if (value === '' || value === null || value === undefined || String(value).trim() === '') {
      callback(new Error(`请输入${label}`))
      return
    }
    if (numeric && Number.isNaN(Number(value))) {
      callback(new Error(`${label}必须为数字`))
      return
    }
    callback()
  }
}

const formRules = {
  pointCode: [
    { required: true, message: '请输入监测点编号', trigger: ['blur', 'change'] },
    { min: 2, max: 30, message: '编号长度需为 2-30 个字符', trigger: 'blur' }
  ],
  pointName: [
    { required: true, message: '请输入监测点名称', trigger: ['blur', 'change'] },
    { max: 40, message: '名称不超过 40 个字符', trigger: 'blur' }
  ],
  monitorType: [{ required: true, message: '请选择监测点类型', trigger: 'change' }],
  equipmentId: [{ required: true, message: '请选择所属设备', trigger: 'change' }],
  unit: [{ required: true, message: '请输入单位', trigger: ['blur', 'change'] }],
  sort: [{ validator: validateNotEmpty('排序', true), trigger: ['blur', 'change'] }],
  pointLocation_x: [{ validator: validateNotEmpty('相对位置 X 轴', true), trigger: ['blur', 'change'] }],
  pointLocation_y: [{ validator: validateNotEmpty('相对位置 Y 轴', true), trigger: ['blur', 'change'] }],
  pointLocation_z: [{ validator: validateNotEmpty('相对位置 Z 轴', true), trigger: ['blur', 'change'] }]
}

function formatThreshold(value) {
  if (value === null || value === undefined || value === '') return '--'
  return value
}

async function loadDevices() {
  try {
    const devices = await selectDeviceData()
    allDevices.value = Array.isArray(devices) ? devices : []
  } catch (error) {
    allDevices.value = []
  }
}

async function loadMonitoringPoints() {
  loading.value = true
  try {
    const requestData = {
      page: pagination.currentPage,
      limit: pagination.pageSize
    }
    if (searchmonitorType.value !== '') requestData.monitorType = searchmonitorType.value
    if (searchEquipmentId.value !== '') requestData.equipmentId = searchEquipmentId.value
    if (searchmonitorName.value) requestData.pointName = searchmonitorName.value

    const response = await selectPointData(requestData)
    let records = []
    let total = 0
    if (response && Array.isArray(response.records)) {
      records = response.records
      total = Number(response.total) || 0
    } else if (Array.isArray(response)) {
      records = response
      total = response.length
    }
    monitoringPoints.value = records
    pagination.total = total
    pagination.totalPages = Math.ceil(total / pagination.pageSize)
  } catch (error) {
    monitoringPoints.value = []
    pagination.total = 0
    pagination.totalPages = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.currentPage = 1
  loadMonitoringPoints()
}

function handleReset() {
  searchmonitorType.value = ''
  searchmonitorName.value = ''
  searchEquipmentId.value = ''
  pagination.currentPage = 1
  loadMonitoringPoints()
}

function handlePageChange(page) {
  pagination.currentPage = page
  loadMonitoringPoints()
}

async function openEditModal(item) {
  addPointsFlag.value = !item
  if (!allDevices.value.length) await loadDevices()
  if (item) {
    Object.assign(editForm, createEmptyForm(), JSON.parse(JSON.stringify(item)))
    // 兼容只返回 pointLocation 的情况
    if (!editForm.pointLocation_x && !editForm.pointLocation_y && !editForm.pointLocation_z && editForm.pointLocation) {
      const parts = String(editForm.pointLocation).split(',')
      editForm.pointLocation_x = parts[0] ?? ''
      editForm.pointLocation_y = parts[1] ?? ''
      editForm.pointLocation_z = parts[2] ?? ''
    }
    // 确保编辑项所属设备出现在下拉选项中
    const equipmentId = Number(item.equipmentId)
    if (equipmentId && !allDevices.value.some((device) => Number(device.assetId) === equipmentId)) {
      allDevices.value = [...allDevices.value, { assetId: equipmentId, assetName: item.equipmentName || `设备 ${equipmentId}` }]
    }
  } else {
    Object.assign(editForm, createEmptyForm())
  }
  showEditModal.value = true
  await nextTick()
  pointFormRef.value?.clearValidate()
}

function closeEditModal() {
  showEditModal.value = false
}

function handleDialogClosed() {
  addPointsFlag.value = false
  pointFormRef.value?.clearValidate()
}

function handleMonitorTypeChange() {
  // 监测点类型变化时清空子类型与已带出的参数编码
  editForm.monitorSonType = ''
  editForm.deviceCode = ''
}

function handleSubTypeChange(value) {
  const subType = availableSubTypes.value.find((item) => item.value === Number(value))
  if (subType) editForm.deviceCode = subType.code
}

function handleEquipmentChange(value) {
  const selectedDevice = allDevices.value.find((device) => Number(device.assetId) === Number(value))
  editForm.equipmentName = selectedDevice ? selectedDevice.assetName : ''
}

function toNullableNumber(value) {
  if (value === '' || value === null || value === undefined) return null
  const num = Number(value)
  return Number.isNaN(num) ? null : num
}

async function saveEdit() {
  if (!pointFormRef.value) return
  try {
    await pointFormRef.value.validate()
  } catch (e) {
    ElMessage.warning('请完善必填项后再保存')
    return
  }

  const isAdd = addPointsFlag.value
  const x = String(editForm.pointLocation_x).trim()
  const y = String(editForm.pointLocation_y).trim()
  const z = String(editForm.pointLocation_z).trim()
  const payload = {
    ...editForm,
    pointCode: editForm.pointCode.trim(),
    pointName: editForm.pointName.trim(),
    deviceCode: (editForm.deviceCode || '').trim(),
    monitorType: Number(editForm.monitorType),
    monitorSonType: editForm.monitorSonType === '' ? '' : Number(editForm.monitorSonType),
    equipmentId: Number(editForm.equipmentId),
    sort: Number(editForm.sort),
    statisticalType: String(editForm.statisticalType || '1'),
    isSpraySystem: String(editForm.isSpraySystem ?? '0'),
    warnUpper: toNullableNumber(editForm.warnUpper),
    warnLower: toNullableNumber(editForm.warnLower),
    alarmUpper: toNullableNumber(editForm.alarmUpper),
    alarmLower: toNullableNumber(editForm.alarmLower),
    rangeTime: toNullableNumber(editForm.rangeTime) ?? 0,
    startSprayValue: toNullableNumber(editForm.startSprayValue),
    closeSprayValue: toNullableNumber(editForm.closeSprayValue),
    pointLocation_x: x,
    pointLocation_y: y,
    pointLocation_z: z,
    pointLocation: `${x},${y},${z}`
  }
  if (isAdd) payload.id = null

  saving.value = true
  try {
    const response = await addPoint(payload)
    if (response && response.code === 0) {
      ElMessage.success(isAdd ? '监测点新增成功' : '监测点修改成功')
      showEditModal.value = false
      if (isAdd) pagination.currentPage = 1
      await loadMonitoringPoints()
    } else {
      ElMessage.error(response?.msg || '保存失败')
    }
  } catch (error) {
    // HTTP 异常已由请求拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function deletePoints(item) {
  try {
    await ElMessageBox.confirm(`确定要删除监测点 “${item.pointName}” 吗？删除后不可恢复。`, '删除监测点', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    const response = await delPoint(item.id)
    if (response && response.code === 0) {
      ElMessage.success('删除成功')
      if (monitoringPoints.value.length === 1 && pagination.currentPage > 1) {
        pagination.currentPage -= 1
      }
      await loadMonitoringPoints()
    } else {
      ElMessage.error(response?.msg || '删除失败')
    }
  } catch (error) {
    // HTTP 异常已由请求拦截器统一提示
  }
}

onMounted(async () => {
  await Promise.all([loadDevices(), loadMonitoringPoints()])
})
</script>