<template>
  <div class="app-container">
    <el-form :inline="true" size="small">
      <el-form-item>
        <el-button type="primary" icon="el-icon-refresh" @click="loadPeriods">刷新批次</el-button>
        <el-button icon="el-icon-trophy" @click="settle('week')">结算上周榜单</el-button>
        <el-button icon="el-icon-trophy" @click="settle('month')">结算上月榜单</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="periods" size="small" border highlight-current-row @current-change="handleSelect">
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="类型" prop="periodType" width="90" />
      <el-table-column label="开始" prop="periodStart" width="120" />
      <el-table-column label="结束" prop="periodEnd" width="120" />
      <el-table-column label="分类" prop="categoryL1NameSnapshot" width="140" />
      <el-table-column label="状态" prop="status" width="100" />
      <el-table-column label="发布时间" prop="publishedAt" width="180" />
    </el-table>

    <el-divider content-position="left">榜单条目（{{ selectedPeriod ? selectedPeriod.categoryL1NameSnapshot + ' ' + selectedPeriod.periodStart : '未选择批次' }}）</el-divider>

    <el-table v-loading="itemLoading" :data="items" size="small" border>
      <el-table-column label="名次" prop="rankNo" width="80" />
      <el-table-column label="宠物" prop="nameSnapshot" min-width="140" />
      <el-table-column label="分类" prop="categoryNameSnapshot" width="140" />
      <el-table-column label="获赞" prop="likeCount" width="100" />
      <el-table-column label="头像" min-width="220">
        <template slot-scope="scope">
          <el-link v-if="scope.row.photoUrl" :href="scope.row.photoUrl" target="_blank" type="primary">
            {{ scope.row.photoUrl }}
          </el-link>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
import { listResource, settleRanking } from '@/api/pets'

export default {
  name: 'PetsRanking',
  data() {
    return {
      loading: false,
      itemLoading: false,
      periods: [],
      items: [],
      selectedPeriod: null
    }
  },
  created() {
    this.loadPeriods()
  },
  methods: {
    loadPeriods() {
      this.loading = true
      listResource('ranking-periods', { pageNum: 1, pageSize: 100 })
        .then(res => {
          this.periods = (res.rows || []).slice().sort((a, b) => (b.id - a.id))
        })
        .finally(() => { this.loading = false })
    },
    handleSelect(row) {
      if (!row) return
      this.selectedPeriod = row
      this.itemLoading = true
      listResource('ranking-snapshots', { pageNum: 1, pageSize: 50, periodId: row.id })
        .then(res => {
          this.items = (res.rows || [])
            .filter(item => item.periodId === row.id)
            .sort((a, b) => a.rankNo - b.rankNo)
        })
        .finally(() => { this.itemLoading = false })
    },
    settle(period) {
      this.$modal.confirm(`确认结算${period === 'week' ? '上周' : '上月'}榜单？`).then(() => {
        settleRanking(period).then(res => {
          this.$message.success(`已发布 ${res.data ? res.data.published : 0} 个榜单批次`)
          this.loadPeriods()
        })
      }).catch(() => {})
    }
  }
}
</script>
