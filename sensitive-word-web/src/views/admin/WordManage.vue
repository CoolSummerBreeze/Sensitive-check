<template>
  <div class="page">
    <div class="shell">
      <div class="toolbar">
        <h1>词库管理</h1>
        <div>
          <el-button v-if="tab === 'deny'" :loading="importing" @click="importSystem">导入系统词库</el-button>
          <el-button @click="logout">退出</el-button>
        </div>
      </div>
      <el-tabs v-model="tab" @tab-change="load">
        <el-tab-pane label="违禁词" name="deny" />
        <el-tab-pane label="白名单" name="allow" />
      </el-tabs>
      <el-form class="word-form" :inline="true" @submit.prevent="save">
        <el-input v-model="form.word" placeholder="词条" />
        <el-input v-model="form.category" placeholder="分类" />
        <el-input v-model="form.replacement" placeholder="建议替换" />
        <el-input v-model="form.reason" placeholder="原因" />
        <el-button type="primary" :loading="saving" @click="save">新增</el-button>
      </el-form>
      <div class="word-search">
        <el-input v-model="keyword" clearable placeholder="搜索词条、分类、标签" @keyup.enter="search" />
        <el-button @click="search">搜索</el-button>
      </div>
      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="word" label="词条" />
        <el-table-column prop="category" label="分类" />
        <el-table-column prop="replacement" label="建议替换" />
        <el-table-column prop="reason" label="原因" />
        <el-table-column prop="enabled" label="状态">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220">
          <template #default="{ row }">
            <el-button size="small" @click="toggle(row)">{{ row.enabled ? '禁用' : '启用' }}</el-button>
            <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pager"
        layout="prev, pager, next, sizes, total"
        :total="total"
        :current-page="page"
        :page-size="size"
        :page-sizes="[20, 50, 100]"
        @current-change="changePage"
        @size-change="changeSize"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminApi } from '../../api/admin'
import { useAdminAuthStore } from '../../stores/adminAuth'

const router = useRouter()
const auth = useAdminAuthStore()
const tab = ref<'deny' | 'allow'>('deny')
const rows = ref<any[]>([])
const keyword = ref('')
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const importing = ref(false)
const form = reactive({ word: '', category: '', replacement: '', reason: '' })

if (!auth.token) {
  router.push('/admin/login')
}

onMounted(load)

async function load() {
  loading.value = true
  try {
    const response = tab.value === 'deny'
      ? await adminApi.listWords(keyword.value, page.value, size.value)
      : await adminApi.listAllowWords(keyword.value, page.value, size.value)
    rows.value = response.data.data.records
    total.value = response.data.data.total
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    const payload = { ...form, enabled: true }
    if (tab.value === 'deny') {
      await adminApi.createWord(payload)
    } else {
      await adminApi.createAllowWord(payload)
    }
    Object.assign(form, { word: '', category: '', replacement: '', reason: '' })
    page.value = 1
    await load()
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function toggle(row: any) {
  if (tab.value === 'deny') {
    row.enabled ? await adminApi.disableWord(row.id) : await adminApi.enableWord(row.id)
    await load()
  }
}

async function remove(row: any) {
  tab.value === 'deny' ? await adminApi.deleteWord(row.id) : await adminApi.deleteAllowWord(row.id)
  await load()
}

async function importSystem() {
  importing.value = true
  try {
    const response = await adminApi.importSystemWords()
    ElMessage.success(`已导入 ${response.data.data} 个系统词`)
    page.value = 1
    await load()
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '导入失败')
  } finally {
    importing.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function changePage(nextPage: number) {
  page.value = nextPage
  load()
}

function changeSize(nextSize: number) {
  size.value = nextSize
  page.value = 1
  load()
}

function logout() {
  auth.logout()
  router.push('/admin/login')
}
</script>
