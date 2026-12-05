<script setup>
defineProps({ name: String, size: { type: Number, default: 19 } })
const icons = {
  brand: 'M3 7l9-5 9 5v10l-9 5-9-5z M3 7l9 5 9-5M12 12v10M7.5 4.5l9 5',
  dashboard: 'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
  products: 'M3 6h18v14H3zM3 10h18M9 14h6M5 3h14',
  categories: 'M3 7h7l2 2h9v11H3zM3 7V4h7l2 3h8',
  suppliers: 'M2 6h13v12H2zM15 10h4l3 4v4h-7M5 18a2 2 0 104 0M16 18a2 2 0 104 0',
  'stock-in': 'M4 15v5h16v-5M12 3v12m-4-4 4 4 4-4',
  'stock-out': 'M4 15v5h16v-5M12 15V3m-4 4 4-4 4 4',
  inventory: 'M3 4h18v16H3zM7 15v-3m5 3V8m5 7v-5',
  users: 'M15 20v-2a4 4 0 00-4-4H7a4 4 0 00-4 4v2m18 0v-2a4 4 0 00-3-4M13 7a4 4 0 11-8 0 4 4 0 018 0m4-4a4 4 0 010 8',
  alert: 'M12 3l10 17H2zM12 9v4m0 3v.1',
  logout: 'M11 4H4v16h7M10 12h11m-4-4 4 4-4 4',
}
</script>

<template>
  <svg :width="size" :height="size" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.65"
    stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="icons[name] || icons.brand" /></svg>
</template>
