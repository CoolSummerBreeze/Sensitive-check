<template>
  <div class="page">
    <div class="shell">
      <div class="toolbar">
        <h1>违禁词检测</h1>
        <el-button @click="logout">退出</el-button>
      </div>
      <el-input v-model="text" type="textarea" :rows="9" maxlength="10000" show-word-limit placeholder="输入需要检测的文本" />
      <div class="actions">
        <el-select v-model="replaceMode" style="width: 180px">
          <el-option label="建议替换" value="SUGGESTION" />
          <el-option label="星号脱敏" value="MASK" />
          <el-option label="只检测" value="NONE" />
        </el-select>
        <el-button type="primary" :loading="loading" @click="detect">检测</el-button>
      </div>
      <el-alert v-if="result" :type="result.contains ? 'warning' : 'success'" :title="result.contains ? `命中 ${result.hitCount} 处` : '未命中违禁词'" show-icon />
      <el-card v-if="result" class="result-card">
        <template #header>修改结果</template>
        <pre>{{ result.modifiedText }}</pre>
      </el-card>
      <el-table v-if="result?.hits?.length" :data="result.hits" class="result-card">
        <el-table-column prop="word" label="命中词" />
        <el-table-column prop="category" label="分类" />
        <el-table-column prop="replacement" label="建议替换" />
        <el-table-column prop="reason" label="原因" />
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userApi } from '../../api/user'
import { useUserAuthStore } from '../../stores/userAuth'

const router = useRouter()
const auth = useUserAuthStore()
const text = ref('')
const replaceMode = ref<'SUGGESTION' | 'MASK' | 'NONE'>('SUGGESTION')
const loading = ref(false)
const result = ref<any>(null)

if (!auth.token) {
  router.push('/login')
}

async function detect() {
  loading.value = true
  try {
    const response = await userApi.detect({ text: text.value, replaceMode: replaceMode.value, includeDetails: true })
    result.value = response.data.data
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '检测失败')
  } finally {
    loading.value = false
  }
}

function logout() {
  auth.logout()
  router.push('/login')
}
</script>
