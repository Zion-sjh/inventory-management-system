import { createRouter, createWebHistory } from 'vue-router'
import { clearSession, restoreSession } from '../utils/session'
import { onSessionExpired } from '../api/http'

const pages = [
  { path: '/dashboard', name: 'dashboard', title: '数据总览', section: '概览', component: () => import('../views/dashboard/DashboardView.vue') },
  { path: '/products', name: 'products', title: '商品管理', section: '基础资料', component: () => import('../views/product/ProductView.vue') },
  { path: '/categories', name: 'categories', title: '商品分类', section: '基础资料', component: () => import('../views/category/CategoryView.vue') },
  { path: '/suppliers', name: 'suppliers', title: '供应商管理', section: '基础资料', component: () => import('../views/supplier/SupplierView.vue') },
  { path: '/stock-in', name: 'stock-in', title: '入库管理', section: '库存作业', component: () => import('../views/stock-in/StockInView.vue') },
  { path: '/stock-out', name: 'stock-out', title: '出库管理', section: '库存作业', component: () => import('../views/stock-out/StockOutView.vue') },
  { path: '/inventory', name: 'inventory', title: '库存管理', section: '库存作业', component: () => import('../views/inventory/InventoryView.vue') },
  { path: '/users', name: 'users', title: '用户管理', section: '系统管理', admin: true, component: () => import('../views/user/UserView.vue') },
]
export const menuPages = pages

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('../views/login/LoginView.vue') },
    {
      path: '/', component: () => import('../layout/AdminLayout.vue'), redirect: '/dashboard',
      children: pages.map(({ path, name, title, section, admin, component }) => ({
        path, name, component, meta: { title, section, admin },
      })),
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
  ],
})

router.beforeEach(async to => {
  try {
    const user = await restoreSession()
    if (!user && to.name !== 'login') return { name: 'login' }
    if (user && to.name === 'login') return { name: 'dashboard' }
    if (to.meta.admin && user?.role !== 'ADMIN') return { name: 'dashboard', query: { notice: 'forbidden' } }
  } catch {
    if (to.name !== 'login') return { name: 'login', query: { notice: 'offline' } }
  }
})

onSessionExpired(() => {
  if (router.currentRoute.value.name === 'login') return
  clearSession()
  router.replace({ name: 'login', query: { notice: 'expired' } })
})

export default router
