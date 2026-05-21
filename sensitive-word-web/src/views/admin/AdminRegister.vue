<template>
  <div class="page auth-page">
    <el-form class="auth-panel" @submit.prevent="submit">
      <h1>管理员注册</h1>
      <el-form-item>
        <el-input v-model="form.username" placeholder="用户名" />
      </el-form-item>
      <el-form-item>
        <el-input v-model="form.password" type="password" placeholder="密码" show-password />
      </el-form-item>
      <el-button type="primary" native-type="submit" :loading="loading">注册并登录</el-button>
      <el-button text @click="$router.push('/admin/login')">已有账号</el-button>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAdminAuthStore } from '../../stores/adminAuth'

const router = useRouter()
const auth = useAdminAuthStore()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

async function submit() {
  loading.value = true
  try {
    await auth.register(form)
    router.push('/admin/words')
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>
