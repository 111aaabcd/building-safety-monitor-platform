<template>
  <div class="tree-node">
    <div
      class="tree-row"
      :class="{ active: selectedId === nodeId }"
      :data-node-id="nodeId"
      @click="$emit('select', node)"
    >
      <button
        v-if="hasChildren"
        type="button"
        class="chevron-btn"
        :class="{ expanded: isExpanded }"
        :aria-label="isExpanded ? '收起' : '展开'"
        @click.stop="$emit('toggle', nodeId)"
      >
        <svg viewBox="0 0 16 16" fill="none"><path d="M4 6l4 4 4-4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>
      </button>
      <span v-else class="chevron-placeholder"></span>

      <span class="node-icon" :class="{ folder: hasChildren }">
        <svg v-if="hasChildren" viewBox="0 0 20 20" fill="none">
          <path d="M2.5 5.5A1.5 1.5 0 014 4h3.7l1.6 2H16a1.5 1.5 0 011.5 1.5v7A1.5 1.5 0 0116 16H4a1.5 1.5 0 01-1.5-1.5v-9z" fill="currentColor" opacity=".18"/>
          <path d="M2.5 5.5A1.5 1.5 0 014 4h3.7l1.6 2H16a1.5 1.5 0 011.5 1.5v7A1.5 1.5 0 0116 16H4a1.5 1.5 0 01-1.5-1.5v-9z" stroke="currentColor" stroke-width="1.4" stroke-linejoin="round"/>
        </svg>
        <svg v-else viewBox="0 0 20 20" fill="none">
          <circle cx="10" cy="10" r="3" fill="currentColor" opacity=".24"/>
          <circle cx="10" cy="10" r="3" stroke="currentColor" stroke-width="1.4"/>
        </svg>
      </span>

      <span class="node-label" :title="nodeLabel">{{ nodeLabel }}</span>

      <span class="node-actions">
        <button v-if="showAdd" type="button" class="act-btn add" @click.stop="$emit('add', node)">+ 新增</button>
        <button v-if="showDelete && canDeleteNode" type="button" class="act-btn del" @click.stop="$emit('delete', node)">删除</button>
      </span>
    </div>

    <div v-if="hasChildren && isExpanded" class="tree-children">
      <TreeItem
        v-for="child in children"
        :key="child.id ?? child.typeId ?? child.locationId"
        :node="child"
        :selected-id="selectedId"
        :expanded-ids="expandedIds"
        :show-add="showAdd"
        :show-delete="showDelete"
        :can-delete="canDelete"
        :label-key="labelKey"
        @select="$emit('select', $event)"
        @toggle="$emit('toggle', $event)"
        @add="$emit('add', $event)"
        @delete="$emit('delete', $event)"
      />
    </div>
  </div>
</template>

<script>
export default {
  name: 'TreeItem',
  props: {
    node: { type: Object, required: true },
    selectedId: { type: [Number, String], default: null },
    expandedIds: { type: Object, required: true },
    showAdd: { type: Boolean, default: true },
    showDelete: { type: Boolean, default: true },
    canDelete: { type: Function, default: null },
    labelKey: { type: String, default: 'label' }
  },
  emits: ['select', 'toggle', 'add', 'delete'],
  computed: {
    nodeId() {
      return this.node.id ?? this.node.typeId ?? this.node.locationId
    },
    parentId() {
      return this.node.parentId ?? this.node.typePid ?? this.node.locationPid ?? 0
    },
    children() {
      return Array.isArray(this.node.children) ? this.node.children : []
    },
    hasChildren() {
      return this.children.length > 0
    },
    isExpanded() {
      return this.expandedIds.has(this.nodeId)
    },
    nodeLabel() {
      return this.node[this.labelKey] || this.node.typeName || this.node.locationName || this.node.name || '未命名节点'
    },
    canDeleteNode() {
      // 根节点（父 ID 为 0）不展示删除按钮；含子节点的节点也不展示，形成前端子项保护
      if (!this.parentId) return false
      if (this.hasChildren) return false
      if (typeof this.canDelete === 'function') return this.canDelete(this.node)
      return true
    }
  }
}
</script>

<style scoped>
.tree-node {
  width: 100%;
}
.tree-row {
  position: relative;
  display: flex;
  align-items: center;
  gap: 6px;
  min-height: 40px;
  padding: 4px 10px 4px 4px;
  margin: 2px 0;
  border-radius: 10px;
  cursor: pointer;
  color: #3b5069;
  transition: background 0.16s ease, color 0.16s ease;
}
.tree-row:hover {
  background: #f2f7fd;
  color: #1e3a5f;
}
.tree-row.active {
  background: linear-gradient(90deg, #e4f0ff, #eef6ff);
  color: #1659c7;
  box-shadow: inset 3px 0 0 #2563eb;
}
.tree-row.active .node-label {
  color: #1659c7;
  font-weight: 700;
}
.chevron-btn {
  flex: none;
  width: 22px;
  height: 22px;
  display: grid;
  place-items: center;
  padding: 0;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: #8ba0b7;
  cursor: pointer;
  transition: background 0.16s, transform 0.18s;
}
.chevron-btn:hover {
  background: #e3edf9;
  color: #2563eb;
}
.chevron-btn svg {
  width: 14px;
  height: 14px;
  transform: rotate(-90deg);
  transition: transform 0.18s ease;
}
.chevron-btn.expanded svg {
  transform: rotate(0deg);
}
.chevron-placeholder {
  flex: none;
  width: 22px;
  height: 22px;
}
.node-icon {
  flex: none;
  width: 22px;
  height: 22px;
  display: grid;
  place-items: center;
  color: #7f97b1;
}
.node-icon.folder {
  color: #e2a03f;
}
.node-icon svg {
  width: 19px;
  height: 19px;
}
.node-label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13.5px;
  line-height: 1.4;
}
.node-actions {
  flex: none;
  display: inline-flex;
  gap: 4px;
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.16s ease;
}
.tree-row:hover .node-actions,
.tree-row.active .node-actions {
  opacity: 1;
  pointer-events: auto;
}
.act-btn {
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 11.5px;
  line-height: 1.4;
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.15s;
}
.act-btn.add {
  color: #1d63d8;
  background: #e8f1ff;
  border-color: #c9ddff;
}
.act-btn.add:hover {
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
}
.act-btn.del {
  color: #c23934;
  background: #fff1f0;
  border-color: #ffd4d1;
}
.act-btn.del:hover {
  background: #e5484d;
  border-color: #e5484d;
  color: #fff;
}
.tree-children {
  margin-left: 15px;
  padding-left: 8px;
  border-left: 1px dashed #d3e1f0;
}
</style>