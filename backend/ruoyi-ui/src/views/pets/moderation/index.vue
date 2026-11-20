<template>
  <div class="app-container">
    <el-tabs v-model="tab">
      <el-tab-pane label="审核队列" name="audit">
        <el-form :inline="true" size="small">
          <el-form-item>
            <el-button icon="el-icon-refresh" @click="loadAudits">刷新</el-button>
            <el-button type="warning" plain icon="el-icon-download" @click="exportAudits">导出 Excel</el-button>
          </el-form-item>
        </el-form>
        <el-table v-loading="auditLoading" :data="audits" size="small" border>
          <el-table-column label="ID" prop="id" width="80" />
          <el-table-column label="目标类型" prop="targetType" width="100" />
          <el-table-column label="目标 ID" prop="targetId" width="100" />
          <el-table-column label="来源" prop="source" width="100" />
          <el-table-column label="父任务" width="90">
            <template slot-scope="scope">
              <span v-if="scope.row.parentAuditId">{{ scope.row.parentAuditId }}</span>
              <span v-else class="muted">主任务</span>
            </template>
          </el-table-column>
          <el-table-column label="回调追踪" prop="providerTraceId" width="150" show-overflow-tooltip />
          <el-table-column label="机审" prop="machineStatus" width="100" />
          <el-table-column label="人工" prop="humanStatus" width="100" />
          <el-table-column label="驳回原因" prop="rejectReason" min-width="180" />
          <el-table-column label="创建时间" prop="createdAt" width="180" />
          <el-table-column label="操作" width="220" align="center">
            <template slot-scope="scope">
              <el-button type="text" size="mini" @click="review(scope.row, true)">通过</el-button>
              <el-button type="text" size="mini" style="color: #f56c6c" @click="review(scope.row, false)">驳回</el-button>
              <el-button
                v-if="scope.row.targetType === 'post'"
                type="text"
                size="mini"
                style="color: #e6a23c"
                @click="takeDown(scope.row)"
              >下架</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="举报处理" name="reports">
        <el-form :inline="true" size="small">
          <el-form-item>
            <el-button icon="el-icon-refresh" @click="loadReports">刷新</el-button>
            <el-button type="warning" plain icon="el-icon-download" @click="exportReports">导出 Excel</el-button>
          </el-form-item>
        </el-form>
        <el-table v-loading="reportLoading" :data="reports" size="small" border>
          <el-table-column label="ID" prop="id" width="80" />
          <el-table-column label="目标类型" prop="targetType" width="100" />
          <el-table-column label="目标 ID" prop="targetId" width="100" />
          <el-table-column label="举报人" prop="reporterId" width="100" />
          <el-table-column label="原因" prop="reason" width="140" />
          <el-table-column label="补充说明" prop="detail" min-width="200" />
          <el-table-column label="状态" prop="status" width="100" />
          <el-table-column label="操作" width="180" align="center">
            <template slot-scope="scope">
              <el-button type="text" size="mini" @click="report(scope.row, true)">受理</el-button>
              <el-button type="text" size="mini" @click="report(scope.row, false)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
import { listResource, reviewAudit, takeDownPost, handleReport } from '@/api/pets'

export default {
  name: 'PetsModeration',
  data() {
    return {
      tab: 'audit',
      auditLoading: false,
      reportLoading: false,
      audits: [],
      reports: []
    }
  },
  created() {
    this.loadAudits()
    this.loadReports()
  },
  methods: {
    exportAudits() {
      this.download('pet-admin/content/audit-tasks/export', {}, `审核任务-${new Date().getTime()}.xlsx`)
    },
    exportReports() {
      this.download('pet-admin/content/reports/export', {}, `举报数据-${new Date().getTime()}.xlsx`)
    },
    loadAudits() {
      this.auditLoading = true
      listResource('audit-tasks', { pageNum: 1, pageSize: 100 })
        .then(res => {
          this.audits = (res.rows || []).filter(row => row.humanStatus === 'pending')
        })
        .finally(() => { this.auditLoading = false })
    },
    loadReports() {
      this.reportLoading = true
      listResource('reports', { pageNum: 1, pageSize: 100 })
        .then(res => {
          this.reports = (res.rows || []).filter(row => row.status === 'pending')
        })
        .finally(() => { this.reportLoading = false })
    },
    review(row, approved) {
      const action = () => {
        reviewAudit(row.id, { approved, reason: this.reasonText })
          .then(() => {
            this.$message.success(approved ? '已通过' : '已驳回')
            this.loadAudits()
          })
      }
      if (approved) {
        this.$modal.confirm(`确认通过 ${row.targetType} #${row.targetId}？`).then(action).catch(() => {})
        return
      }
      this.$prompt('请输入驳回原因（必填）', '驳回内容', {
        inputValidator: value => (value && value.trim() ? true : '驳回原因不能为空')
      }).then(({ value }) => {
        this.reasonText = value
        action()
      }).catch(() => {})
    },
    takeDown(row) {
      this.$prompt('请输入下架原因', '下架内容', {
        inputValidator: value => (value && value.trim() ? true : '下架原因不能为空')
      }).then(({ value }) => {
        takeDownPost(row.targetId, { reason: value }).then(() => {
          this.$message.success('已下架')
          this.loadAudits()
        })
      }).catch(() => {})
    },
    report(row, accepted) {
      const note = accepted ? '内容已下架' : '举报不成立'
      this.$modal.confirm(`确认${accepted ? '受理' : '驳回'}举报 #${row.id}？`)
        .then(() => handleReport(row.id, { accepted, reason: note }))
        .then(() => {
          this.$message.success('已处理')
          this.loadReports()
        })
        .catch(() => {})
    }
  }
}
</script>

<style scoped>
.muted {
  color: #909399;
  font-size: 12px;
}
</style>
