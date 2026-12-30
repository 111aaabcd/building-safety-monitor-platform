<template>
  <div class="mgr-page">
    <div class="page-head">
      <div>
        <h1>设备参数管理</h1>
        <p>维护现场监测设备的基础档案、扩展参数与平台对接信息</p>
      </div>
      <div class="head-actions">
        <button type="button" class="btn-ghost" :disabled="loading" @click="refreshAll">
          <svg viewBox="0 0 20 20" fill="none"><path d="M16 10a6 6 0 11-1.8-4.3M16 3.5v3.2h-3.2" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>
          刷新
        </button>
        <button type="button" class="btn-primary" @click="openAdd">
          <svg viewBox="0 0 20 20" fill="none"><path d="M10 4.5v11M4.5 10h11" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
          新增设备
        </button>
      </div>
    </div>

    <div class="mgr-layout">
      <!-- 左侧类型树 -->
      <aside class="type-panel">
        <div class="type-head">
          <h2>设备类型</h2>
          <span>按类型筛选设备</span>
        </div>
        <div class="all-entry" :class="{ active: selectedTypeId === null }" @click="selectType(null)">
          <span class="all-icon">
            <svg viewBox="0 0 20 20" fill="none"><rect x="3" y="3" width="6" height="6" rx="1.4" stroke="currentColor" stroke-width="1.5"/><rect x="11" y="3" width="6" height="6" rx="1.4" stroke="currentColor" stroke-width="1.5"/><rect x="3" y="11" width="6" height="6" rx="1.4" stroke="currentColor" stroke-width="1.5"/><rect x="11" y="11" width="6" height="6" rx="1.4" stroke="currentColor" stroke-width="1.5"/></svg>
          </span>
          <span class="all-label">全部设备</span>
          <span class="all-count">{{ assets.length }}</span>
        </div>
        <div v-loading="typeLoading" class="type-tree">
          <TreeItem
            v-for="node in typeTree"
            :key="node.typeId"
            :node="node"
            :selected-id="selectedTypeId"
            :expanded-ids="expandedIds"
            label-key="typeName"
            :show-add="false"
            :show-delete="false"
            @select="handleTypeSelect"
            @toggle="toggleExpand"
          />
        </div>
        <div class="type-foot">
          <div class="foot-stat"><span>设备总数</span><strong>{{ assets.length }}</strong></div>
          <div class="foot-stat"><span>启用中</span><strong class="green">{{ activeCount }}</strong></div>
          <div class="foot-stat"><span>已停用</span><strong class="gray">{{ assets.length - activeCount }}</strong></div>
        </div>
      </aside>

      <!-- 右侧设备表格 -->
      <section class="table-panel">
        <div class="toolbar">
          <div class="toolbar-left">
            <div class="search-box">
              <svg viewBox="0 0 20 20" fill="none"><circle cx="9" cy="9" r="5.5" stroke="currentColor" stroke-width="1.6"/><path d="M13.5 13.5L17 17" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>
              <input v-model.trim="keyword" type="text" placeholder="搜索设备名称、编号、品牌或位置" />
              <button v-if="keyword" type="button" class="clear-btn" @click="keyword = ''">×</button>
            </div>
            <div v-if="selectedTypeId !== null" class="filter-chip">
              类型：{{ selectedTypeName }}
              <button type="button" @click="selectType(null)">×</button>
            </div>
          </div>
          <div class="toolbar-right">
            共 <strong>{{ filteredAssets.length }}</strong> 台设备
          </div>
        </div>

        <div class="table-wrap">
          <el-table
            v-loading="loading"
            :data="filteredAssets"
            style="width: 100%"
            row-key="assetId"
            :header-cell-style="{ background: '#f6faff', color: '#647c95', fontWeight: '700', fontSize: '12.5px' }"
            :cell-style="{ fontSize: '13px', color: '#3d566f' }"
          >
            <el-table-column label="设备名称 / 编号" width="168">
              <template #default="{ row }">
                <div class="asset-cell">
                  <span class="asset-icon" :class="'tone-' + (row.assetId % 4)">
                    <img :src="deviceIcon(row.typeName)" alt="" />
                  </span>
                  <div class="asset-text">
                    <span class="asset-name">{{ row.assetName }}</span>
                    <span class="asset-code">{{ row.assetCode }}<i class="run-dot" :class="row.status === '1' ? 'on' : 'off'"></i>{{ row.status === '1' ? '在用' : '停用' }}</span>
                  </div>
                </div>
              </template>
            </el-table-column>

            <el-table-column label="设备类型" width="124">
              <template #default="{ row }">
                <span class="type-tag">{{ row.typeName }}</span>
              </template>
            </el-table-column>

            <el-table-column label="安装位置" width="126" prop="locationName" show-overflow-tooltip />

            <el-table-column label="品牌 / 型号" width="134">
              <template #default="{ row }">
                <div class="two-line">
                  <span class="main-line">{{ row.brand || '—' }}</span>
                  <span class="sub-line">{{ row.specification || row.model || '—' }}</span>
                </div>
              </template>
            </el-table-column>

            <el-table-column label="启用开关" width="132" align="center">
              <template #default="{ row }">
                <div class="switch-cell">
                  <el-switch
                    :model-value="row.openStatus === 1"
                    :loading="switchingId === row.assetId"
                    size="small"
                    @change="(val) => toggleOpenStatus(row, val)"
                  />
                  <span :class="row.openStatus === 1 ? 'on-text' : 'off-text'">{{ row.openStatus === 1 ? '已启用' : '已停用' }}</span>
                </div>
              </template>
            </el-table-column>

            <el-table-column label="操作" width="196" fixed="right" align="center">
              <template #default="{ row }">
                <div class="row-actions">
                  <button type="button" class="link-btn primary" @click="openEdit(row)">编辑</button>
                  <span class="split"></span>
                  <button type="button" class="link-btn" @click="openConnect(row)">对接配置</button>
                  <span class="split"></span>
                  <button type="button" class="link-btn danger" @click="handleDelete(row)">删除</button>
                </div>
              </template>
            </el-table-column>

            <template #empty>
              <div class="table-empty">
                <div class="empty-circle">∅</div>
                <p>{{ keyword || selectedTypeId !== null ? '没有符合条件的设备' : '暂无设备数据，点击右上角新增设备' }}</p>
              </div>
            </template>
          </el-table>
        </div>
      </section>
    </div>

    <!-- 新增 / 编辑设备弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="formMode === 'add' ? '新增设备' : `编辑设备 · ${form.assetName || ''}`"
      width="900px"
      top="4vh"
      :close-on-click-modal="false"
      destroy-on-close
      class="device-dialog"
    >
      <el-form
        ref="deviceForm"
        :model="form"
        :rules="rules"
        label-position="top"
        class="device-form"
        @submit.prevent="submitDevice"
      >
        <div class="dialog-section-title">
          <span class="sec-bar"></span>
          <h3>基础信息</h3>
          <p>设备身份信息与安装归属</p>
        </div>
        <div class="form-grid cols-3">
          <el-form-item label="设备名称" prop="assetName">
            <el-input v-model.trim="form.assetName" placeholder="例如：1#塔吊" maxlength="30" clearable />
          </el-form-item>
          <el-form-item label="设备编号" prop="assetCode">
            <el-input v-model.trim="form.assetCode" placeholder="例如：T-001" maxlength="30" clearable />
          </el-form-item>
          <el-form-item label="设备类型" prop="typeId">
            <el-select v-model="form.typeId" placeholder="请选择设备类型" style="width: 100%" @change="handleTypeChange">
              <el-option
                v-for="item in flatTypes"
                :key="item.typeId"
                :value="item.typeId"
                :label="typeOptionLabel(item)"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="安装位置" prop="locationId">
            <el-tree-select
              v-model="form.locationId"
              :data="locationTree"
              :props="{ label: 'locationName', children: 'children' }"
              node-key="locationId"
              placeholder="请选择安装位置"
              check-strictly
              default-expand-all
              :render-after-expand="false"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="排序号" prop="sort">
            <el-input-number v-model="form.sort" :min="1" :max="999" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="设备级别" prop="level">
            <el-select v-model="form.level" placeholder="请选择" style="width: 100%">
              <el-option label="高" value="高" />
              <el-option label="中" value="中" />
              <el-option label="低" value="低" />
            </el-select>
          </el-form-item>
          <el-form-item label="品牌" prop="brand">
            <el-input v-model.trim="form.brand" placeholder="例如：中联重科" clearable />
          </el-form-item>
          <el-form-item label="规格型号" prop="specification">
            <el-input v-model.trim="form.specification" placeholder="例如：QTP125" clearable />
          </el-form-item>
          <el-form-item label="设备型号" prop="model">
            <el-input v-model.trim="form.model" placeholder="例如：ZJ125" clearable />
          </el-form-item>
          <el-form-item label="生产厂家" prop="factory">
            <el-input v-model.trim="form.factory" placeholder="请输入生产厂家" clearable />
          </el-form-item>
          <el-form-item label="运行状态" prop="status">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="在用" value="1" />
              <el-option label="停用" value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="启用开关">
            <div class="switch-field">
              <el-switch v-model="form.openStatus" :active-value="1" :inactive-value="0" />
              <span>{{ form.openStatus === 1 ? '设备已启用，参与数据监测' : '设备已停用，不参与监测' }}</span>
            </div>
          </el-form-item>
        </div>

        <div class="dialog-section-title">
          <span class="sec-bar"></span>
          <h3>日期与价值信息</h3>
          <p>设备生命周期与资产折旧</p>
        </div>
        <div class="form-grid cols-4">
          <el-form-item label="生产日期" prop="productionDate">
            <el-date-picker v-model="form.productionDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="进场日期" prop="supplyDate">
            <el-date-picker v-model="form.supplyDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="验收日期" prop="acceptanceDate">
            <el-date-picker v-model="form.acceptanceDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="安装日期" prop="installDate">
            <el-date-picker v-model="form.installDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="启用日期" prop="startDate">
            <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="报废日期" prop="scrapDate">
            <el-date-picker v-model="form.scrapDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="维保日期" prop="serviceDate">
            <el-date-picker v-model="form.serviceDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="使用年限（月）" prop="serviceTerm">
            <el-input-number v-model="form.serviceTerm" :min="0" :max="600" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="原值（万元）" prop="original">
            <el-input-number v-model="form.original" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="折旧后净值（万元）" prop="originalPre">
            <el-input-number v-model="form.originalPre" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="预计报废日期" prop="scrapPre">
            <el-date-picker v-model="form.scrapPre" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
          </el-form-item>
        </div>

        <!-- 塔吊扩展参数 -->
        <template v-if="form.typeId === 145">
          <div class="dialog-section-title">
            <span class="sec-bar orange"></span>
            <h3>塔吊扩展参数</h3>
            <p>当前设备类型为「塔吊监测」，补充机械性能参数</p>
          </div>
          <div class="form-grid cols-3">
            <el-form-item label="前向臂长（m）">
              <el-input-number v-model="form.extraParams.forwardArmLength" :min="0" :precision="1" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="后向臂长（m）">
              <el-input-number v-model="form.extraParams.backwardArmLength" :min="0" :precision="1" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="最大吊重（t）">
              <el-input-number v-model="form.extraParams.maxLoad" :min="0" :precision="1" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="额定吊重（t）">
              <el-input-number v-model="form.extraParams.ratedLoad" :min="0" :precision="1" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="最大吊高（m）">
              <el-input-number v-model="form.extraParams.maxHeight" :min="0" :precision="1" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="额定力矩（t·m）">
              <el-input-number v-model="form.extraParams.ratedMoment" :min="0" :precision="1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </div>
        </template>

        <!-- 升降机扩展参数 -->
        <template v-else-if="form.typeId === 115">
          <div class="dialog-section-title">
            <span class="sec-bar orange"></span>
            <h3>升降机扩展参数</h3>
            <p>当前设备类型为「升降机监测」，补充机械性能参数</p>
          </div>
          <div class="form-grid cols-3">
            <el-form-item label="额定重量">
              <el-input v-model.trim="form.extraParams.ratedWeight" placeholder="例如：2t" />
            </el-form-item>
            <el-form-item label="基本高度">
              <el-input v-model.trim="form.extraParams.basicHeight" placeholder="例如：6m" />
            </el-form-item>
            <el-form-item label="起升速度">
              <el-input v-model.trim="form.extraParams.ascendingSpeed" placeholder="例如：1.0m/s" />
            </el-form-item>
            <el-form-item label="额定载重">
              <el-input v-model.trim="form.extraParams.ratedLoad" placeholder="例如：20" />
            </el-form-item>
            <el-form-item label="吊笼尺寸">
              <el-input v-model.trim="form.extraParams.cabinSize" placeholder="例如：3.2m×1.5m×2.5m" />
            </el-form-item>
            <el-form-item label="最大起升高度">
              <el-input v-model.trim="form.extraParams.maxAscendingHeight" placeholder="例如：150m" />
            </el-form-item>
          </div>
        </template>

        <div class="dialog-section-title">
          <span class="sec-bar"></span>
          <h3>其他信息</h3>
        </div>
        <el-form-item label="备注说明" prop="remarks">
          <el-input v-model="form.remarks" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="可填写设备用途、维保说明等补充信息" />
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <button type="button" class="btn-ghost" :disabled="saving" @click="dialogVisible = false">取消</button>
          <button type="button" class="btn-primary" :disabled="saving" @click="submitDevice">{{ saving ? '保存中...' : '保存设备' }}</button>
        </div>
      </template>
    </el-dialog>

    <!-- 对接配置弹窗 -->
    <el-dialog v-model="connectVisible" title="设备对接配置" width="500px" :close-on-click-modal="false" destroy-on-close>
      <div class="connect-device">
        <span class="connect-device-name">{{ connectForm.assetName }}</span>
        <span class="connect-device-code">{{ connectForm.assetCode }}</span>
      </div>
      <el-form ref="connectFormRef" :model="connectForm" :rules="connectRules" label-position="top" class="connect-form">
        <el-form-item label="接入平台" prop="platform">
          <el-select v-model="connectForm.platform" placeholder="请选择接入平台" style="width: 100%">
            <el-option label="平台一 · 房建安全监测平台" value="platform1" />
            <el-option label="平台二 · 智慧工地平台" value="platform2" />
            <el-option label="平台三 · AI 视频平台" value="platform3" />
          </el-select>
        </el-form-item>
        <el-form-item label="平台设备编码" prop="platformEqCode">
          <el-input v-model.trim="connectForm.platformEqCode" placeholder="例如：TCP-TOWER-001" maxlength="40" />
        </el-form-item>
        <el-form-item label="平面坐标（x,y）" prop="planeCoordinatePc">
          <el-input v-model.trim="connectForm.planeCoordinatePc" placeholder="例如：-12,18" />
        </el-form-item>
        <el-form-item label="启用状态">
          <div class="switch-field">
            <el-switch v-model="connectForm.openStatus" :active-value="1" :inactive-value="0" />
            <span>{{ connectForm.openStatus === 1 ? '启用设备对接，上报运行数据' : '停用设备对接，暂停数据上报' }}</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <button type="button" class="btn-ghost" :disabled="connecting" @click="connectVisible = false">取消</button>
          <button type="button" class="btn-primary" :disabled="connecting" @click="saveConnect">{{ connecting ? '保存中...' : '保存对接配置' }}</button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import TreeItem from '@/components/TreeItem.vue'
