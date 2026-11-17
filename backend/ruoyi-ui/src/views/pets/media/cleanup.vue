<template>
  <div class="app-container">
    <el-form :inline="true" size="small">
      <el-form-item>
        <el-button type="primary" icon="el-icon-delete" @click="triggerCleanup">执行清理</el-button>
        <el-button icon="el-icon-refresh" @click="loadTasks">刷新</el-button>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="status" clearable placeholder="全部" style="width: 140px" @change="loadTasks">
          <el-option label="待清理" value="pending" />
          <el-option label="完成" value="done" />
          <el-option label="失败" value="failed" />
        </el-select>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="tasks" size="small" border>
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="存储" prop="storageType" width="90" />
      <el-table-column label="对象键" prop="objectKey" min-width="260" />
      <el-table-column label="状态" prop="status" width="100" />
      <el-table-column label="重试次数" prop="retryCount" width="100" />
      <el-table-column label="最近错误" prop="lastError" min-width="220" />
      <el-table-column label="更新时间" prop="updatedAt" width="180" />
    </el-table>
  </div>
</template>

<script>
import { listResource, mediaCleanup } from '@/api/pets'

export default {
  name: 'PetsMediaCleanup',
  data() {
    return { loading: false, tasks: [], status: '' }
  },
  created() {
    this.loadTasks()
  },
  methods: {
    loadTasks() {
      this.loading = true
      listResource('media-cleanup', { pageNum: 1, pageSize: 100 })
        .then(res => {
          const rows = res.rows || []
          this.tasks = this.status ? rows.filter(row => row.status === this.status) : rows
        })
        .finally(() => { this.loading = false })
    },
    triggerCleanup() {
      mediaCleanup().then(res => {
        this.$message.success(`已处理 ${res.data ? res.data.processed : 0} 项`)
        this.loadTasks()
      })
    }
  }
}
</script>
