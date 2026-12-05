import http, { csrfToken } from './http'

const paged = path => params => http.get(path, { params })
export const health = () => http.get('/health')
export const auth = {
  csrf: csrfToken,
  login: body => http.post('/auth/login', body, { quiet401: true }),
  me: (quiet401 = false) => http.get('/auth/me', { quiet401 }),
  logout: () => http.post('/auth/logout'),
}

export const products = {
  list: paged('/products'),
  get: id => http.get('/products/' + id),
  create: body => http.post('/products', body),
  update: (id, body) => http.put('/products/' + id, body),
  status: (id, status) => http.patch('/products/' + id + '/status', { status }),
}
export const categories = {
  list: paged('/categories'),
  create: body => http.post('/categories', body),
  update: (id, body) => http.put('/categories/' + id, body),
  remove: id => http.delete('/categories/' + id),
}
export const suppliers = {
  list: paged('/suppliers'),
  create: body => http.post('/suppliers', body),
  update: (id, body) => http.put('/suppliers/' + id, body),
  status: (id, status) => http.patch('/suppliers/' + id + '/status', { status }),
}
export const stockIn = { list: paged('/stock-in'), create: body => http.post('/stock-in', body) }
export const stockOut = { list: paged('/stock-out'), create: body => http.post('/stock-out', body) }
export const inventory = {
  list: paged('/inventory'),
  warnings: paged('/inventory/warnings'),
  history: (id, params) => http.get('/inventory/' + id + '/history', { params }),
}
export const dashboard = {
  summary: () => http.get('/dashboard/summary'),
  trends: () => http.get('/dashboard/trends'),
  categories: () => http.get('/dashboard/categories'),
}
export const users = {
  list: paged('/users'),
  create: body => http.post('/users', body),
  update: (id, body) => http.put('/users/' + id, body),
  status: (id, status) => http.patch('/users/' + id + '/status', { status }),
  password: (id, password) => http.put('/users/' + id + '/password', { password }),
}
