<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { categories, products, suppliers } from '../../api'
import { isAdmin } from '../../utils/session'
import { allOptions, usePage } from '../../utils/usePage'
import { useMutation } from '../../utils/useMutation'
import { dateText, integer, money } from '../../utils/display'
import PageHeading from '../../components/PageHeading.vue'
import PageResults from '../../components/PageResults.vue'
import StateTag from '../../components/StateTag.vue'

const list = usePage(products.list, { keyword: '', productCode: '', categoryId: '', status: '' })
const { filters } = list
const categoryOptions = ref([]), supplierOptions = ref([])
const catalogError = ref('')
const dialog = ref(''), editId = ref(''), detail = ref(null), detailBusy = ref(false)
const { run, busy, error } = useMutation()
const defaults = { productCode: '', name: '', categoryId: '', supplierId: '', specification: '', unit: '件', purchasePrice: '', salePrice: '', warningStock: '10' }
const form = reactive({ ...defaults })
const previous = ref(null)
const usableCategories = computed(() => categoryOptions.value.filter(item => item.status === 1 || item.id === previous.value?.categoryId))
const usableSuppliers = computed(() => supplierOptions.value.filter(item => item.status === 1 || item.id === previous.value?.supplierId))
const columns = [
  ['productCode', '商品编号', 98], ['name', '商品名称', 140], ['categoryName', '分类', 100],
  ['specification', '规格', 92], ['unit', '单位', 64], ['purchasePrice', '采购价', 90],
  ['salePrice', '销售价', 90], ['stock', '当前库存', 90], ['warningStock', '预警值', 78],
  ['supplierName', '默认供应商', 120],
]

async function catalogs() {
  catalogError.value = ''
  try {
    categoryOptions.value = await allOptions(categories.list)
    if (isAdmin.value) supplierOptions.value = await allOptions(suppliers.list)
  } catch (failure) { catalogError.value = failure.message }
}

function edit(row) {
  previous.value = row ?? null
  editId.value = row?.id ?? ''
  error.value = ''
  for (const key of Object.keys(defaults)) form[key] = row ? String(row[key] ?? '') : defaults[key]
  dialog.value = 'edit'
  catalogs()
}

async function show(row) {
  if (detailBusy.value) return
  detail.value = null
  error.value = ''
  dialog.value = 'detail'
  detailBusy.value = true
  try { detail.value = await products.get(row.id) }
  catch (failure) { error.value = failure.message }
  finally { detailBusy.value = false }
}

async function save() {
  const productCode = form.productCode.trim().toUpperCase()
  if (!/^[A-Z0-9_-]{1,32}$/.test(productCode)) { error.value = '商品编号须为 1–32 个字母、数字、下划线或连字符。'; return }
  if (!form.name.trim() || !form.unit.trim() || !form.categoryId) { error.value = '请填写商品名称和单位，并选择分类。'; return }
  if (!money(form.purchasePrice) || !money(form.salePrice)) { error.value = '价格须为非负金额，最多 10 位整数和 2 位小数。'; return }
  if (!integer(form.warningStock)) { error.value = '预警值须为 0–2147483647 的整数。'; return }
  const body = { ...form, productCode, name: form.name.trim(), unit: form.unit.trim(), supplierId: form.supplierId || null,
    specification: form.specification.trim() || null, warningStock: Number(form.warningStock) }
  if (await run(() => editId.value ? products.update(editId.value, body) : products.create(body), '商品已保存')) {
    dialog.value = ''
    await list.load()
  }
}

async function toggle(row) {
  const action = row.status ? '停用' : '启用'
  if (await run(() => products.status(row.id, row.status ? 0 : 1), '商品已' + action,
    '确认' + action + '「' + row.name + '」？该操作不改变库存与历史流水。')) await list.load()
}

onMounted(() => { list.load(); catalogs() })
</script>

