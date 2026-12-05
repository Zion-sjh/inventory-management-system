import { computed, shallowRef } from 'vue'
import { auth } from '../api'
import { clearCsrf } from '../api/http'

export const currentUser = shallowRef(null)
export const isAdmin = computed(() => currentUser.value?.role === 'ADMIN')
let checking
let revision = 0

export function clearSession() {
  revision++
  currentUser.value = null
  checking = undefined
  clearCsrf()
}

export async function restoreSession() {
  if (!checking) {
    const version = revision
    checking = auth.me(true).then(user => {
      if (version === revision) currentUser.value = user
      return currentUser.value
    }).catch(error => {
      if (error.status !== 401) throw error
      if (version === revision) clearSession()
      return null
    }).finally(() => {
      if (version === revision) checking = undefined
    })
  }
  return checking
}

export async function signIn(body) {
  await auth.login(body)
  clearCsrf()
  await auth.csrf()
  return restoreSession()
}

export async function signOut() {
  try {
    await auth.logout()
  } catch (error) {
    if (error.status !== 401) throw error
  }
  clearSession()
}
