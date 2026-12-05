import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

export function useMutation() {
  const busy = ref(false)
  const error = ref('')

  async function run(action, doneText, confirmation) {
    if (busy.value) return false
    busy.value = true
    error.value = ''
    try {
      if (confirmation) {
        try {
          await ElMessageBox.confirm(confirmation, '请确认操作', {
            type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消', closeOnClickModal: false,
          })
        } catch { return false }
      }
      await action()
      ElMessage.success(doneText)
      return true
    } catch (failure) {
      error.value = failure.message
      ElMessage.error(failure.message)
      return false
    } finally { busy.value = false }
  }

  return { busy, error, run }
}
