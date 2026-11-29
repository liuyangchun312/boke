<script setup>
import { onBeforeUnmount, reactive, ref } from 'vue'
import { KeyRound } from 'lucide-vue-next'
import { changeAdminPassword } from '../services/api'

defineProps({ username: { type: String, default: '' } })
const emit = defineEmits(['changed', 'expired', 'pending'])
const form = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' })
const pending = ref(false)
const error = ref('')
const controller = new AbortController()

const submit = async () => {
  if (pending.value) return
  error.value = ''
  if (!form.currentPassword) error.value = '请输入当前密码'
  else if (!form.newPassword.trim() || form.newPassword.length < 12 || new TextEncoder().encode(form.newPassword).length > 72) {
    error.value = '新密码至少需要 12 个字符，且不能超过 72 个 UTF-8 字节'
  } else if (form.newPassword !== form.confirmPassword) error.value = '两次输入的新密码不一致'
  else if (form.currentPassword === form.newPassword) error.value = '新密码不能与当前密码相同'
  if (error.value) return
  pending.value = true
  emit('pending', true)
  let changed = false
  let expired = false
  try {
    await changeAdminPassword({ ...form }, { signal: controller.signal })
    changed = true
    form.currentPassword = form.newPassword = form.confirmPassword = ''
  } catch (cause) {
    if (controller.signal.aborted) return
    if (cause?.status === 401 || cause?.status === 403) expired = true
    else error.value = cause?.message || '修改失败，请稍后重试'
  } finally {
    pending.value = false
    emit('pending', false)
  }
  if (changed) emit('changed')
  if (expired) emit('expired')
}

onBeforeUnmount(() => {
  controller.abort()
  form.currentPassword = form.newPassword = form.confirmPassword = ''
})
</script>

<template>
  <section class="admin-list-panel account-security">
    <div class="panel-heading"><div><p class="eyebrow">ACCOUNT / SECURITY</p><h2>修改登录密码</h2></div><KeyRound :size="22" aria-hidden="true" /></div>
    <form class="password-form" :aria-busy="pending" @submit.prevent="submit">
      <p class="password-intro">当前账号：<strong>{{ username }}</strong>。修改成功后，所有设备都需要使用新密码重新登录。</p>
      <input :value="username" type="text" name="username" autocomplete="username" hidden readonly />
      <fieldset :disabled="pending">
        <label for="current-password">当前密码</label>
        <input id="current-password" v-model="form.currentPassword" name="currentPassword" type="password" autocomplete="current-password" maxlength="1024" required />
        <label for="new-password">新密码</label>
        <input id="new-password" v-model="form.newPassword" name="newPassword" type="password" autocomplete="new-password" minlength="12" maxlength="72" aria-describedby="password-hint" required />
        <p id="password-hint" class="password-hint">至少 12 个字符，最多 72 个 UTF-8 字节（汉字通常占 3 个字节）。建议使用较长且独立的密码。</p>
        <label for="confirm-password">确认新密码</label>
        <input id="confirm-password" v-model="form.confirmPassword" name="confirmPassword" type="password" autocomplete="new-password" minlength="12" maxlength="72" required />
        <p v-if="error" class="login-error" role="alert">{{ error }}</p>
        <button class="primary-button" type="submit">{{ pending ? '正在修改…' : '保存新密码' }}<KeyRound :size="16" /></button>
      </fieldset>
    </form>
  </section>
</template>

<style scoped>
.account-security { max-width: 760px; }
.password-form { max-width: 540px; padding: 0 30px 34px; }
.password-intro { margin: 0 0 26px; color: #62665e; font-size: 13px; line-height: 1.9; overflow-wrap: anywhere; }
.password-intro strong { color: var(--ink); }
fieldset { min-width: 0; margin: 0; padding: 0; border: 0; }
label { display: block; margin-bottom: 9px; color: var(--ink); font-size: 13px; }
input:not([hidden]) { width: 100%; min-height: 46px; margin-bottom: 22px; padding: 10px 12px; border: 1px solid var(--paper-line); border-radius: 0; color: var(--ink); background: var(--paper); font: inherit; }
input:focus-visible { outline: 2px solid var(--coral-deep); outline-offset: 2px; }
.password-hint { margin: -12px 0 24px; color: #62665e; font-size: 12px; line-height: 1.8; }
.primary-button { margin-top: 6px; }
fieldset:disabled { opacity: .65; }
@media (max-width: 600px) { .password-form { padding: 0 18px 26px; } .primary-button { width: 100%; justify-content: center; } }
</style>
