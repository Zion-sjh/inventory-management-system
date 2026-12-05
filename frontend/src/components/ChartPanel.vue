<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { init } from '../utils/charts'

const props = defineProps({ title: String, caption: String, options: Object })
const canvas = ref()
let chart

function render() {
  if (!canvas.value) return
  if (!props.options) {
    chart?.dispose()
    chart = undefined
    return
  }
  chart ??= init(canvas.value)
  chart.setOption(props.options, { notMerge: true })
}

onMounted(() => {
  render()
  window.addEventListener('resize', resize)
})
watch(() => props.options, render, { flush: 'post' })
function resize() { chart?.resize() }
onBeforeUnmount(() => { window.removeEventListener('resize', resize); chart?.dispose() })
</script>

<template>
  <section class="panel chart-panel">
    <h2>{{ title }}</h2><p class="subtle">{{ caption }}</p>
    <div class="chart-wrap">
      <div ref="canvas" class="chart" :aria-label="title" role="img"></div>
      <el-empty v-if="!options" description="暂无图表数据" :image-size="58" class="chart-empty" />
    </div>
  </section>
</template>

<style scoped>
.chart-panel + .chart-panel { margin-top: 0; }
.chart-wrap { position: relative; min-width: 0; }
.chart { width: 100%; height: 250px; }
.chart-empty { position: absolute; inset: 0; }
</style>
