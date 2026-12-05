<script setup>
import { dateText } from '../utils/display'
defineProps({ rows: Array, empty: String, direction: String })
</script>

<template>
  <el-table :data="rows" :empty-text="empty" :row-key="row => row.type + '-' + row.id">
    <el-table-column v-if="!direction" label="类型" width="78">
      <template #default="{ row }"><el-tag :type="row.type === 'IN' ? 'success' : 'info'" size="small">{{ row.type === 'IN' ? '入库' : '出库' }}</el-tag></template>
    </el-table-column>
    <el-table-column prop="recordNo" label="流水编号" min-width="150" show-overflow-tooltip />
    <el-table-column prop="productCode" label="商品编号" min-width="94" />
    <el-table-column prop="productName" label="商品名称" min-width="130" show-overflow-tooltip />
    <el-table-column prop="quantity" label="数量" width="80" align="right" />
    <el-table-column :prop="direction === 'OUT' ? 'reason' : 'supplierName'" :label="direction === 'IN' ? '供应商' : direction === 'OUT' ? '出库原因' : '供应商 / 原因'" min-width="118" show-overflow-tooltip>
      <template #default="{ row }">{{ row.type === 'IN' ? row.supplierName : row.reason }}</template>
    </el-table-column>
    <el-table-column prop="operatorName" label="操作人员" min-width="106" show-overflow-tooltip />
    <el-table-column label="业务时间（上海）" min-width="153"><template #default="{ row }">{{ dateText(row.createdAt) }}</template></el-table-column>
    <el-table-column label="备注" min-width="110" show-overflow-tooltip><template #default="{ row }">{{ row.remark || '—' }}</template></el-table-column>
  </el-table>
</template>