import {
  selectCateData,
  selectDeviceData,
  addDevice,
  delDevice
} from '@/api/param'
import { selectLocatData } from '@/api/location'
import tajiImg from '@/assets/img/taji.svg'
import shengjiangjiImg from '@/assets/img/shengjiangji.svg'
import gaozhimoImg from '@/assets/img/gaozhimo.svg'
import shenjikengImg from '@/assets/img/shenjikeng.svg'
import logo from '@/assets/img/logo.svg'

function flattenTree(nodes, out = []) {
  for (const node of nodes || []) {
    out.push(node)
    if (node.children?.length) flattenTree(node.children, out)
  }
  return out
}

function collectIds(nodes, out = new Set()) {
  for (const node of nodes || []) {
    out.add(node.typeId)
    if (node.children?.length) collectIds(node.children, out)
  }
  return out
}

function createEmptyForm() {
  return {
    assetId: null,
    assetName: '',
    assetCode: '',
    locationId: null,
    typeId: null,
    sort: 1,
    status: '1',
    openStatus: 1,
    brand: '',
    specification: '',
    model: '',
    level: '中',
    factory: '',
    productionDate: '',
    supplier: '',
    supplyDate: '',
    acceptanceDate: '',
    installDate: '',
    startDate: '',
    scrapPre: '',
    serviceTerm: 12,
    scrapDate: '',
    serviceDate: '',
    original: 0,
    originalPre: 0,
    remarks: '',
    planeCoordinatePc: '',
    platform: 'platform1',
    platformEqCode: '',
    extraParams: null
  }
}

