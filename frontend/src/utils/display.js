export const roleLabel = role => ({ ADMIN: '管理员', STAFF: '仓管员' })[role] ?? role
export const stockLabels = { NORMAL: '正常', LOW: '库存不足', OUT_OF_STOCK: '缺货' }
export const countText = value => value == null ? '—' : new Intl.NumberFormat('zh-CN').format(value)
export const dateText = value => value ? value.slice(0, 19).replace('T', ' ') : '—'
export const stockState = ({ stock, warningStock }) => stock === 0 ? 'OUT_OF_STOCK' : stock <= warningStock ? 'LOW' : 'NORMAL'
export const integer = value => /^\d+$/.test(value) && Number.isSafeInteger(Number(value)) && Number(value) <= 2147483647
export const money = value => /^[0-9]{1,10}(\.[0-9]{1,2})?$/.test(value)
export const passwordValid = value => value.trim() && value.length >= 8 && new TextEncoder().encode(value).length <= 72
