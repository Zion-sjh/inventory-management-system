<script setup>
import { onMounted, reactive, ref } from 'vue'
import { categories, suppliers } from '../api'
import { isAdmin } from '../utils/session'
import { usePage } from '../utils/usePage'
import { useMutation } from '../utils/useMutation'
import PageHeading from './PageHeading.vue'
import PageResults from './PageResults.vue'
import StateTag from './StateTag.vue'

const props = defineProps({ kind: { type: String, required: true } })
const category = props.kind === 'category'
const noun = category ? '分类' : '供应商'
const title = category ? '商品分类' : '供应商管理'
const api = category ? categories : suppliers
const list = usePage(api.list, { keyword: '', status: '' })
const { filters } = list
const dialog = ref(false)
const rowId = ref('')
const form = reactive({ name: '', description: '', contactPerson: '', phone: '', address: '', remark: '', status: 1 })
const { busy, error, run } = useMutation()
const fields = [{ key: 'contactPerson', label: '联系人', length: 50 }, { key: 'phone', label: '联系电话', length: 30 },
  { key: 'address', label: '地址', length: 255 }, { key: 'remark', label: '备注', length: 255 }]

function edit(row) {
  rowId.value = row?.id ?? ''
  error.value = ''
  for (const key of Object.keys(form)) form[key] = row?.[key] ?? (key === 'status' ? 1 : '')
  dialog.value = true
}

async function save() {
  const name = form.name.trim()
  if (!name) { error.value = '请输入' + noun + '名称。'; return }
  if (!category && form.phone.trim() && !/^[0-9+() -]+$/.test(form.phone.trim())) {
    error.value = '联系电话仅允许数字、空格、括号及加减号。'
    return
  }
  const nullable = key => form[key].trim() || null
  const body = category ? { name, description: nullable('description') }
    : { name, contactPerson: nullable('contactPerson'), phone: nullable('phone'), address: nullable('address'), remark: nullable('remark') }
  if (category && rowId.value) body.status = form.status
  if (await run(() => rowId.value ? api.update(rowId.value, body) : api.create(body), noun + '已保存')) {
    dialog.value = false
    await list.load()
  }
}

async function toggle(row) {
  const status = row.status === 1 ? 0 : 1
  const change = status ? '启用' : '停用'
  const action = category ? () => api.update(row.id, { name: row.name, description: row.description, status })
    : () => api.status(row.id, status)
  if (await run(action, noun + '已' + change, '确认' + change + '「' + row.name + '」？已有记录将继续保留。')) await list.load()
}

async function remove(row) {
  if (await run(() => api.remove(row.id), '分类已删除', '确认删除「' + row.name + '」？被商品引用的分类不能删除。')) await list.load()
}

onMounted(list.load)
</script>

<template>
  <PageHeading :title="title" :description="category ? '管理商品分类与启停状态。' : '维护供应商联络资料及可用状态。'">
    <el-button v-if="isAdmin" type="primary" :disabled="busy" @click="edit()">新增{{ noun }}</el-button>
  </PageHeading>
  <section class="panel">
    <form class="filters" @submit.prevent="list.search()">
      <label class="wide">{{ noun }}名称<el-input v-model="filters.keyword" :maxlength="100" clearable placeholder="输入名称搜索" /></label>
      <label>状态<el-select v-model="filters.status" placeholder="全部状态" clearable>
        <el-option label="启用" :value="1" /><el-option label="停用" :value="0" />
      </el-select></label>
      <div class="filter-actions"><el-button type="primary" native-type="submit">搜索</el-button><el-button @click="list.reset()">重置</el-button></div>
    </form>
    <el-alert v-if="error && !dialog" class="table-alert" :title="error" type="error" show-icon @close="error = ''" />
    <PageResults :list="list" v-slot="{ rows, empty }">
      <el-table :data="rows" :empty-text="empty" row-key="id">
        <el-table-column prop="name" :label="noun + '名称'" min-width="150" />
        <el-table-column v-if="category" prop="description" label="说明" min-width="215" show-overflow-tooltip>
          <template #default="{ row }">{{ row.description || '—' }}</template>
        </el-table-column>
        <template v-else>
          <el-table-column v-for="field in fields" :key="field.key" :label="field.label" :min-width="field.length >= 255 ? 160 : 120" show-overflow-tooltip>
            <template #default="{ row }">{{ row[field.key] || '—' }}</template>
          </el-table-column>
        </template>
        <el-table-column label="状态" width="88"><template #default="{ row }"><StateTag :status="row.status" /></template></el-table-column>
        <el-table-column v-if="isAdmin" label="操作" :width="category ? 169 : 120" fixed="right">
          <template #default="{ row }"><div class="tight-action">
            <el-button link type="primary" :disabled="busy" @click="edit(row)">编辑</el-button>
            <el-button link :type="row.status ? 'warning' : 'success'" :disabled="busy" @click="toggle(row)">{{ row.status ? '停用' : '启用' }}</el-button>
            <el-button v-if="category" link type="danger" :disabled="busy" @click="remove(row)">删除</el-button>
          </div></template>
        </el-table-column>
      </el-table>
    </PageResults>
  </section>

  <el-dialog v-model="dialog" :title="(rowId ? '编辑' : '新增') + noun" width="500px" append-to-body
    :close-on-click-modal="false" :close-on-press-escape="!busy" :show-close="!busy">
    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon class="table-alert" />
    <el-form label-position="top" :disabled="busy" @submit.prevent="save">
      <el-form-item :label="noun + '名称'" required><el-input v-model="form.name" :maxlength="category ? 60 : 100" /></el-form-item>
      <template v-if="category">
        <el-form-item label="说明"><el-input v-model="form.description" type="textarea" maxlength="255" /></el-form-item>
        <el-form-item v-if="rowId" label="状态"><el-select v-model="form.status"><el-option label="启用" :value="1" /><el-option label="停用" :value="0" /></el-select></el-form-item>
      </template>
      <el-form-item v-for="field in category ? [] : fields" :key="field.key" :label="field.label"><el-input v-model="form[field.key]" :maxlength="field.length" /></el-form-item>
      <div class="dialog-actions"><el-button :disabled="busy" @click="dialog = false">取消</el-button><el-button type="primary" native-type="submit" :loading="busy">保存</el-button></div>
    </el-form>
  </el-dialog>
</template>

<style scoped>.dialog-actions { display: flex; justify-content: end; }</style>