function defaultTowerParams(source = {}) {
  return {
    forwardArmLength: Number(source.forwardArmLength) || 0,
    backwardArmLength: Number(source.backwardArmLength) || 0,
    ratedLoad: Number(source.ratedLoad) || 0,
    maxLoad: Number(source.maxLoad) || 0,
    maxHeight: Number(source.maxHeight) || 0,
    ratedMoment: Number(source.ratedMoment) || 0
  }
}

function defaultHoistParams(source = {}) {
  return {
    ratedWeight: source.ratedWeight || '2t',
    basicHeight: source.basicHeight || '6m',
    ascendingSpeed: source.ascendingSpeed || '1.0m/s',
    ratedLoad: source.ratedLoad || '20',
    cabinSize: source.cabinSize || '3.2m×1.5m×2.5m',
    maxAscendingHeight: source.maxAscendingHeight || '150m'
  }
}

export default {
  name: 'DeviceParamMng',
  components: { TreeItem },
  data() {
    return {
      typeLoading: false,
      loading: false,
      saving: false,
      connecting: false,
      switchingId: null,
      keyword: '',
      typeTree: [],
      locationTree: [],
      expandedIds: new Set(),
      selectedTypeId: null,
      assets: [],
      dialogVisible: false,
      formMode: 'add',
      form: createEmptyForm(),
      rules: {
        assetName: [
          { required: true, message: '请输入设备名称', trigger: ['blur', 'change'] },
          { min: 2, max: 30, message: '设备名称长度需为 2-30 个字符', trigger: 'blur' }
        ],
        assetCode: [
          { required: true, message: '请输入设备编号', trigger: ['blur', 'change'] },
          { pattern: /^[A-Za-z0-9_-]{2,30}$/, message: '编号由 2-30 位字母、数字、下划线或短横线组成', trigger: ['blur', 'change'] }
        ],
        typeId: [{ required: true, message: '请选择设备类型', trigger: 'change' }],
        locationId: [{ required: true, message: '请选择安装位置', trigger: 'change' }],
        sort: [{ required: true, message: '请输入排序号', trigger: 'change' }],
        brand: [{ required: true, message: '请输入品牌', trigger: ['blur', 'change'] }],
        specification: [{ required: true, message: '请输入规格型号', trigger: ['blur', 'change'] }],
        model: [{ required: true, message: '请输入设备型号', trigger: ['blur', 'change'] }],
        status: [{ required: true, message: '请选择运行状态', trigger: 'change' }]
      },
      connectVisible: false,
      connectForm: {
        assetId: null,
        assetName: '',
        assetCode: '',
        platform: 'platform1',
        platformEqCode: '',
        planeCoordinatePc: '',
        openStatus: 1
      },
      connectRules: {
        platform: [{ required: true, message: '请选择接入平台', trigger: 'change' }],
        platformEqCode: [{ required: true, message: '请输入平台设备编码', trigger: 'blur' }]
      }
    }
  },
  computed: {
    flatTypes() {
      return flattenTree(this.typeTree)
    },
    filteredAssets() {
      let list = this.assets
      if (this.selectedTypeId !== null) {
        const node = this.flatTypes.find((item) => item.typeId === this.selectedTypeId)
        const ids = new Set()
        const walk = (n) => {
          if (!n) return
          ids.add(n.typeId)
          ;(n.children || []).forEach(walk)
        }
        walk(node)
        list = list.filter((item) => ids.has(item.typeId))
      }
      const kw = this.keyword.toLowerCase()
      if (kw) {
        list = list.filter((item) => {
          const text = [item.assetName, item.assetCode, item.brand, item.specification, item.model, item.locationName, item.typeName]
            .filter(Boolean)
            .join(' ')
            .toLowerCase()
          return text.includes(kw)
        })
      }
      return [...list].sort((a, b) => Number(a.sort || 0) - Number(b.sort || 0))
    },
    selectedTypeName() {
      return this.flatTypes.find((item) => item.typeId === this.selectedTypeId)?.typeName || ''
    },
    activeCount() {
      return this.assets.filter((item) => item.openStatus === 1).length
    }
  },
  mounted() {
    this.refreshAll()
  },
  methods: {
    async refreshAll() {
      await Promise.all([this.loadTypes(), this.loadLocations(), this.loadAssets()])
    },
    async loadTypes() {
      this.typeLoading = true
      try {
        const data = await selectCateData()
        this.typeTree = Array.isArray(data) ? data : []
        this.expandedIds = collectIds(this.typeTree)
        if (this.selectedTypeId !== null && !this.flatTypes.some((item) => item.typeId === this.selectedTypeId)) {
          this.selectedTypeId = null
        }
      } catch (error) {
        console.error('加载设备类型失败:', error)
      } finally {
        this.typeLoading = false
      }
    },
    async loadLocations() {
      try {
        const data = await selectLocatData()
        this.locationTree = Array.isArray(data) ? data : []
      } catch (error) {
        console.error('加载设备位置失败:', error)
      }
    },
    async loadAssets() {
      this.loading = true
      try {
        const records = await selectDeviceData({ pageType: 0 })
        this.assets = Array.isArray(records) ? records : []
      } catch (error) {
        console.error('加载设备列表失败:', error)
      } finally {
        this.loading = false
      }
    },
    toggleExpand(id) {
      const next = new Set(this.expandedIds)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      this.expandedIds = next
    },
    selectType(id) {
      this.selectedTypeId = id
    },
    handleTypeSelect(node) {
      // 点击父级类型时筛选整个子树；再次点击已选节点可取消筛选
      this.selectedTypeId = this.selectedTypeId === node.typeId ? null : node.typeId
    },
    typeOptionLabel(item) {
      const depth = this.getTypeDepth(item.typeId)
      return depth > 0 ? `${'　'.repeat(depth)}└ ${item.typeName}（${item.typeCode}）` : `${item.typeName}（${item.typeCode}）`
    },
    getTypeDepth(typeId, depth = 0) {
      const node = this.flatTypes.find((item) => item.typeId === typeId)
      if (!node || !node.typePid) return depth
      return this.getTypeDepth(node.typePid, depth + 1)
    },
    deviceIcon(name) {
      if (!name) return logo
      if (name.includes('塔吊')) return tajiImg
      if (name.includes('升降机')) return shengjiangjiImg
      if (name.includes('高支模')) return gaozhimoImg
      if (name.includes('基坑')) return shenjikengImg
      return logo
    },
    handleTypeChange(typeId) {
      const source = this.form.extraParams || {}
      if (typeId === 145) this.form.extraParams = defaultTowerParams(source)
      else if (typeId === 115) this.form.extraParams = defaultHoistParams(source)
      else this.form.extraParams = null
    },
    openAdd() {
      this.formMode = 'add'
      const form = createEmptyForm()
      form.sort = this.assets.reduce((max, item) => Math.max(max, Number(item.sort) || 0), 0) + 1
      // 若当前筛选的是叶子类型，新增时默认带入该类型
      const selectedNode = this.flatTypes.find((item) => item.typeId === this.selectedTypeId)
      if (selectedNode && (!selectedNode.children || !selectedNode.children.length)) {
        form.typeId = selectedNode.typeId
        if (form.typeId === 145) form.extraParams = defaultTowerParams()
        else if (form.typeId === 115) form.extraParams = defaultHoistParams()
      }
      this.form = form
      this.dialogVisible = true
      this.$nextTick(() => this.$refs.deviceForm?.clearValidate())
    },
    openEdit(row) {
      this.formMode = 'edit'
      const base = createEmptyForm()
      const merged = { ...base, ...JSON.parse(JSON.stringify(row)) }
      if (merged.typeId === 145) merged.extraParams = defaultTowerParams(row.extraParams || {})
      else if (merged.typeId === 115) merged.extraParams = defaultHoistParams(row.extraParams || {})
      else merged.extraParams = null
      merged.openStatus = Number(row.openStatus) === 1 ? 1 : 0
      merged.serviceTerm = Number(row.serviceTerm) || 0
      merged.original = Number(row.original) || 0
      merged.originalPre = Number(row.originalPre) || 0
      merged.sort = Number(row.sort) || 1
      merged.locationId = row.locationId !== null && row.locationId !== undefined ? Number(row.locationId) : null
      merged.typeId = row.typeId !== null && row.typeId !== undefined ? Number(row.typeId) : null
      this.form = merged
      this.dialogVisible = true
      this.$nextTick(() => this.$refs.deviceForm?.clearValidate())
    },
    buildPayload() {
      const payload = { ...this.form }
      ;['assetName', 'assetCode', 'brand', 'specification', 'model', 'factory', 'remarks', 'platformEqCode', 'planeCoordinatePc'].forEach((key) => {
        if (typeof payload[key] === 'string') payload[key] = payload[key].trim()
      })
      if (payload.typeId === 145) {
        const p = payload.extraParams || {}
        payload.extraParams = {
          forwardArmLength: String(p.forwardArmLength ?? 0),
          backwardArmLength: String(p.backwardArmLength ?? 0),
          ratedLoad: String(p.ratedLoad ?? 0),
          maxLoad: String(p.maxLoad ?? 0),
          maxHeight: String(p.maxHeight ?? 0),
          ratedMoment: String(p.ratedMoment ?? 0)
        }
      } else if (payload.typeId === 115) {
        const p = payload.extraParams || {}
        payload.extraParams = {
          ratedWeight: String(p.ratedWeight ?? '').trim(),
          basicHeight: String(p.basicHeight ?? '').trim(),
          ascendingSpeed: String(p.ascendingSpeed ?? '').trim(),
          ratedLoad: String(p.ratedLoad ?? '').trim(),
          cabinSize: String(p.cabinSize ?? '').trim(),
          maxAscendingHeight: String(p.maxAscendingHeight ?? '').trim()
        }
      } else {
        payload.extraParams = null
      }
      if (payload.assetId) {
        payload.extraParams = { ...(payload.extraParams || {}), id: payload.assetId }
      }
      return payload
    },
    submitDevice() {
      if (this.saving) return
      this.$refs.deviceForm.validate(async (valid) => {
        if (!valid) {
          this.$message.warning('请先完善表单中的必填项')
          return
        }
        this.saving = true
        try {
          const payload = this.buildPayload()
          if (this.formMode === 'add') delete payload.assetId
          const response = await addDevice(payload)
          if (response && response.code === 0) {
            this.$message.success(this.formMode === 'add' ? '设备新增成功' : '设备信息保存成功')
            this.dialogVisible = false
            await this.loadAssets()
          } else {
            this.$message.error(response?.msg || '保存失败')
          }
        } catch (error) {
          console.error('保存设备失败:', error)
        } finally {
          this.saving = false
        }
      })
    },
    async toggleOpenStatus(row, val) {
      if (this.switchingId) return
      this.switchingId = row.assetId
      try {
        const response = await addDevice({ assetId: row.assetId, openStatus: val ? 1 : 0 })
        if (response && response.code === 0) {
          row.openStatus = val ? 1 : 0
          this.$message.success(val ? `已启用「${row.assetName}」` : `已停用「${row.assetName}」`)
        } else {
          this.$message.error(response?.msg || '状态更新失败')
        }
      } catch (error) {
        console.error('更新启用状态失败:', error)
      } finally {
        this.switchingId = null
      }
    },
    openConnect(row) {
      this.connectForm = {
        assetId: row.assetId,
        assetName: row.assetName,
        assetCode: row.assetCode,
        platform: row.platform || 'platform1',
        platformEqCode: row.platformEqCode || '',
        planeCoordinatePc: row.planeCoordinatePc || '',
        openStatus: Number(row.openStatus) === 1 ? 1 : 0
      }
      this.connectVisible = true
      this.$nextTick(() => this.$refs.connectFormRef?.clearValidate())
    },
    saveConnect() {
      if (this.connecting) return
      this.$refs.connectFormRef.validate(async (valid) => {
        if (!valid) return
        this.connecting = true
        try {
          const payload = {
            assetId: this.connectForm.assetId,
            platform: this.connectForm.platform,
            platformEqCode: this.connectForm.platformEqCode.trim(),
            planeCoordinatePc: this.connectForm.planeCoordinatePc.trim(),
            openStatus: this.connectForm.openStatus
          }
          const response = await addDevice(payload)
          if (response && response.code === 0) {
            const row = this.assets.find((item) => item.assetId === this.connectForm.assetId)
            if (row) Object.assign(row, payload)
            this.$message.success('对接配置保存成功')
            this.connectVisible = false
          } else {
            this.$message.error(response?.msg || '对接配置保存失败')
          }
        } catch (error) {
          console.error('保存对接配置失败:', error)
        } finally {
          this.connecting = false
        }
      })
    },
    async handleDelete(row) {
      try {
        await this.$confirm(`确定删除设备「${row.assetName}（${row.assetCode}）」吗？删除后不可恢复。`, '删除确认', {
          confirmButtonText: '确认删除',
          cancelButtonText: '取消',
          type: 'warning',
          confirmButtonClass: 'el-button--danger'
        })
      } catch (e) {
        return
      }
      try {
        const response = await delDevice(row.assetId)
        if (response && response.code === 0) {
          this.$message.success('设备删除成功')
          await this.loadAssets()
        } else {
          this.$message.error(response?.msg || '删除失败')
        }
      } catch (error) {
        console.error('删除设备失败:', error)
      }
    }
  }
}
</script>

