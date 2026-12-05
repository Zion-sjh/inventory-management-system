<script setup>
import { ref, onMounted } from 'vue'
import http from '../api/http'
const status=ref('正在连接'), loading=ref(false), database=ref('尚未检查')
async function check(){ loading.value=true; try {const {data}=await http.get('/health'); if(data.status!=='UP') throw new Error('异常响应'); status.value='后端连接正常';database.value=data.database} catch {status.value='后端连接失败，请检查 8080 服务';database.value='未知'} finally{loading.value=false} }
onMounted(check)
</script>
<template><main><div class="eyebrow">软件工程课程设计 · 阶段一</div><h1>商品库存管理系统</h1><p>从清晰的库存记录，开始高效的商品管理。</p><el-card><h2>系统运行状态</h2><p>前端运行正常 · Vue 3 + Vite</p><p role="status">{{status}}</p><p>数据库：{{database}}</p><el-button type="primary" :loading="loading" @click="check">重新检测连接</el-button></el-card><footer>商品管理 · 入库出库 · 库存查询 · 库存预警（后续阶段实现）</footer></main></template>
<style>body{margin:0;background:#f3f6fb;color:#20304a;font-family:'Microsoft YaHei',sans-serif}main{max-width:820px;margin:10vh auto;padding:32px}.eyebrow{color:#3c74c5;letter-spacing:2px}h1{font-size:38px}p{line-height:1.8;color:#53647e}.el-card{margin-top:36px;border-radius:16px}footer{margin-top:28px;color:#63748b;font-size:14px}@media(max-width:600px){main{margin:24px auto;padding:20px}h1{font-size:28px}}</style>