<script setup>
import { computed, onMounted, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { products, stockIn, stockOut, suppliers } from '../api'
import { currentUser } from '../utils/session'
import { allOptions, usePage } from '../utils/usePage'
import { integer, stockState } from '../utils/display'
import PageHeading from './PageHeading.vue'
import PageResults from './PageResults.vue'
import ProductPicker from './ProductPicker.vue'
import StateTag from './StateTag.vue'
import StockTable from './StockTable.vue'

const props = defineProps({ direction: { type: String, required: true } })
const inbound = props.direction === 'IN'
const action = inbound ? '入库' : '出库'
const api = inbound ? stockIn : stockOut
const list = usePage(api.list, { productId: '', recordNo: '', from: '', to: '' })
const range = ref(null)
const draft = reactive({ productId: '', supplierId: '', quantity: '', reason: '', remark: '' })
const product = ref(null), supplierOptions = ref([])
const productBusy = ref(false), productError = ref(''), optionsError = ref('')
const busy = ref(false), issue = ref(''), success = ref('')
const storageKey = 'inventory.pending.' + props.direction + '.' + currentUser.value?.id
const pending = ref(readPending())
let productRequest = 0

const oversize = computed(() => !inbound && product.value && integer(draft.quantity) && Number(draft.quantity) > product.value.stock)
const recordNumber = requestId => props.direction + '-' + requestId.replaceAll('-', '').toLowerCase()

function readPending() {
  try {
    const item = JSON.parse(sessionStorage.getItem(storageKey))
    return item?.payload?.requestId && item.payload.productId ? item : null
  } catch { return null }
}

function remember(attempt) {
  pending.value = attempt
  try {
    if (attempt) sessionStorage.setItem(storageKey, JSON.stringify(attempt))
    else sessionStorage.removeItem(storageKey)
  } catch { /* 当前页面仍保留请求标识。 */ }
}

async function loadProduct(id = draft.productId) {
  const version = ++productRequest
  productError.value = ''
  product.value = null
  if (!id) { productBusy.value = false; return }
  productBusy.value = true
  try {
    const row = await products.get(id)
    if (version !== productRequest) return
    product.value = row
    if (inbound && !pending.value && !draft.supplierId && supplierOptions.value.some(item => item.id === row.supplierId)) {
      draft.supplierId = row.supplierId
    }
  } catch (failure) {
    if (version === productRequest) productError.value = failure.message
  } finally {
    if (version === productRequest) productBusy.value = false
  }
}

async function loadSuppliers() {
  if (!inbound) return
  optionsError.value = ''
  try { supplierOptions.value = await allOptions(suppliers.list, { status: 1 }) }
  catch (failure) { optionsError.value = failure.message }
}

function searchHistory() {
  return list.search({ ...list.filters, from: range.value?.[0], to: range.value?.[1] })
}

function resetHistory() {
  range.value = null
  return list.reset()
}

function makePayload() {
  if (!product.value || product.value.status !== 1 || productBusy.value) throw new Error('请选择启用的商品并等待库存加载。')
  if (!integer(draft.quantity) || Number(draft.quantity) < 1) throw new Error('数量必须为 1–2147483647 的整数。')
  if (inbound && !supplierOptions.value.some(item => item.id === draft.supplierId)) throw new Error('请选择启用的供应商。')
  if (!inbound && !draft.reason.trim()) throw new Error('请填写出库原因。')
  const payload = { productId: draft.productId, quantity: Number(draft.quantity), remark: draft.remark.trim() || null, requestId: crypto.randomUUID() }
  return inbound ? { ...payload, supplierId: draft.supplierId } : { ...payload, reason: draft.reason.trim() }
}

async function finish(row) {
  remember(null)
  success.value = action + '已记账 · 流水号 ' + row.recordNo + (row.currentStock != null ? ' · 本笔记账后库存 ' + row.currentStock : '')
  issue.value = ''
  draft.quantity = draft.reason = draft.remark = ''
  ElMessage.success(action + '成功')
  // 以服务器读取的最新库存为准；其他仓管员可能已继续操作。
  await Promise.all([loadProduct(), list.load()])
}

async function lookup(attempt) {
  const result = await api.list({ recordNo: recordNumber(attempt.payload.requestId), pageSize: 1 })
  if (!result.items.length) {
    issue.value = '尚未查到原流水。请重试原单，系统将使用同一请求号。'
    return
  }
  await finish(result.items[0])
}

async function checkPending() {
  if (!pending.value || busy.value) return
  busy.value = true
  try { await lookup(pending.value) }
  catch (failure) { issue.value = failure.message }
  finally { busy.value = false }
}

async function submit() {
  if (busy.value) return
  busy.value = true
  issue.value = ''
  success.value = ''
  const original = pending.value
  let attempt
  try {
    attempt = original || { payload: makePayload(), name: product.value.name }
    if (!inbound) {
      try {
        await ElMessageBox.confirm('确认出库「' + attempt.name + '」共 ' + attempt.payload.quantity + ' 件？', '确认出库', {
          type: 'warning', confirmButtonText: '确认出库', cancelButtonText: '取消', closeOnClickModal: false,
        })
      } catch { return }
    }
    remember(attempt)
    await finish(await api.create(attempt.payload))
  } catch (failure) {
    issue.value = failure.message
    if (!attempt) return
    if (failure.code === 'DUPLICATE_SUBMISSION') {
      try { await lookup(attempt) }
      catch { issue.value = '服务器确认已记账，但读取流水失败。请查询原流水。' }
    } else if (!original && failure.status && failure.status < 500 && !['CSRF_INVALID', 'CONCURRENT_RETRY'].includes(failure.code)) {
      remember(null)
    }
    if (failure.code === 'INSUFFICIENT_STOCK' || failure.code === 'PRODUCT_DISABLED') await loadProduct()
    if (failure.code === 'SUPPLIER_DISABLED') await loadSuppliers()
  } finally { busy.value = false }
}

watch(() => draft.productId, value => loadProduct(value))
onMounted(async () => {
  list.load()
  await loadSuppliers()
  if (pending.value) {
    const { payload } = pending.value
    Object.assign(draft, { ...payload, quantity: String(payload.quantity), supplierId: payload.supplierId || '', reason: payload.reason || '', remark: payload.remark || '' })
    delete draft.requestId
  }
})
onBeforeUnmount(() => productRequest++)
</script>

<template>
  <PageHeading :title="action + '管理'" :description="inbound ? '登记单商品到货，并查询历史入库流水。' : '登记单商品出库，确认后由服务器校验并扣减库存。'" />
  <section class="panel" :aria-label="action + '登记'">
    <div class="panel-title"><h2>{{ action }}登记</h2><span class="subtle">操作人员与业务时间由系统记录</span></div>
    <el-alert v-if="success" :title="success" type="success" show-icon class="table-alert" :closable="false" role="status" />
    <el-alert v-if="issue" :title="issue" type="error" show-icon class="table-alert" :closable="false" role="alert" />
    <el-alert v-if="pending && !busy" :title="'原流水待确认：' + recordNumber(pending.payload.requestId) + '。查询或重试会沿用同一请求号。'"
      type="warning" show-icon class="table-alert" :closable="false" />
    <el-alert v-if="productError || optionsError" :title="productError || optionsError" type="error" show-icon class="table-alert" :closable="false" />
    <el-button v-if="productError || optionsError" text @click="() => { loadProduct(); loadSuppliers() }">重新加载选项</el-button>
    <el-form :disabled="busy" label-position="top" @submit.prevent="submit">
      <div class="stock-form">
        <el-form-item label="商品" required>
          <ProductPicker v-model="draft.productId" :selected="product" active-only input-id="stock-item" :disabled="!!pending" />
        </el-form-item>
        <div class="stock-balance" v-loading="productBusy">
          <span class="subtle">当前库存</span>
          <strong data-testid="current-stock">{{ product?.stock ?? '—' }}</strong>
          <StateTag v-if="product" :status="stockState(product)" />
        </div>
        <el-form-item v-if="inbound" label="入库供应商" required>
          <el-select v-model="draft.supplierId" filterable :disabled="!!pending" placeholder="选择启用供应商" aria-label="入库供应商">
            <el-option v-for="item in supplierOptions" :key="item.id" :value="item.id" :label="item.name" />
          </el-select>
        </el-form-item>
        <el-form-item :label="action + '数量'" required>
          <el-input v-model="draft.quantity" :disabled="!!pending" inputmode="numeric" placeholder="输入正整数" />
        </el-form-item>
        <el-form-item v-if="!inbound" label="出库原因" required>
          <el-input v-model="draft.reason" :disabled="!!pending" maxlength="100" placeholder="如：销售发货" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="draft.remark" :disabled="!!pending" maxlength="255" placeholder="选填" />
        </el-form-item>
      </div>
      <p v-if="oversize" class="stock-tip">填写数量已超过当前显示库存，以提交时服务器校验为准。</p>
      <el-button type="primary" native-type="submit" :loading="busy">{{ pending && !busy ? '重试原单' : '提交' + action }}</el-button>
      <el-button v-if="pending && !busy" @click="checkPending">查询原流水</el-button>
    </el-form>
  </section>
  <section class="panel">
    <div class="panel-title"><h2>{{ action }}历史</h2></div>
    <form class="filters" @submit.prevent="searchHistory">
      <label class="wide">历史商品<ProductPicker v-model="list.filters.productId" input-id="history-item" /></label>
      <label class="wide">流水编号<el-input v-model="list.filters.recordNo" placeholder="精确查找流水" clearable maxlength="36" /></label>
      <label>业务日期<el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" class="range" /></label>
      <div class="filter-actions"><el-button type="primary" native-type="submit">搜索</el-button><el-button @click="resetHistory">重置</el-button></div>
    </form>
    <PageResults :list="list" v-slot="{ rows, empty }"><StockTable :rows="rows" :empty="empty" :direction="direction" /></PageResults>
  </section>
</template>
<style scoped>
.stock-form { display: grid; grid-template-columns: minmax(200px, 1.15fr) minmax(105px, .65fr) repeat(2, minmax(110px, 1fr)); gap: 0 14px; }
.stock-form .el-select { width: 100%; }
.stock-balance { display: flex; flex-wrap: wrap; align-items: center; align-content: center; gap: 5px 8px; align-self: start; min-height: 58px; }
.stock-balance strong { font-size: 21px; }
.stock-tip { color: #965412; font-size: 13px; margin-bottom: 12px; }
@media(max-width: 930px) { .stock-form { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
</style>