<style scoped>
.mgr-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.page-head h1 {
  margin: 0;
  font-size: 22px;
  font-weight: 800;
  color: #12304e;
  letter-spacing: 0.5px;
}
.page-head p {
  margin: 6px 0 0;
  font-size: 13px;
  color: #7f93a8;
}
.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}
.btn-primary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  height: 38px;
  padding: 0 17px;
  border: none;
  border-radius: 10px;
  background: linear-gradient(90deg, #1d4ed8, #2563eb 60%, #0ea5e9);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 10px 20px -10px rgba(37, 99, 235, 0.6);
  transition: transform 0.16s, filter 0.16s;
  white-space: nowrap;
}
.btn-primary svg,
.btn-ghost svg {
  width: 16px;
  height: 16px;
}
.btn-primary:hover:not(:disabled) {
  transform: translateY(-1px);
  filter: brightness(1.05);
}
.btn-primary:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
.btn-ghost {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  height: 38px;
  padding: 0 14px;
  border: 1px solid #d5e1ee;
  border-radius: 10px;
  background: #fff;
  color: #3c5670;
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.16s;
  white-space: nowrap;
}
.btn-ghost:hover:not(:disabled) {
  border-color: #9fbde0;
  background: #f4f8fd;
  color: #1d4ed8;
}
.btn-ghost:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.mgr-layout {
  display: grid;
  grid-template-columns: 242px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

/* 左侧类型 */
.type-panel {
  position: sticky;
  top: 78px;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e3ecf5;
  border-radius: 16px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  overflow: hidden;
  max-height: calc(100vh - 110px);
}
.type-head {
  padding: 16px 16px 10px;
}
.type-head h2 {
  margin: 0;
  font-size: 15px;
  font-weight: 800;
  color: #14314f;
}
.type-head span {
  display: block;
  margin-top: 3px;
  font-size: 11.5px;
  color: #8ea1b5;
}
.all-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 10px 6px;
  padding: 9px 10px;
  border-radius: 10px;
  cursor: pointer;
  color: #3d566f;
  transition: background 0.15s, color 0.15s;
}
.all-entry:hover {
  background: #f2f7fd;
}
.all-entry.active {
  background: linear-gradient(90deg, #e4f0ff, #eef6ff);
  color: #1659c7;
  box-shadow: inset 3px 0 0 #2563eb;
}
.all-icon {
  width: 20px;
  height: 20px;
  display: grid;
  place-items: center;
  color: #2563eb;
}
.all-icon svg {
  width: 18px;
  height: 18px;
}
.all-label {
  flex: 1;
  font-size: 13.5px;
  font-weight: 600;
}
.all-count {
  padding: 1px 7px;
  border-radius: 999px;
  background: #e8f1fd;
  color: #1d4ed8;
  font-size: 11px;
  font-weight: 700;
}
.type-tree {
  flex: 1;
  overflow-y: auto;
  padding: 2px 10px 10px;
  min-height: 160px;
  max-height: 430px;
}
.type-foot {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
  padding: 12px 12px 14px;
  border-top: 1px solid #edf3f9;
  background: #fafcff;
}
.foot-stat {
  text-align: center;
}
.foot-stat span {
  display: block;
  font-size: 10.5px;
  color: #8ca0b4;
  margin-bottom: 3px;
}
.foot-stat strong {
  font-size: 16px;
  font-weight: 800;
  color: #1b3a59;
  font-variant-numeric: tabular-nums;
}
.foot-stat strong.green { color: #0f9f6e; }
.foot-stat strong.gray { color: #7c8fa3; }

/* 右侧表格 */
.table-panel {
  min-width: 0;
  background: #fff;
  border: 1px solid #e3ecf5;
  border-radius: 16px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  overflow: hidden;
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  border-bottom: 1px solid #edf3f9;
  flex-wrap: wrap;
}
.toolbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  min-width: 0;
}
.search-box {
  display: flex;
  align-items: center;
  width: 288px;
  max-width: 100%;
  padding: 0 10px;
  height: 36px;
  border-radius: 10px;
  background: #f5f9fd;
  border: 1px solid #e3edf7;
  transition: all 0.16s;
}
.search-box:focus-within {
  background: #fff;
  border-color: #93c5fd;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}
.search-box svg {
  flex: none;
  width: 16px;
  height: 16px;
  color: #8da1b6;
}
.search-box input {
  flex: 1;
  min-width: 0;
  height: 34px;
  border: none;
  background: transparent;
  outline: none;
  padding: 0 8px;
  font-size: 13px;
  color: #24415f;
}
.search-box input::placeholder {
  color: #a3b3c4;
}
.clear-btn {
  border: none;
  background: #e3ecf6;
  color: #6e849b;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  line-height: 1;
  cursor: pointer;
  font-size: 13px;
}
.filter-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 30px;
  padding: 0 6px 0 11px;
  border-radius: 999px;
  background: #eaf3ff;
  border: 1px solid #cfe1fb;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 600;
}
.filter-chip button {
  width: 18px;
  height: 18px;
  border: none;
  border-radius: 50%;
  background: rgba(29, 78, 216, 0.12);
  color: #1d4ed8;
  line-height: 1;
  cursor: pointer;
}
.toolbar-right {
  font-size: 12.5px;
  color: #7e93a8;
  white-space: nowrap;
}
.toolbar-right strong {
  color: #1d4ed8;
  font-size: 14px;
}
.table-wrap {
  padding: 4px 10px 12px;
}
.table-wrap :deep(.el-table) {
  --el-table-border-color: #edf3f9;
  --el-table-row-hover-bg-color: #f6faff;
  border-radius: 10px;
}
.table-wrap :deep(.el-table th.el-table__cell) {
  padding: 10px 0;
  border-bottom: 1px solid #e8f0f8;
}
.table-wrap :deep(.el-table td.el-table__cell) {
  padding: 10px 0;
}
.table-wrap :deep(.el-table__inner-wrapper::before) {
  display: none;
}
.asset-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.asset-icon {
  flex: none;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: #eaf3ff;
}
.asset-icon.tone-1 { background: #e5faf3; }
.asset-icon.tone-2 { background: #fff3e2; }
.asset-icon.tone-3 { background: #f1ecff; }
.asset-icon img {
  width: 28px;
  height: 28px;
  border-radius: 6px;
}
.asset-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
  line-height: 1.35;
}
.asset-name {
  font-size: 13.5px;
  font-weight: 700;
  color: #17344f;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.asset-code {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-top: 2px;
  font-size: 11px;
  color: #8da0b4;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
}
.run-dot {
  display: inline-block;
  width: 5px;
  height: 5px;
  margin-left: 2px;
  border-radius: 50%;
  background: #9aa9b9;
}
.run-dot.on {
  background: #12a877;
}
.type-tag {
  display: inline-block;
  padding: 3px 9px;
  border-radius: 7px;
  background: #eef5ff;
  color: #2658a8;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}
.two-line {
  display: flex;
  flex-direction: column;
  gap: 2px;
  line-height: 1.35;
}
.main-line {
  font-weight: 600;
  color: #2c4763;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.sub-line {
  font-size: 11.5px;
  color: #8da0b4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.switch-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.on-text {
  font-size: 12px;
  font-weight: 600;
  color: #0f8a62;
}
.off-text {
  font-size: 12px;
  color: #8a9cb0;
}
.run-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 8px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 600;
  white-space: nowrap;
}
.run-badge i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.run-badge.running {
  color: #0f8a62;
  background: #e4f9f1;
}
.run-badge.stopped {
  color: #7d8fa3;
  background: #eff3f7;
}
.row-actions {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  white-space: nowrap;
}
.link-btn {
  padding: 3px 5px;
  border: none;
  background: transparent;
  color: #3d6fb8;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  border-radius: 5px;
  transition: background 0.15s, color 0.15s;
}
.link-btn:hover {
  background: #edf4ff;
  color: #1d4ed8;
}
.link-btn.primary {
  color: #1d4ed8;
}
.link-btn.danger {
  color: #d4473f;
}
.link-btn.danger:hover {
  background: #fff0ee;
  color: #c53030;
}
.split {
  width: 1px;
  height: 11px;
  background: #e1eaf4;
}
.table-empty {
  padding: 44px 0 50px;
  text-align: center;
  color: #90a2b5;
  font-size: 13px;
}
.empty-circle {
  width: 48px;
  height: 48px;
  margin: 0 auto 10px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #f1f6fb;
  color: #a7b9cb;
  font-size: 21px;
}

/* 弹窗内容 */
.device-form {
  padding: 0 2px;
}
.dialog-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 4px 0 14px;
}
.dialog-section-title:not(:first-child) {
  margin-top: 12px;
  padding-top: 16px;
  border-top: 1px dashed #e3edf7;
}
.sec-bar {
  width: 4px;
  height: 16px;
  border-radius: 4px;
  background: linear-gradient(180deg, #38bdf8, #2563eb);
}
.sec-bar.orange {
  background: linear-gradient(180deg, #fbbf24, #f59e0b);
}
.dialog-section-title h3 {
  margin: 0;
  font-size: 14px;
  font-weight: 800;
  color: #17344f;
}
.dialog-section-title p {
  margin: 0 0 0 4px;
  font-size: 11.5px;
  color: #91a3b6;
}
.form-grid {
  display: grid;
  gap: 2px 16px;
}
.form-grid.cols-3 {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}
.form-grid.cols-4 {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}
.device-form :deep(.el-form-item) {
  margin-bottom: 15px;
}
.device-form :deep(.el-form-item__label) {
  margin-bottom: 4px;
  padding-bottom: 0;
  line-height: 1.5;
  font-size: 12.5px;
  font-weight: 600;
  color: #36506b;
}
.device-form :deep(.el-input__wrapper),
.device-form :deep(.el-select__wrapper),
.connect-form :deep(.el-input__wrapper),
.connect-form :deep(.el-select__wrapper) {
  min-height: 38px;
  border-radius: 9px;
  background: #f9fbfe;
  box-shadow: 0 0 0 1px #dce7f2 inset;
}
.device-form :deep(.el-input__wrapper.is-focus),
.device-form :deep(.el-select__wrapper.is-focused),
.connect-form :deep(.el-input__wrapper.is-focus),
.connect-form :deep(.el-select__wrapper.is-focused) {
  background: #fff;
  box-shadow: 0 0 0 1.5px #3b82f6 inset, 0 0 0 3px rgba(59, 130, 246, 0.1);
}
.device-form :deep(.el-textarea__inner) {
  border-radius: 9px;
  background: #f9fbfe;
  box-shadow: 0 0 0 1px #dce7f2 inset;
  font-size: 13px;
}
.switch-field {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 38px;
  font-size: 12.5px;
  color: #71879d;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.connect-device {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 11px 14px;
  margin-bottom: 16px;
  border-radius: 10px;
  background: #f4f9ff;
  border: 1px solid #e1edf9;
}
.connect-device-name {
  font-size: 14px;
  font-weight: 700;
  color: #17344f;
}
.connect-device-code {
  font-size: 12px;
  color: #5d7a98;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
}
.connect-form :deep(.el-form-item) {
  margin-bottom: 16px;
}
.connect-form :deep(.el-form-item__label) {
  margin-bottom: 4px;
  padding-bottom: 0;
  font-size: 12.5px;
  font-weight: 600;
  color: #36506b;
}

@media (max-width: 1080px) {
  .mgr-layout {
    grid-template-columns: 1fr;
  }
  .type-panel {
    position: static;
    max-height: none;
  }
  .type-tree {
    max-height: 220px;
  }
}
@media (max-width: 760px) {
  .form-grid.cols-3,
  .form-grid.cols-4 {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 520px) {
  .form-grid.cols-3,
  .form-grid.cols-4 {
    grid-template-columns: 1fr;
  }
}
</style>

<style>
.device-dialog .el-dialog__header {
  margin-right: 0;
  padding: 18px 22px 14px;
  border-bottom: 1px solid #edf3f9;
}
.device-dialog .el-dialog__title {
  font-size: 16px;
  font-weight: 800;
  color: #14314f;
}
.device-dialog .el-dialog__body {
  max-height: 68vh;
  overflow-y: auto;
  padding: 18px 22px 6px;
}
.device-dialog .el-dialog__footer {
  padding: 12px 22px 16px;
  border-top: 1px solid #edf3f9;
}
</style>