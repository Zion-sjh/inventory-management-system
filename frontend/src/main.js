import { createApp } from 'vue'
import {
  ElAlert, ElButton, ElConfigProvider, ElDatePicker, ElDescriptions, ElDescriptionsItem, ElDialog,
  ElEmpty, ElForm, ElFormItem, ElInput, ElOption, ElPagination, ElSelect, ElSkeleton,
  ElTable, ElTableColumn, ElTag, ElLoading,
} from 'element-plus'
import 'element-plus/dist/index.css'
import './assets/main.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)
for (const component of [
  ElAlert, ElButton, ElConfigProvider, ElDatePicker, ElDescriptions, ElDescriptionsItem, ElDialog,
  ElEmpty, ElForm, ElFormItem, ElInput, ElOption, ElPagination, ElSelect, ElSkeleton, ElTable, ElTableColumn, ElTag,
]) app.component(component.name, component)
app.directive('loading', ElLoading.directive)
app.use(router).mount('#app')
