<template>
  <div class="biz-pager">
    <div class="biz-pager-summary">
      共 <strong>{{ total }}</strong> 条记录，每页 {{ pageSize }} 条
    </div>
    <div class="biz-pager-actions">
      <button
        type="button"
        class="biz-pager-btn"
        :disabled="currentPage <= 1 || totalPages <= 0"
        aria-label="上一页"
        @click="go(currentPage - 1)"
      >
        <svg viewBox="0 0 24 24" fill="none"><path d="M15 19l-7-7 7-7" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
      </button>

      <template v-for="page in visiblePages" :key="page">
        <span v-if="page === '...'" class="biz-pager-ellipsis">...</span>
        <button
          v-else
          type="button"
          class="biz-pager-num"
          :class="{ active: page === currentPage }"
          :aria-current="page === currentPage ? 'page' : undefined"
          @click="go(page)"
        >
          {{ page }}
        </button>
      </template>

      <button
        type="button"
        class="biz-pager-btn"
        :disabled="currentPage >= totalPages || totalPages <= 0"
        aria-label="下一页"
        @click="go(currentPage + 1)"
      >
        <svg viewBox="0 0 24 24" fill="none"><path d="M9 5l7 7-7 7" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  currentPage: { type: Number, default: 1 },
  pageSize: { type: Number, default: 10 },
  total: { type: Number, default: 0 },
  totalPages: { type: Number, default: 0 }
})
const emit = defineEmits(['change'])

// 与任务书一致的页码算法：总页数 <= 7 全部展示，否则保留首尾与当前页附近页码
const visiblePages = computed(() => {
  const pages = []
  const current = props.currentPage
  const total = props.totalPages
  if (total <= 0) return pages
  if (total <= 7) {
    for (let i = 1; i <= total; i++) pages.push(i)
    return pages
  }
  if (current <= 4) {
    for (let i = 1; i <= 5; i++) pages.push(i)
    pages.push('...')
    pages.push(total)
  } else if (current >= total - 3) {
    pages.push(1)
    pages.push('...')
    for (let i = total - 4; i <= total; i++) pages.push(i)
  } else {
    pages.push(1)
    pages.push('...')
    for (let i = current - 1; i <= current + 1; i++) pages.push(i)
    pages.push('...')
    pages.push(total)
  }
  return pages
})

function go(page) {
  if (typeof page !== 'number') return
  if (page < 1 || page > props.totalPages) return
  if (page === props.currentPage) return
  emit('change', page)
}
</script>