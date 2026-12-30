<template>
  <div class="mgr-page">
    <div class="page-head">
      <div>
        <h1>设备位置管理</h1>
        <p>维护施工现场区域位置树，为设备安装位置与监测点位提供统一归属</p>
      </div>
      <button type="button" class="btn-primary" @click="startAdd(null)">
        <svg viewBox="0 0 20 20" fill="none"><path d="M10 4.5v11M4.5 10h11" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
        新增顶级位置
      </button>
    </div>

    <div class="mgr-layout">
      <!-- 左侧树 -->
      <aside class="tree-panel">
        <div class="tree-head">
          <div>
            <h2>设备位置树</h2>
            <span class="tree-count">共 {{ totalCount }} 个位置区域 · {{ rootCount }} 个工地</span>
          </div>
        </div>
        <div class="tree-search">
          <svg viewBox="0 0 20 20" fill="none"><circle cx="9" cy="9" r="5.5" stroke="currentColor" stroke-width="1.6"/><path d="M13.5 13.5L17 17" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>
          <input v-model.trim="keyword" type="text" placeholder="搜索位置名称 / 位置编号" />
          <button v-if="keyword" type="button" class="clear-btn" @click="keyword = ''">×</button>
        </div>

        <div v-loading="loading" class="tree-body">
          <template v-if="filteredTree.length">
            <TreeItem
              v-for="node in filteredTree"
              :key="node.locationId"
              :node="node"
              :selected-id="selectedId"
              :expanded-ids="expandedIds"
              label-key="locationName"
              :can-delete="canDeleteNode"
              @select="handleSelect"
              @toggle="toggleExpand"
              @add="startAdd"
              @delete="handleDelete"
            />
          </template>
          <div v-else-if="!loading" class="tree-empty">
            <div class="empty-icon">∅</div>
            <p>{{ keyword ? '没有匹配的设备位置' : '暂无设备位置，请先新增' }}</p>
          </div>
        </div>

        <div class="tree-tip">
          <span class="tip-dot"></span>
          提示：含子区域或已绑定设备的位置不可删除，需先清空子项或调整设备位置
        </div>
      </aside>

      <!-- 右侧表单 -->
      <section class="form-panel">
        <div class="form-head">
          <div>
            <div class="form-title-row">
              <h2>{{ formMode === 'add' ? '新增设备位置' : '编辑设备位置' }}</h2>
              <span class="mode-badge" :class="formMode">{{ formMode === 'add' ? '新增模式' : '编辑模式' }}</span>
            </div>
            <p>{{ formMode === 'add' ? '填写位置基础信息后保存，位置 ID 将由系统自动生成' : '修改位置区域信息，保存后将同步更新到位置树' }}</p>
          </div>
          <div v-if="formMode === 'edit' && selectedNode" class="current-id">
            位置 ID <strong>{{ selectedNode.locationId }}</strong>
          </div>
        </div>

        <div class="form-divider"></div>

        <el-form
          ref="locationForm"
          :model="form"
          :rules="rules"
          label-position="top"
          class="location-form"
          @submit.prevent="submitForm"
        >
          <div class="section-title">
            <span class="sec-index">01</span>
            <div>
              <h3>基础信息</h3>
              <p>位置区域的编码、名称与上级归属</p>
            </div>
          </div>

          <div class="form-grid">
            <el-form-item label="位置编号" prop="locationCode">
              <el-input v-model.trim="form.locationCode" placeholder="例如：BLD-01、CRANE-ZONE" maxlength="20" clearable />
            </el-form-item>
            <el-form-item label="位置名称" prop="locationName">
              <el-input v-model.trim="form.locationName" placeholder="例如：1#楼施工区" maxlength="20" clearable />
            </el-form-item>
            <el-form-item label="上级设备位置" prop="locationPid">
              <el-select v-model="form.locationPid" placeholder="请选择上级位置" style="width: 100%" :disabled="formMode === 'add' && !form.locationPid">
                <el-option :value="0" label="顶级位置（无上级）" />
                <el-option
                  v-for="item in parentOptions"
                  :key="item.locationId"
                  :value="item.locationId"
                  :label="formatPath(item)"
                  :disabled="formMode === 'edit' && (item.locationId === form.locationId || isDescendant(item.locationId, form.locationId))"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="排序号" prop="sort">
              <el-input-number v-model="form.sort" :min="1" :max="999" controls-position="right" style="width: 100%" />
            </el-form-item>
          </div>

          <div class="section-title second">
            <span class="sec-index">02</span>
            <div>
              <h3>层级说明</h3>
              <p>当前位置节点在设备管理中的使用情况</p>
            </div>
          </div>
          <div class="info-grid">
            <div class="info-item">
              <span class="info-label">节点层级</span>
              <span class="info-value">{{ form.locationPid ? '子级施工区域' : '一级工地位置' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">子区域数量</span>
              <span class="info-value">{{ currentChildrenCount }} 个</span>
            </div>
            <div class="info-item">
              <span class="info-label">删除限制</span>
              <span class="info-value">{{ currentChildrenCount > 0 ? '存在子区域，暂不可删除' : form.locationPid ? '可删除，绑定设备时会被拦截' : '顶级位置不可删除' }}</span>
            </div>
          </div>

          <div class="form-actions">
            <button type="button" class="btn-primary lg" :disabled="saving" @click="submitForm">
              {{ saving ? '保存中...' : formMode === 'add' ? '保存新增' : '保存修改' }}
            </button>
            <button type="button" class="btn-ghost lg" :disabled="saving" @click="resetForm">重置</button>
            <button v-if="formMode === 'add'" type="button" class="btn-text" @click="cancelAdd">取消新增</button>
          </div>
        </el-form>
      </section>
    </div>
  </div>
</template>

<script>
import TreeItem from '@/components/TreeItem.vue'
import { selectLocatData, addMsg, delMsg } from '@/api/location'

function flattenTree(nodes, out = []) {
  for (const node of nodes || []) {
    out.push(node)
    if (node.children?.length) flattenTree(node.children, out)
  }
  return out
}

function collectIds(nodes, out = new Set()) {
  for (const node of nodes || []) {
    out.add(node.locationId)
    if (node.children?.length) collectIds(node.children, out)
  }
  return out
}

export default {
  name: 'DeviceLocationMng',
  components: { TreeItem },
  data() {
    return {
      loading: false,
      saving: false,
      keyword: '',
      treeData: [],
      expandedIds: new Set(),
      selectedId: null,
      selectedNode: null,
      formMode: 'edit',
      form: {
        locationId: null,
        locationPid: 0,
        locationCode: '',
        locationName: '',
        sort: 1
      },
      rules: {
        locationCode: [
          { required: true, message: '请输入位置编号', trigger: 'blur' },
          { pattern: /^[A-Za-z0-9_-]{2,20}$/, message: '编号由 2-20 位字母、数字、下划线或短横线组成', trigger: 'blur' }
        ],
        locationName: [
          { required: true, message: '请输入位置名称', trigger: 'blur' },
          { min: 2, max: 20, message: '名称长度需为 2-20 个字符', trigger: 'blur' }
        ],
        sort: [{ required: true, message: '请输入排序号', trigger: 'change' }]
      }
    }
  },
  computed: {
    flatList() {
      return flattenTree(this.treeData)
    },
    totalCount() {
      return this.flatList.length
    },
    rootCount() {
      return this.treeData.length
    },
    parentOptions() {
      return this.flatList
    },
    filteredTree() {
      const kw = this.keyword.toLowerCase()
      if (!kw) return this.treeData
      const filterNodes = (nodes) => {
        const result = []
        for (const node of nodes || []) {
          const children = filterNodes(node.children)
          const hit = String(node.locationName || '').toLowerCase().includes(kw) || String(node.locationCode || '').toLowerCase().includes(kw)
          if (hit || children.length) {
            result.push({ ...node, children })
          }
        }
        return result
      }
      return filterNodes(this.treeData)
    },
    currentChildrenCount() {
      if (!this.selectedNode || this.formMode === 'add') return 0
      return this.selectedNode.children?.length || 0
    }
  },
  mounted() {
    this.loadTree()
  },
  methods: {
    async loadTree(selectId = null) {
      this.loading = true
      try {
        const data = await selectLocatData()
        this.treeData = Array.isArray(data) ? data : []
        this.expandedIds = collectIds(this.treeData)
        const targetId = selectId ?? this.selectedId
        const target = this.flatList.find((item) => item.locationId === targetId)
        if (target) {
          this.selectNode(target)
        } else if (this.treeData.length) {
          this.selectNode(this.treeData[0])
        } else {
          this.startAdd(null)
        }
      } catch (error) {
        console.error('加载设备位置失败:', error)
      } finally {
        this.loading = false
      }
    },
    selectNode(node) {
      this.selectedId = node.locationId
      this.selectedNode = node
      this.formMode = 'edit'
      this.form = {
        locationId: node.locationId,
        locationPid: Number(node.locationPid) || 0,
        locationCode: node.locationCode || '',
        locationName: node.locationName || '',
        sort: Number(node.sort) || 1
      }
      this.$nextTick(() => this.$refs.locationForm?.clearValidate())
    },
    handleSelect(node) {
      this.selectNode(node)
    },
    toggleExpand(id) {
      const next = new Set(this.expandedIds)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      this.expandedIds = next
    },
    startAdd(parentNode) {
      const pid = parentNode ? parentNode.locationId : 0
      const siblings = parentNode ? parentNode.children || [] : this.treeData
      const maxSort = siblings.reduce((max, item) => Math.max(max, Number(item.sort) || 0), 0)
      if (parentNode) {
        this.selectedId = parentNode.locationId
        this.selectedNode = parentNode
        const next = new Set(this.expandedIds)
        next.add(parentNode.locationId)
        this.expandedIds = next
      }
      this.formMode = 'add'
      this.form = {
        locationId: null,
        locationPid: pid,
        locationCode: '',
        locationName: '',
        sort: maxSort + 1
      }
      this.$nextTick(() => this.$refs.locationForm?.clearValidate())
    },
    cancelAdd() {
      if (this.selectedNode) {
        this.selectNode(this.selectedNode)
      } else if (this.treeData.length) {
        this.selectNode(this.treeData[0])
      }
    },
    resetForm() {
      if (this.formMode === 'add') {
        this.startAdd(this.selectedNode)
      } else if (this.selectedNode) {
        this.selectNode(this.selectedNode)
      }
      this.$message.info('已重置表单内容')
    },
    formatPath(item) {
      const parent = this.flatList.find((node) => node.locationId === item.locationPid)
      return parent ? `${parent.locationName} / ${item.locationName}` : item.locationName
    },
    isDescendant(candidateId, ancestorId) {
      const stack = [...(this.flatList.find((item) => item.locationId === ancestorId)?.children || [])]
      while (stack.length) {
        const node = stack.pop()
        if (node.locationId === candidateId) return true
        if (node.children?.length) stack.push(...node.children)
      }
      return false
    },
    canDeleteNode(node) {
      return !(node.children && node.children.length)
    },
    submitForm() {
      if (this.saving) return
      this.$refs.locationForm.validate(async (valid) => {
        if (!valid) return
        this.saving = true
        try {
          const payload = {
            locationPid: Number(this.form.locationPid) || 0,
            locationCode: String(this.form.locationCode).trim(),
            locationName: String(this.form.locationName).trim(),
            sort: String(this.form.sort)
          }
          if (this.formMode === 'edit') payload.locationId = this.form.locationId
          const response = await addMsg(payload)
          if (response && response.code === 0) {
            const savedId = response.data?.locationId || this.form.locationId
            this.$message.success(this.formMode === 'add' ? '设备位置新增成功' : '设备位置保存成功')
            await this.loadTree(savedId)
          } else {
            this.$message.error(response?.msg || '保存失败')
          }
        } catch (error) {
          console.error('保存设备位置失败:', error)
        } finally {
          this.saving = false
        }
      })
    },
    async handleDelete(node) {
      if (node.children?.length) {
        this.$message.warning('该位置下存在子区域，请先删除子项')
        return
      }
      try {
        await this.$confirm(`确定删除设备位置「${node.locationName}」吗？若该位置下已绑定设备将无法删除。`, '删除确认', {
          confirmButtonText: '确认删除',
          cancelButtonText: '取消',
          type: 'warning',
          confirmButtonClass: 'el-button--danger'
        })
      } catch (e) {
        return
      }
      try {
        const response = await delMsg(node.locationId)
        if (response && response.code === 0) {
          this.$message.success('删除成功')
          if (this.selectedId === node.locationId) {
            this.selectedId = null
            this.selectedNode = null
          }
          await this.loadTree()
        } else {
          this.$message.error(response?.msg || '删除失败')
        }
      } catch (error) {
        console.error('删除设备位置失败:', error)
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
.btn-primary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  padding: 10px 18px;
  border: none;
  border-radius: 10px;
  background: linear-gradient(90deg, #0f766e, #0d9488 55%, #14b8a6);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 10px 20px -10px rgba(13, 148, 136, 0.55);
  transition: transform 0.16s, box-shadow 0.16s, filter 0.16s;
  white-space: nowrap;
}
.btn-primary svg {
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
.btn-primary.lg,
.btn-ghost.lg {
  min-width: 118px;
  height: 42px;
  padding: 0 22px;
  font-size: 14px;
}
.btn-ghost {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border: 1px solid #d3e0ee;
  border-radius: 10px;
  background: #fff;
  color: #3c5670;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.16s;
}
.btn-ghost:hover:not(:disabled) {
  border-color: #9fd6ce;
  background: #f2fbf9;
  color: #0f766e;
}
.btn-text {
  border: none;
  background: transparent;
  color: #7a8fa5;
  font-size: 13.5px;
  cursor: pointer;
  padding: 8px 6px;
}
.btn-text:hover {
  color: #0f766e;
}

.mgr-layout {
  display: grid;
  grid-template-columns: 348px minmax(0, 1fr);
  gap: 18px;
  align-items: stretch;
}

.tree-panel {
  display: flex;
  flex-direction: column;
  min-height: 600px;
  max-height: calc(100vh - 160px);
  background: #fff;
  border: 1px solid #e0edf1;
  border-radius: 16px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  overflow: hidden;
}
.tree-head {
  padding: 18px 18px 12px;
}
.tree-head h2 {
  margin: 0;
  font-size: 15.5px;
  font-weight: 800;
  color: #14314f;
}
.tree-count {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: #8b9eb2;
}
.tree-search {
  position: relative;
  display: flex;
  align-items: center;
  margin: 0 14px 10px;
  padding: 0 11px;
  border-radius: 10px;
  background: #f4faf9;
  border: 1px solid #e3f0ee;
  transition: border-color 0.16s, box-shadow 0.16s;
}
.tree-search:focus-within {
  border-color: #5eead4;
  background: #fff;
  box-shadow: 0 0 0 3px rgba(20, 184, 166, 0.1);
}
.tree-search svg {
  width: 16px;
  height: 16px;
  color: #8da1b6;
  flex: none;
}
.tree-search input {
  flex: 1;
  min-width: 0;
  height: 36px;
  padding: 0 8px;
  border: none;
  background: transparent;
  outline: none;
  font-size: 13px;
  color: #24415f;
}
.tree-search input::placeholder {
  color: #a1b2c4;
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
.tree-body {
  flex: 1;
  overflow-y: auto;
  padding: 4px 10px 12px;
}
.tree-empty {
  padding: 54px 10px;
  text-align: center;
  color: #94a6b9;
  font-size: 13px;
}
.empty-icon {
  width: 46px;
  height: 46px;
  margin: 0 auto 10px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #f1f6fb;
  color: #a9bbcd;
  font-size: 20px;
}
.tree-tip {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 11px 16px;
  border-top: 1px solid #edf5f4;
  background: #fafefd;
  font-size: 11.5px;
  line-height: 1.6;
  color: #8195aa;
}
.tip-dot {
  flex: none;
  width: 6px;
  height: 6px;
  margin-top: 5px;
  border-radius: 50%;
  background: #14b8a6;
}

.form-panel {
  background: #fff;
  border: 1px solid #e0edf1;
  border-radius: 16px;
  padding: 22px 26px 24px;
  box-shadow: 0 12px 30px -26px rgba(15, 45, 74, 0.45);
  min-width: 0;
}
.form-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.form-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.form-head h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 800;
  color: #14314f;
}
.mode-badge {
  padding: 3px 9px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}
.mode-badge.edit {
  color: #0f766e;
  background: #dcfaf5;
}
.mode-badge.add {
  color: #b45309;
  background: #fff1dc;
}
.form-head p {
  margin: 6px 0 0;
  font-size: 12.5px;
  color: #8a9eb3;
}
.current-id {
  flex: none;
  padding: 6px 12px;
  border-radius: 8px;
  background: #f2fbfa;
  border: 1px solid #dcf1ee;
  font-size: 12px;
  color: #748aa1;
}
.current-id strong {
  color: #0f766e;
  font-size: 13px;
}
.form-divider {
  height: 1px;
  margin: 18px 0 20px;
  background: linear-gradient(90deg, #e2f1ef, transparent);
}
.section-title {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}
.section-title.second {
  margin-top: 8px;
}
.sec-index {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: #e3f8f5;
  color: #0f766e;
  font-size: 11px;
  font-weight: 800;
}
.section-title h3 {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  color: #1b3a59;
  line-height: 1.3;
}
.section-title p {
  margin: 2px 0 0;
  font-size: 11.5px;
  color: #91a3b6;
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 4px 22px;
}
.location-form :deep(.el-form-item__label) {
  margin-bottom: 4px;
  padding-bottom: 0;
  font-size: 13px;
  font-weight: 600;
  color: #314b66;
  line-height: 1.5;
}
.location-form :deep(.el-input__wrapper) {
  min-height: 40px;
  border-radius: 9px;
  background: #f9fcfc;
  box-shadow: 0 0 0 1px #d9e8e8 inset;
}
.location-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px #14b8a6 inset, 0 0 0 3px rgba(20, 184, 166, 0.1);
}
.location-form :deep(.el-form-item) {
  margin-bottom: 16px;
}
.info-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}
.info-item {
  padding: 12px 14px;
  border-radius: 11px;
  background: #f7fcfc;
  border: 1px solid #e5f2f1;
}
.info-label {
  display: block;
  font-size: 11.5px;
  color: #8ca0b4;
  margin-bottom: 5px;
}
.info-value {
  font-size: 13px;
  font-weight: 600;
  color: #264460;
  line-height: 1.45;
}
.form-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 26px;
  padding-top: 20px;
  border-top: 1px solid #eef6f5;
}

@media (max-width: 1020px) {
  .mgr-layout {
    grid-template-columns: 1fr;
  }
  .tree-panel {
    max-height: 380px;
    min-height: 300px;
  }
}
@media (max-width: 620px) {
  .form-grid,
  .info-grid {
    grid-template-columns: 1fr;
  }
  .form-panel {
    padding: 18px;
  }
}
</style>