<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { users } from '../../api'
import { currentUser, restoreSession } from '../../utils/session'
import { useMutation } from '../../utils/useMutation'
import { usePage } from '../../utils/usePage'
import { dateText, passwordValid, roleLabel } from '../../utils/display'
import PageHeading from '../../components/PageHeading.vue'
import PageResults from '../../components/PageResults.vue'
import StateTag from '../../components/StateTag.vue'

const router = useRouter()
const list = usePage(users.list, { keyword: '', role: '', status: '' })
const { filters } = list
const { busy, error, run } = useMutation()
const dialog = ref(''), selected = ref(null)
const form = reactive({ username: '', realName: '', role: 'STAFF', password: '' })

function open(mode, row) {
  selected.value = row
  error.value = ''
  Object.assign(form, { username: row?.username || '', realName: row?.realName || '', role: row?.role || 'STAFF', password: '' })
  dialog.value = mode
}

async function syncAfter(row) {
  if (row?.id === currentUser.value?.id) {
    try {
      const me = await restoreSession()
      if (!me) await router.replace('/login?notice=expired')
      else if (me.role !== 'ADMIN') await router.replace('/dashboard?notice=forbidden')
    } catch (failure) { error.value = failure.message }
  }
  await list.load()
}

async function save() {
  const mode = dialog.value, row = selected.value
  const username = form.username.trim(), realName = form.realName.trim()
  if (mode !== 'password' && !realName) { error.value = '请填写显示名称。'; return }
  if (mode === 'create' && !/^[A-Za-z0-9_]{3,32}$/.test(username)) { error.value = '用户名须为 3–32 个字母、数字或下划线。'; return }
  if (mode !== 'edit' && !passwordValid(form.password)) { error.value = '密码至少 8 个字符，最多 72 个 UTF-8 字节。'; return }
  const task = mode === 'password' ? () => users.password(row.id, form.password) :
    mode === 'edit' ? () => users.update(row.id, { realName, role: form.role }) :
    () => users.create({ username, realName, role: form.role, password: form.password })
  if (await run(task, mode === 'password' ? '密码已重置' : '用户已保存',
    mode === 'password' ? '确认重置「' + row.username + '」的密码？现有会话将失效。' : undefined)) {
    form.password = ''
    dialog.value = ''
    await syncAfter(row)
  }
}

async function toggle(row) {
  const state = row.status ? '禁用' : '启用'
  if (await run(() => users.status(row.id, row.status ? 0 : 1), '账号已' + state, '确认' + state + '账号「' + row.username + '」？')) await syncAfter(row)
}

onMounted(list.load)
</script>

<template>
  <PageHeading title="用户管理" description="管理账号启停、角色及登录密码。">
    <el-button type="primary" :disabled="busy" @click="open('create')">新增用户</el-button>
  </PageHeading>
  <section class="panel">
    <form class="filters" @submit.prevent="list.search()">
      <label class="wide">账号或显示名称<el-input v-model="filters.keyword" clearable maxlength="100" placeholder="搜索账号或姓名" /></label>
      <label>角色<el-select v-model="filters.role" clearable placeholder="全部角色"><el-option label="管理员" value="ADMIN" /><el-option label="仓管员" value="STAFF" /></el-select></label>
      <label>状态<el-select v-model="filters.status" clearable placeholder="全部状态"><el-option label="启用" :value="1" /><el-option label="禁用" :value="0" /></el-select></label>
      <div class="filter-actions"><el-button type="primary" native-type="submit">搜索</el-button><el-button @click="list.reset()">重置</el-button></div>
    </form>
    <el-alert v-if="error && !dialog" :title="error" type="error" show-icon class="table-alert" @close="error = ''" />
    <PageResults :list="list" v-slot="{ rows, empty }">
      <el-table :data="rows" :empty-text="empty" row-key="id">
        <el-table-column prop="username" label="账号" min-width="155" />
        <el-table-column prop="realName" label="显示名称" min-width="130" show-overflow-tooltip />
        <el-table-column label="角色" min-width="100"><template #default="{ row }"><el-tag size="small" :type="row.role === 'ADMIN' ? 'primary' : 'info'">{{ roleLabel(row.role) }}</el-tag></template></el-table-column>
        <el-table-column label="状态" width="95"><template #default="{ row }"><el-tag :type="row.status ? 'success' : 'info'" size="small">{{ row.status ? '启用' : '禁用' }}</el-tag></template></el-table-column>
        <el-table-column label="更新时间" min-width="160"><template #default="{ row }">{{ dateText(row.updatedAt) }}</template></el-table-column>
        <el-table-column label="操作" width="192" fixed="right"><template #default="{ row }"><div class="tight-action">
          <el-button link type="primary" :disabled="busy" @click="open('edit', row)">编辑</el-button>
          <el-button link :type="row.status ? 'warning' : 'success'" :disabled="busy" @click="toggle(row)">{{ row.status ? '禁用' : '启用' }}</el-button>
          <el-button link type="primary" :disabled="busy" @click="open('password', row)">重置密码</el-button>
        </div></template></el-table-column>
      </el-table>
    </PageResults>
  </section>
  <el-dialog :model-value="!!dialog" :title="({ create: '新增用户', edit: '编辑用户', password: '重置密码' })[dialog]" width="465px"
    append-to-body :close-on-click-modal="false" :close-on-press-escape="!busy" :show-close="!busy"
    @closed="form.password = ''" @update:model-value="value => { if (!value) dialog = '' }">
    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon class="table-alert" />
    <el-form label-position="top" :disabled="busy" @submit.prevent="save">
      <el-form-item label="用户名" :required="dialog === 'create'"><el-input v-model="form.username" :readonly="dialog !== 'create'" maxlength="32" autocomplete="off" /></el-form-item>
      <template v-if="dialog !== 'password'">
        <el-form-item label="显示名称" required><el-input v-model="form.realName" maxlength="50" /></el-form-item>
        <el-form-item label="角色" required><el-select v-model="form.role" aria-label="角色"><el-option label="管理员" value="ADMIN" /><el-option label="仓管员" value="STAFF" /></el-select></el-form-item>
      </template>
      <el-form-item v-if="dialog !== 'edit'" :label="dialog === 'password' ? '新密码' : '初始密码'" required>
        <el-input v-model="form.password" type="password" show-password autocomplete="new-password" />
      </el-form-item>
      <div class="dialog-actions"><el-button :disabled="busy" @click="dialog = ''">取消</el-button><el-button type="primary" :loading="busy" native-type="submit">保存</el-button></div>
    </el-form>
  </el-dialog>
</template>
<style scoped>.dialog-actions { display: flex; justify-content: flex-end; }</style>
