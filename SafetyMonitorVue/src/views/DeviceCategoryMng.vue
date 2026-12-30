<template>
  <div class="mgr-page">
    <!-- 页面标题 -->
    <div class="page-head">
      <div>
        <h1>设备类型管理</h1>
        <p>维护平台设备分类树，支持多级类型的新增、编辑与删除</p>
      </div>
      <button type="button" class="btn-primary" @click="startAdd(null)">
        <svg viewBox="0 0 20 20" fill="none"><path d="M10 4.5v11M4.5 10h11" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
        新增顶级类型
      </button>
    </div>

    <div class="mgr-layout">
      <!-- 左侧树 -->
      <aside class="tree-panel">
        <div class="tree-head">
          <div>
            <h2>设备类型树</h2>
            <span class="tree-count">共 {{ totalCount }} 个类型 · {{ rootCount }} 个一级分类</span>
          </div>
        </div>
        <div class="tree-search">
          <svg viewBox="0 0 20 20" fill="none"><circle cx="9" cy="9" r="5.5" stroke="currentColor" stroke-width="1.6"/><path d="M13.5 13.5L17 17" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>
          <input v-model.trim="keyword" type="text" placeholder="搜索类型名称 / 编号" />
          <button v-if="keyword" type="button" class="clear-btn" @click="keyword = ''">×</button>
        </div>

        <div v-loading="loading" class="tree-body">
          <template v-if="filteredTree.length">
            <TreeItem
              v-for="node in filteredTree"
              :key="node.typeId"
              :node="node"
              :selected-id="selectedId"
              :expanded-ids="expandedIds"
              label-key="typeName"
              :can-delete="canDeleteNode"
              @select="handleSelect"
              @toggle="toggleExpand"
              @add="startAdd"
              @delete="handleDelete"
            />
          </template>
          <div v-else-if="!loading" class="tree-empty">
            <div class="empty-icon">∅</div>
            <p>{{ keyword ? '没有匹配的设备类型' : '暂无设备类型，请先新增' }}</p>
          </div>
        </div>

        <div class="tree-tip">
          <span class="tip-dot"></span>
          提示：含子类型的节点需先删除子项；鼠标悬停节点可快速新增 / 删除
        </div>
      </aside>

      <!-- 右侧表单 -->
      <section class="form-panel">
        <div class="form-head">
          <div>
            <div class="form-title-row">
              <h2>{{ formMode === 'add' ? '新增设备类型' : '编辑设备类型' }}</h2>
              <span class="mode-badge" :class="formMode">{{ formMode === 'add' ? '新增模式' : '编辑模式' }}</span>
            </div>
            <p>{{ formMode === 'add' ? '填写类型基础信息后保存，类型 ID 将由系统自动生成' : '修改设备类型信息，保存后将同步更新到类型树' }}</p>
          </div>
          <div v-if="formMode === 'edit' && selectedNode" class="current-id">
            类型 ID <strong>{{ selectedNode.typeId }}</strong>
          </div>
        </div>

        <div class="form-divider"></div>

        <el-form
          ref="typeForm"
          :model="form"
          :rules="rules"
          label-position="top"
          class="type-form"
          @submit.prevent="submitForm"
        >
          <div class="section-title">
            <span class="sec-index">01</span>
            <div>
              <h3>基础信息</h3>
              <p>设备类型的编码、名称与层级归属</p>
            </div>
          </div>

          <div class="form-grid">
            <el-form-item label="类型编号" prop="typeCode">
              <el-input v-model.trim="form.typeCode" placeholder="例如：TOWER、HOIST" maxlength="20" clearable />
            </el-form-item>
            <el-form-item label="类型名称" prop="typeName">
              <el-input v-model.trim="form.typeName" placeholder="例如：塔吊监测" maxlength="20" clearable />
            </el-form-item>
            <el-form-item label="上级设备类型" prop="typePid">
              <el-select v-model="form.typePid" placeholder="请选择上级类型" style="width: 100%" :disabled="formMode === 'add' && !form.typePid">
                <el-option :value="0" label="顶级类型（无上级）" />
                <el-option
                  v-for="item in parentOptions"
                  :key="item.typeId"
                  :value="item.typeId"
                  :label="item.typeName"
                  :disabled="formMode === 'edit' && (item.typeId === form.typeId || isDescendant(item.typeId, form.typeId))"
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
              <h3>页面说明</h3>
              <p>当前节点在业务系统中的使用方式</p>
            </div>
          </div>
          <div class="info-grid">
            <div class="info-item">
              <span class="info-label">节点类型</span>
              <span class="info-value">{{ form.typePid ? '子级设备类型' : '一级设备类型' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">子类型数量</span>
              <span class="info-value">{{ currentChildrenCount }} 个</span>
            </div>
            <div class="info-item">
              <span class="info-label">删除限制</span>
              <span class="info-value">{{ currentChildrenCount > 0 ? '存在子类型，暂不可删除' : form.typePid ? '可以删除' : '顶级类型不可删除' }}</span>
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
import { selectCateData, addMsg, delMsg } from '@/api/category'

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

export default {
  name: 'DeviceCategoryMng',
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
        typeId: null,
        typePid: 0,
        typeCode: '',
        typeName: '',
        sort: 1
      },
      rules: {
        typeCode: [
          { required: true, message: '请输入类型编号', trigger: 'blur' },
          { pattern: /^[A-Za-z0-9_-]{2,20}$/, message: '编号由 2-20 位字母、数字、下划线或短横线组成', trigger: 'blur' }
        ],
        typeName: [
          { required: true, message: '请输入类型名称', trigger: 'blur' },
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
      // 展示所有设备类型作为可选上级；新增顶级时下拉框禁用并固定为 0
      return this.flatList
    },
    filteredTree() {
      const kw = this.keyword.toLowerCase()
      if (!kw) return this.treeData
      const filterNodes = (nodes) => {
        const result = []
        for (const node of nodes || []) {
          const children = filterNodes(node.children)
          const hit = String(node.typeName || '').toLowerCase().includes(kw) || String(node.typeCode || '').toLowerCase().includes(kw)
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
        const data = await selectCateData()
        this.treeData = Array.isArray(data) ? data : []
        this.expandedIds = collectIds(this.treeData)
        const targetId = selectId ?? this.selectedId
        const target = this.flatList.find((item) => item.typeId === targetId)
        if (target) {
          this.selectNode(target)
        } else if (this.treeData.length) {
          this.selectNode(this.treeData[0])
        } else {
          this.startAdd(null)
        }
      } catch (error) {
        console.error('加载设备类型失败:', error)
      } finally {
        this.loading = false
      }
    },
    selectNode(node) {
      this.selectedId = node.typeId
      this.selectedNode = node
      this.formMode = 'edit'
      this.form = {
        typeId: node.typeId,
        typePid: Number(node.typePid) || 0,
        typeCode: node.typeCode || '',
        typeName: node.typeName || '',
        sort: Number(node.sort) || 1
      }
      this.$nextTick(() => this.$refs.typeForm?.clearValidate())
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
      const pid = parentNode ? parentNode.typeId : 0
      const siblings = parentNode ? parentNode.children || [] : this.treeData
      const maxSort = siblings.reduce((max, item) => Math.max(max, Number(item.sort) || 0), 0)
      if (parentNode) {
        this.selectedId = parentNode.typeId
        this.selectedNode = parentNode
        const next = new Set(this.expandedIds)
        next.add(parentNode.typeId)
        this.expandedIds = next
      }
      this.formMode = 'add'
      this.form = {
        typeId: null,
        typePid: pid,
        typeCode: '',
        typeName: '',
        sort: maxSort + 1
      }
      this.$nextTick(() => this.$refs.typeForm?.clearValidate())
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
    isDescendant(candidateId, ancestorId) {
      const stack = [...(this.flatList.find((item) => item.typeId === ancestorId)?.children || [])]
      while (stack.length) {
        const node = stack.pop()
        if (node.typeId === candidateId) return true
        if (node.children?.length) stack.push(...node.children)
      }
      return false
    },
    canDeleteNode(node) {
      return !(node.children && node.children.length)
    },
    submitForm() {
      if (this.saving) return
      this.$refs.typeForm.validate(async (valid) => {
        if (!valid) return
        this.saving = true
        try {
          const payload = {
            typePid: Number(this.form.typePid) || 0,
            typeCode: String(this.form.typeCode).trim(),
            typeName: String(this.form.typeName).trim(),
            sort: String(this.form.sort)
          }
          if (this.formMode === 'edit') payload.typeId = this.form.typeId
          const response = await addMsg(payload)
          if (response && response.code === 0) {
            const savedId = response.data?.typeId || this.form.typeId
            this.$message.success(this.formMode === 'add' ? '设备类型新增成功' : '设备类型保存成功')
            await this.loadTree(savedId)
          } else {
            this.$message.error(response?.msg || '保存失败')
          }
        } catch (error) {
          console.error('保存设备类型失败:', error)
        } finally {
          this.saving = false
        }
      })
    },
    async handleDelete(node) {
      if (node.children?.length) {
        this.$message.warning('该类型下存在子类型，请先删除子项')
        return
      }
      try {
        await this.$confirm(`确定删除设备类型「${node.typeName}」吗？删除后不可恢复。`, '删除确认', {
          confirmButtonText: '确认删除',
          cancelButtonText: '取消',
          type: 'warning',
          confirmButtonClass: 'el-button--danger'
        })
      } catch (e) {
        return
      }
      try {
        const response = await delMsg(node.typeId)
        if (response && response.code === 0) {
          this.$message.success('删除成功')
          if (this.selectedId === node.typeId) {
            this.selectedId = null
            this.selectedNode = null
          }
          await this.loadTree()
        } else {
          this.$message.error(response?.msg || '删除失败')
        }
      } catch (error) {
        console.error('删除设备类型失败:', error)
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
  background: linear-gradient(90deg, #1d4ed8, #2563eb 60%, #0ea5e9);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 10px 20px -10px rgba(37, 99, 235, 0.6);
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
  box-shadow: 0 14px 24px -10px rgba(37, 99, 235, 0.65);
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
  border-color: #9fbde0;
  background: #f4f8fd;
  color: #1d4ed8;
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
  color: #1d4ed8;
}

.mgr-layout {
  display: grid;
  grid-template-columns: 348px minmax(0, 1fr);
  gap: 18px;
  align-items: stretch;
}

/* 树面板 */
.tree-panel {
  display: flex;
  flex-direction: column;
  min-height: 600px;
  max-height: calc(100vh - 160px);
  background: #fff;
  border: 1px solid #e3ecf5;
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
  background: #f4f8fc;
  border: 1px solid #e5eef8;
  transition: border-color 0.16s, box-shadow 0.16s;
}
.tree-search:focus-within {
  border-color: #93c5fd;
  background: #fff;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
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
  border-top: 1px solid #edf3f9;
  background: #fafcff;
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
  background: #60a5fa;
}

/* 表单面板 */
.form-panel {
  background: #fff;
  border: 1px solid #e3ecf5;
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
  color: #1d4ed8;
  background: #e8f1ff;
}
.mode-badge.add {
  color: #0f766e;
  background: #dcfaf2;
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
  background: #f3f8fd;
  border: 1px solid #e1edf8;
  font-size: 12px;
  color: #748aa1;
}
.current-id strong {
  color: #1d4ed8;
  font-size: 13px;
}
.form-divider {
  height: 1px;
  margin: 18px 0 20px;
  background: linear-gradient(90deg, #e6eef7, transparent);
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
  background: #eaf3ff;
  color: #2563eb;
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
.type-form :deep(.el-form-item__label) {
  margin-bottom: 4px;
  padding-bottom: 0;
  font-size: 13px;
  font-weight: 600;
  color: #314b66;
  line-height: 1.5;
}
.type-form :deep(.el-input__wrapper) {
  min-height: 40px;
  border-radius: 9px;
  background: #f9fbfe;
  box-shadow: 0 0 0 1px #dbe6f2 inset;
}
.type-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px #3b82f6 inset, 0 0 0 3px rgba(59, 130, 246, 0.1);
}
.type-form :deep(.el-form-item) {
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
  background: #f7faff;
  border: 1px solid #e8f0f9;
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
  border-top: 1px solid #eef4fa;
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