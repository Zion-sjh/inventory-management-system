<script setup>
import { onMounted, onBeforeUnmount, ref } from 'vue'
import { products } from '../api'

const props = defineProps({ activeOnly: Boolean, disabled: Boolean, inputId: String, selected: Object })
const model = defineModel({ type: String })
const rows = ref([])
const loading = ref(false)
const issue = ref('')
let request = 0

async function search(value = '') {
  const version = ++request
  loading.value = true
  issue.value = ''
  const keyword = value.trim()
  const params = props.activeOnly ? { status: 1, pageSize: 30 } : { pageSize: 30 }
  try {
    const results = await Promise.all([
      products.list({ ...params, keyword: keyword || undefined }),
      /^[A-Za-z0-9_-]{1,32}$/.test(keyword) ? products.list({ ...params, productCode: keyword }) : null,
    ])
    if (version === request) {
      const chosen = rows.value.find(item => item.id === model.value)
      rows.value = [...new Map([...(results[1]?.items ?? []), ...results[0].items,
        ...[props.selected, chosen].filter(Boolean)].map(item => [item.id, item])).values()]
    }
  } catch (error) {
    if (version === request) issue.value = error.message
  } finally {
    if (version === request) loading.value = false
  }
}

onMounted(() => search())
onBeforeUnmount(() => request++)
</script>

<template>
  <el-select :id="inputId" v-model="model" placeholder="按名称或编号选择商品" filterable remote clearable
    :remote-method="search" :loading="loading" :disabled="disabled" style="width: 100%" @visible-change="value => value && search()">
    <el-option v-for="item in rows" :key="item.id" :value="item.id" :label="item.productCode + ' · ' + item.name" />
    <template #empty><span class="select-empty">{{ issue || '没有可选商品' }}</span></template>
  </el-select>
  <small v-if="issue" class="subtle picker-error" role="alert">{{ issue }}</small>
</template>
<style scoped>
.select-empty { display: block; padding: 12px; }
.picker-error { color: #aa2930; }
</style>
