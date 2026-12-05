import { reactive, ref, onBeforeUnmount } from 'vue'

export function queryFields(values) {
  return Object.fromEntries(Object.entries(values).filter(([, value]) => value !== '' && value != null))
}

export function usePage(fetchPage, initial = {}) {
  const filters = reactive({ ...initial })
  const items = ref([])
  const total = ref(0)
  const page = ref(1)
  const pageSize = ref(20)
  const loading = ref(false)
  const error = ref('')
  let activeFilters = { ...initial }
  let latest = 0

  async function load() {
    const request = ++latest
    loading.value = true
    error.value = ''
    try {
      const params = { ...activeFilters, page: page.value, pageSize: pageSize.value }
      const data = await fetchPage(queryFields(params))
      if (request !== latest) return
      const last = Math.max(1, Math.ceil(data.total / pageSize.value))
      if (page.value > last) {
        page.value = last
        return await load()
      }
      items.value = data.items
      total.value = data.total
    } catch (failure) {
      if (request !== latest) return
      items.value = []
      total.value = 0
      error.value = failure.message
    } finally {
      if (request === latest) loading.value = false
    }
  }

  function search(values = filters) {
    activeFilters = { ...values }
    page.value = 1
    return load()
  }

  function reset(values = initial) {
    Object.assign(filters, initial, values)
    return search()
  }

  function go(value) {
    if (page.value === value) return
    page.value = value
    return load()
  }

  function resize(value) {
    if (pageSize.value === value) return
    pageSize.value = value
    page.value = 1
    return load()
  }

  onBeforeUnmount(() => latest++)
  return { filters, items, total, page, pageSize, loading, error, load, search, reset, go, resize }
}

export async function allOptions(fetchPage, filters = {}) {
  const items = []
  for (let page = 1; ; page++) {
    const part = await fetchPage({ ...filters, page, pageSize: 100 })
    items.push(...part.items)
    if (items.length >= part.total || part.items.length === 0) return items
  }
}
