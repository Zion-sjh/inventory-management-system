<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { menuPages } from '../router'
import { currentUser, isAdmin, signOut } from '../utils/session'
import { roleLabel } from '../utils/display'
import AppIcon from '../components/AppIcon.vue'

const route = useRoute()
const router = useRouter()
const leaving = ref(false)
const groups = computed(() => Object.groupBy(menuPages.filter(item => !item.admin || isAdmin.value), item => item.section))

async function logout() {
  if (leaving.value) return
  leaving.value = true
  try {
    await signOut()
    await router.replace({ name: 'login' })
    ElMessage.success('已退出登录')
  } catch (error) {
    ElMessage.error(error.message)
  } finally { leaving.value = false }
}
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar" aria-label="系统导航">
      <router-link class="brand" to="/dashboard">
        <span class="brand-mark"><AppIcon name="brand" :size="23" /></span>
        <span>商品库存管理系统</span>
      </router-link>
      <nav>
        <div v-for="(entries, section) in groups" :key="section" class="nav-group">
          <div class="nav-label">{{ section }}</div>
          <router-link v-for="entry in entries" :key="entry.name" :to="entry.path" class="nav-link">
            <AppIcon :name="entry.name" /> {{ entry.title }}
          </router-link>
        </div>
      </nav>
    </aside>
    <div class="workspace">
      <header class="topbar">
        <nav class="breadcrumb" aria-label="面包屑">
          <span>工作台</span><span aria-hidden="true">/</span><span>{{ route.meta.section }}</span>
          <span aria-hidden="true">/</span><strong>{{ route.meta.title }}</strong>
        </nav>
        <div class="top-user">
          <span class="avatar" aria-hidden="true">{{ currentUser?.realName.slice(0, 1) }}</span>
          <div><strong>{{ currentUser?.realName }}</strong><small>{{ roleLabel(currentUser?.role) }}</small></div>
          <el-button class="logout" text :loading="leaving" @click="logout"><AppIcon name="logout" :size="17" />退出登录</el-button>
        </div>
      </header>
      <main class="main-content"><router-view /></main>
    </div>
  </div>
</template>
