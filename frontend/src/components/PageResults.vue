<script setup>
defineProps({ list: { type: Object, required: true }, empty: { type: String, default: '没有符合条件的记录' } })
</script>

<template>
  <div v-loading="list.loading.value" class="results">
    <el-alert v-if="list.error.value" :title="list.error.value" type="error" show-icon :closable="false" class="table-alert" />
    <el-button v-if="list.error.value" plain size="small" @click="list.load">重新加载</el-button>
    <template v-else>
      <slot :rows="list.items.value" :empty="list.loading.value ? '正在加载…' : empty" />
      <div class="page-footer">
        <el-pagination background layout="total, sizes, prev, pager, next" :pager-count="5" :total="list.total.value"
          :page-sizes="[10, 20, 50, 100]" :current-page="list.page.value" :page-size="list.pageSize.value"
          @current-change="list.go" @size-change="list.resize" />
      </div>
    </template>
  </div>
</template>

<style scoped>
.results { min-height: 94px; }
</style>