<template>
  <PageHeading title="商品管理" description="查询和维护商品资料。库存通过入库、出库单独记账。">
    <el-button v-if="isAdmin" type="primary" :disabled="busy" @click="edit()">新增商品</el-button>
  </PageHeading>
  <section class="panel">
    <form class="filters" @submit.prevent="list.search()">
      <label>商品名称<el-input v-model="filters.keyword" maxlength="100" placeholder="输入商品名称" clearable /></label>
      <label>商品编号<el-input v-model="filters.productCode" maxlength="32" placeholder="精确查找" clearable /></label>
      <label>商品分类<el-select v-model="filters.categoryId" filterable clearable placeholder="全部分类">
        <el-option v-for="option in categoryOptions" :key="option.id" :label="option.name" :value="option.id" />
      </el-select></label>
      <label>商品状态<el-select v-model="filters.status" clearable placeholder="全部状态"><el-option label="启用" :value="1" /><el-option label="停用" :value="0" /></el-select></label>
      <div class="filter-actions"><el-button type="primary" native-type="submit">搜索</el-button><el-button @click="list.reset()">重置</el-button></div>
    </form>
    <el-alert v-if="catalogError || (error && !dialog)" :title="catalogError || error" show-icon type="error" class="table-alert" :closable="false" />
    <el-button v-if="catalogError" text @click="catalogs">重新加载选项</el-button>
    <PageResults :list="list" v-slot="{ rows, empty }">
      <el-table :data="rows" :empty-text="empty" row-key="id">
        <el-table-column v-for="[key, label, width] in columns" :key="key" :label="label" :min-width="width" show-overflow-tooltip>
          <template #default="{ row }">{{ row[key] ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="70"><template #default="{ row }"><StateTag :status="row.status" /></template></el-table-column>
        <el-table-column label="操作" :width="isAdmin ? 155 : 72" fixed="right"><template #default="{ row }"><div class="tight-action">
          <el-button link type="primary" :disabled="detailBusy" @click="show(row)">详情</el-button>
          <el-button v-if="isAdmin" link type="primary" :disabled="busy" @click="edit(row)">编辑</el-button>
          <el-button v-if="isAdmin" link :type="row.status ? 'warning' : 'success'" :disabled="busy" @click="toggle(row)">{{ row.status ? '停用' : '启用' }}</el-button>
        </div></template></el-table-column>
      </el-table>
    </PageResults>
  </section>
  <el-dialog :model-value="!!dialog" :title="dialog === 'detail' ? '商品详情' : editId ? '编辑商品' : '新增商品'" width="640px"
    append-to-body :close-on-click-modal="false" :close-on-press-escape="!busy" :show-close="!busy" @update:model-value="value => { if (!value) dialog = '' }">
    <el-alert v-if="error || (dialog === 'edit' && catalogError)" :title="error || catalogError" type="error" :closable="false" class="table-alert" show-icon />
    <div v-if="dialog === 'detail'" v-loading="detailBusy" style="min-height: 90px">
      <el-descriptions v-if="detail" :column="2" border>
        <el-descriptions-item v-for="[key, label] in columns" :key="key" :label="label">{{ detail[key] ?? '—' }}</el-descriptions-item>
        <el-descriptions-item label="状态"><StateTag :status="detail.status" /></el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ dateText(detail.updatedAt) }}</el-descriptions-item>
      </el-descriptions>
    </div>
    <el-form v-else :disabled="busy" label-position="top" @submit.prevent="save">
      <div class="form-grid">
        <el-form-item label="商品编号" required><el-input v-model="form.productCode" maxlength="32" /></el-form-item>
        <el-form-item label="商品名称" required><el-input v-model="form.name" maxlength="100" /></el-form-item>
        <el-form-item label="商品分类" required><el-select v-model="form.categoryId" filterable aria-label="商品分类">
          <el-option v-for="item in usableCategories" :key="item.id" :value="item.id" :label="item.name + (item.status === 0 ? '（已停用）' : '')" />
        </el-select></el-form-item>
        <el-form-item label="默认供应商"><el-select v-model="form.supplierId" clearable filterable placeholder="可不选择">
          <el-option v-for="item in usableSuppliers" :key="item.id" :value="item.id" :label="item.name + (item.status === 0 ? '（已停用）' : '')" />
        </el-select></el-form-item>
        <el-form-item label="规格"><el-input v-model="form.specification" maxlength="100" /></el-form-item>
        <el-form-item label="单位" required><el-input v-model="form.unit" maxlength="20" /></el-form-item>
        <el-form-item label="采购价格" required><el-input v-model="form.purchasePrice" inputmode="decimal" /></el-form-item>
        <el-form-item label="销售价格" required><el-input v-model="form.salePrice" inputmode="decimal" /></el-form-item>
        <el-form-item label="库存预警值" required><el-input v-model="form.warningStock" inputmode="numeric" /></el-form-item>
      </div>
      <div class="dialog-actions"><el-button :disabled="busy" @click="dialog = ''">取消</el-button><el-button type="primary" :loading="busy" native-type="submit">保存</el-button></div>
    </el-form>
  </el-dialog>
</template>
<style scoped>.dialog-actions { display: flex; justify-content: flex-end; }</style>
