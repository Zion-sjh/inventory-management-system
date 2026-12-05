<script setup>
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { dashboard, inventory } from '../../api'
import AppIcon from '../../components/AppIcon.vue'
import ChartPanel from '../../components/ChartPanel.vue'
import PageHeading from '../../components/PageHeading.vue'
import StateTag from '../../components/StateTag.vue'
import { countText } from '../../utils/display'

const route = useRoute()
const router = useRouter()
const summary = ref(null), trend = ref([]), categories = ref([]), warnings = ref([])
const error = ref(''), loading = ref(false)
let latest = 0
const metrics = [
  { key: 'productKinds', label: '商品种类', unit: '种', icon: 'products', tone: 'blue' },
  { key: 'totalStock', label: '当前库存总量', unit: '件', icon: 'inventory', tone: 'indigo' },
  { key: 'todayIn', label: '今日入库', unit: '件', icon: 'stock-in', tone: 'green' },
  { key: 'todayOut', label: '今日出库', unit: '件', icon: 'stock-out', tone: 'purple' },
  { key: 'warningCount', label: '预警商品', unit: '种', icon: 'alert', tone: 'orange' },
]
const line = computed(() => trend.value.length ? {
  animation: false, color: ['#2860dc', '#0c9576'], tooltip: { trigger: 'axis' },
  legend: { bottom: 0, data: ['入库', '出库'] },
  grid: { top: 22, right: 26, bottom: 43, left: 41 },
  xAxis: { type: 'category', boundaryGap: false, data: trend.value.map(day => day.date.slice(5)) },
  yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#e8edf5' } } },
  series: [
    { name: '入库', type: 'line', symbolSize: 7, data: trend.value.map(day => day.inQuantity) },
    { name: '出库', type: 'line', symbolSize: 7, data: trend.value.map(day => day.outQuantity) },
  ],
} : null)
const pie = computed(() => categories.value.some(item => item.productCount > 0) ? {
  animation: false, color: ['#295bce', '#33a4d0', '#1c9c7c', '#6f66cf', '#e79f42', '#d2728b', '#7e9ac8'],
  tooltip: { trigger: 'item', formatter: '{b}：{c} 种（{d}%）', renderMode: 'richText' },
  legend: {
    type: 'scroll', orient: 'vertical', right: 6, top: 'middle', height: 200,
    formatter: name => name.length > 10 ? name.slice(0, 9) + '…' : name,
  },
  series: [{ type: 'pie', center: ['33%', '50%'], radius: ['41%', '64%'], label: { show: false },
    data: categories.value.map(item => ({ name: item.categoryName, value: item.productCount })) }],
} : null)

async function load() {
  const request = ++latest
  loading.value = true
  error.value = ''
  try {
    const data = await Promise.all([dashboard.summary(), dashboard.trends(), dashboard.categories(), inventory.warnings({ pageSize: 5 })])
    if (request !== latest) return
    summary.value = data[0]
    trend.value = data[1]
    categories.value = data[2]
    warnings.value = data[3].items
  } catch (failure) {
    if (request === latest) error.value = failure.message
  } finally {
    if (request === latest) loading.value = false
  }
}

onMounted(load)
onBeforeUnmount(() => latest++)
</script>

<template>
  <PageHeading title="数据总览" description="查看仓库库存、今日作业和库存预警。">
    <el-button :loading="loading" @click="load">刷新数据</el-button>
  </PageHeading>
  <el-alert v-if="route.query.notice === 'forbidden'" title="权限不足：此页面仅管理员可访问。" type="warning" class="table-alert" show-icon
    @close="router.replace('/dashboard')" />
  <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="table-alert" />
  <div v-loading="loading" class="dashboard">
    <div class="metrics">
      <article v-for="metric in metrics" :key="metric.key" class="panel metric" :class="metric.tone" :data-testid="metric.key">
        <div class="metric-head"><span class="metric-icon"><AppIcon :name="metric.icon" /></span><p>{{ metric.label }}</p></div>
        <div class="metric-value">{{ countText(summary?.[metric.key]) }} <small>{{ metric.unit }}</small></div>
      </article>
    </div>
    <div class="charts">
      <ChartPanel title="最近 7 天出入库趋势" caption="按上海业务日统计 · 单位：件" :options="line" />
      <ChartPanel title="商品分类占比" caption="按启用商品种类统计" :options="pie" />
    </div>
    <section class="panel">
      <div class="panel-title"><h2>库存预警</h2><el-button type="primary" text @click="router.push('/inventory?view=warnings')">查看全部预警 →</el-button></div>
      <el-table :data="warnings" empty-text="暂无启用商品触发预警" row-key="id">
        <el-table-column prop="productCode" label="商品编号" min-width="110" />
        <el-table-column prop="name" label="商品名称" min-width="150" />
        <el-table-column prop="stock" label="当前库存" align="right" min-width="100" />
        <el-table-column prop="warningStock" label="预警值" align="right" min-width="90" />
        <el-table-column label="库存状态" width="118"><template #default="{ row }"><StateTag :status="row.stockStatus" /></template></el-table-column>
      </el-table>
    </section>
  </div>
</template>

<style scoped>
.dashboard { display: grid; gap: 16px; }
.metrics { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 12px; }
.metric + .metric { margin: 0; }
.metric { padding: 14px; }
.metric-head { display: flex; align-items: center; gap: 8px; font-size: 13px; color: var(--muted); }
.metric-icon { flex: none; display: grid; place-items: center; width: 33px; height: 33px; border-radius: 8px; background: #e9f0ff; color: #285cce; }
.green .metric-icon { background: #dff4eb; color: #0c785d; }
.purple .metric-icon { background: #f0ebfb; color: #6853a9; }
.orange .metric-icon { background: #fff0db; color: #925115; }
.indigo .metric-icon { background: #ececfd; color: #4b4fb1; }
.metric-value { margin: 10px 0 0 2px; font-size: clamp(19px, 2.2vw, 29px); font-weight: 750; font-variant-numeric: tabular-nums; }
.metric-value small { font-size: 12px; color: var(--muted); font-weight: 400; }
.charts { display: grid; grid-template-columns: 1.65fr 1fr; gap: 16px; }
@media (max-width: 1180px) { .metrics { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 900px) { .charts { grid-template-columns: 1fr; } .metrics { grid-template-columns: repeat(2, 1fr); } }
</style>
