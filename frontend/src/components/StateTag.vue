<script setup>
import { computed } from 'vue'
import { stockLabels } from '../utils/display'

const props = defineProps({ status: [Number, String] })
const type = computed(() => ({ 1: 'success', 0: 'info', NORMAL: 'success', LOW: 'warning', OUT_OF_STOCK: 'danger' })[props.status])
</script>

<template>
  <el-tag :type="type" effect="light" round size="small">
    {{ stockLabels[status] ?? (status === 1 ? '启用' : status === 0 ? '停用' : '—') }}
  </el-tag>
</template>
