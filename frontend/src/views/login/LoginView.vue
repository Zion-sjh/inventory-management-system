<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { signIn } from '../../utils/session'
import AppIcon from '../../components/AppIcon.vue'

const route = useRoute()
const router = useRouter()
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const issue = ref('')
const notice = computed(() => ({
  expired: '登录已失效，请重新登录。',
  offline: '暂时无法确认会话，请检查后端是否已启动。',
})[route.query.notice])

async function submit() {
  if (loading.value) return
  issue.value = ''
  const username = form.username.trim()
  if (!username || !form.password) {
    issue.value = '请输入用户名和密码。'
    return
  }
  if (!/^[A-Za-z0-9_]{3,32}$/.test(username)) {
    issue.value = '用户名须为 3–32 个字母、数字或下划线。'
    return
  }
  loading.value = true
  try {
    await signIn({ username, password: form.password })
    form.password = ''
    await router.replace('/dashboard')
  } catch (error) {
    issue.value = error.code === 'INVALID_CREDENTIALS' ? error.message + '。如账号已停用，请联系管理员。' : error.message
  } finally { loading.value = false }
}
</script>

<template>
  <main class="login-screen">
    <section class="login-story">
      <div class="login-brand"><span class="brand-mark"><AppIcon name="brand" :size="25" /></span>库存工作台</div>
      <div class="story-content">
        <p>单仓库 · 商品与库存</p>
        <h1>商品库存<br />管理系统</h1>
        <div class="story-process" aria-label="库存作业流程">
          <span><AppIcon name="stock-in" />登记入库</span>
          <i aria-hidden="true">→</i>
          <span><AppIcon name="inventory" />核对库存</span>
          <i aria-hidden="true">→</i>
          <span><AppIcon name="stock-out" />登记出库</span>
        </div>
      </div>
    </section>
    <section class="login-form-area" aria-labelledby="login-title">
      <div class="login-form-card">
        <p class="eyebrow">库存工作台</p>
        <h2 id="login-title">账号登录</h2>
        <p class="subtle">请使用管理员或仓管员账号登录。</p>
        <el-alert v-if="notice" :title="notice" type="warning" :closable="false" show-icon />
        <el-alert v-if="issue" :title="issue" type="error" :closable="false" show-icon role="alert" />
        <el-form label-position="top" size="large" @submit.prevent="submit">
          <el-form-item label="用户名">
            <el-input id="login-user" v-model="form.username" placeholder="输入用户名" autocomplete="username" maxlength="32" :disabled="loading" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input id="login-password" v-model="form.password" placeholder="输入密码" type="password" show-password autocomplete="current-password" :disabled="loading" />
          </el-form-item>
          <el-button type="primary" native-type="submit" class="login-submit" :loading="loading">登录</el-button>
        </el-form>
      </div>
    </section>
  </main>
</template>
