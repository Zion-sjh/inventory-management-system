<script setup>
defineProps({ title: String, description: String })
</script>

<template>
  <header class="page-heading">
    <div><h1>{{ title }}</h1><p v-if="description" class="subtle">{{ description }}</p></div>
    <slot />
  </header>
</template>
