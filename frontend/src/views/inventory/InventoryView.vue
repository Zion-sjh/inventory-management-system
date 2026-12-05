<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { categories, inventory, products } from '../../api'
import { allOptions, usePage } from '../../utils/usePage'
import { stockLabels, stockState } from '../../utils/display'
import PageHeading from '../../components/PageHeading.vue'
import PageResults from '../../components/PageResults.vue'
import StateTag from '../../components/StateTag.vue'
import StockTable from '../../components/StockTable.vue'

const route = useRoute()
const router = useRouter()
const warnings = computed(() => route.query.view === 'warnings')
const categoryOptions = ref([]), optionError = ref('')
const firstFilters = { keyword: '', productCode: '', categoryId: '', status: '', stockStatus: '' }
const list = usePage(loadInventory, firstFilters)
const { filters } = list
const selected = ref(null), historyOpen = ref(false), range = ref(null)
const history = usePage(params => inventory.history(selected.value.id, params), { type: '', from: '', to: '' })

async function loadInventory({ productCode, ...query }) {
  const { page, pageSize, keyword, status, stockStatus, categoryId } = query
  if (!productCode?.trim()) return warnings.value ? inventory.warnings(query) : inventory.list(query)
  // 商品编号由商品接口精准匹配，只有一个候选，再应用本页的其它条件。
  const result = await products.list({ productCode, keyword, categoryId, status: warnings.value ? 1 : status, pageSize: 1 })
  const row = result.items[0]
  if (!row) return { items: [], total: 0 }
  const state = stockState(row)
  const visible = (!stockStatus || state === stockStatus) && (!warnings.value || state !== 'NORMAL')
  return { items: visible && page === 1 ? [{ ...row, stockStatus: state }] : [], total: visible ? 1 : 0 }
}

async function loadCategories() {
  optionError.value = ''
  try { categoryOptions.value = await allOptions(categories.list) }
  catch (error) { optionError.value = error.message }
}

function openHistory(row) {
  selected.value = row
  range.value = null
  historyOpen.value = true
  history.reset()
}

function filterHistory() {
  history.search({ ...history.filters, from: range.value?.[0], to: range.value?.[1] })
}

watch(warnings, () => list.reset())
onMounted(() => { list.load(); loadCategories() })
</script>

<template>
  <PageHeading title="库存管理" description="查看实时库存、预警状态及单品出入库历史。" />
  <section class="panel">
    <div class="inventory-tabs" role="group" aria-label="库存视图">
      <el-button :type="!warnings ? 'primary' : ''" :plain="!warnings" @click="router.replace('/inventory')">全部库存</el-button>
      <el-button :type="warnings ? 'primary' : ''" :plain="warnings" @click="router.replace('/inventory?view=warnings')">库存预警</el-button>
    </div>
    <form class="filters" @submit.prevent="list.search()">
      <label>商品名称<el-input v-model="filters.keyword" maxlength="100" clearable placeholder="按名称搜索" /></label>
      <label>商品编号<el-input v-model="filters.productCode" maxlength="32" clearable placeholder="精确查找" /></label>
      <label>商品分类<el-select v-model="filters.categoryId" clearable filterable placeholder="全部分类">
        <el-option v-for="item in categoryOptions" :key="item.id" :value="item.id" :label="item.name" />
      </el-select></label>
      <label v-if="!warnings">商品状态<el-select v-model="filters.status" clearable placeholder="全部状态">
        <el-option label="启用" :value="1" /><el-option label="停用" :value="0" />
      </el-select></label>
      <label>库存状态<el-select v-model="filters.stockStatus" clearable :placeholder="warnings ? '全部预警' : '全部库存状态'" aria-label="库存状态">
        <template v-for="(label, key) in stockLabels" :key="key"><el-option v-if="!warnings || key !== 'NORMAL'" :label="label" :value="key" /></template>
      </el-select></label>
      <div class="filter-actions"><el-button type="primary" native-type="submit">搜索</el-button><el-button @click="list.reset()">重置</el-button></div>
    </form>
    <el-alert v-if="optionError" :title="optionError" type="error" show-icon :closable="false" class="table-alert" />
    <el-button v-if="optionError" text @click="loadCategories">重新加载分类</el-button>
    <PageResults :list="list" v-slot="{ rows, empty }">
      <el-table :data="rows" :empty-text="empty" row-key="id">
        <el-table-column prop="productCode" label="商品编号" min-width="110" />
        <el-table-column prop="name" label="商品名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="分类" min-width="94" />
        <el-table-column prop="unit" label="单位" width="65" />
        <el-table-column prop="stock" label="当前库存" min-width="92" align="right" />
        <el-table-column prop="warningStock" label="预警值" min-width="80" align="right" />
        <el-table-column label="库存状态" width="108"><template #default="{ row }"><StateTag :status="row.stockStatus" /></template></el-table-column>
        <el-table-column label="商品状态" width="93"><template #default="{ row }"><StateTag :status="row.status" /></template></el-table-column>
        <el-table-column label="操作" width="95"><template #default="{ row }"><el-button link type="primary" @click="openHistory(row)">查看历史</el-button></template></el-table-column>
      </el-table>
    </PageResults>
  </section>
  <el-dialog v-model="historyOpen" :title="'出入库历史 · ' + (selected?.name || '')" width="1020px" append-to-body>
    <form class="filters" @submit.prevent="filterHistory">
      <label>业务类型<el-select v-model="history.filters.type" placeholder="全部类型" clearable>
        <el-option label="入库" value="IN" /><el-option label="出库" value="OUT" />
      </el-select></label>
      <label>业务日期<el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" class="range" /></label>
      <div class="filter-actions"><el-button type="primary" native-type="submit">搜索</el-button><el-button @click="() => { range = null; history.reset() }">重置</el-button></div>
    </form>
    <PageResults :list="history" v-slot="{ rows, empty }"><StockTable :rows="rows" :empty="empty" /></PageResults>
  </el-dialog>
</template>
<style scoped>.inventory-tabs { margin-bottom: 16px; }</style>
