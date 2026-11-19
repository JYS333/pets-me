<template>
  <div class="app-container">
    <el-tabs v-model="tab" @tab-click="loadCurrent">
      <el-tab-pane label="宠物" name="pets" />
      <el-tab-pane label="帖子" name="posts" />
      <el-tab-pane label="投票" name="votes" />
    </el-tabs>

    <el-form :inline="true" size="small">
      <el-form-item label="关键词">
        <el-input v-model="keyword" placeholder="按 ID / 昵称 / 内容过滤" clearable style="width: 240px" />
      </el-form-item>
      <el-form-item>
        <el-button icon="el-icon-refresh" @click="loadCurrent">刷新</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="filtered" size="small" border>
      <el-table-column v-for="column in columns" :key="column.prop" :label="column.label" :prop="column.prop" :width="column.width" :min-width="column.minWidth" show-overflow-tooltip />
      <el-table-column v-if="tab === 'posts'" label="操作" width="120" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" style="color: #e6a23c" @click="takeDown(scope.row)">下架</el-button>
        </template>
      </el-table-column>
      <el-table-column v-if="tab === 'votes'" label="操作" width="160" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="showOptions(scope.row)">查看选项</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="'投票选项 #' + (currentVote && currentVote.id)" :visible.sync="optionsOpen" width="680px">
      <el-table :data="voteOptions" size="small" border>
        <el-table-column label="选项" prop="text" min-width="200" />
        <el-table-column label="票数" prop="voteCount" width="100" />
        <el-table-column label="配图" min-width="220">
          <template slot-scope="scope">
            <el-link v-if="scope.row.imageUrl" :href="scope.row.imageUrl" target="_blank" type="primary">查看</el-link>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script>
import { listResource, takeDownPost } from '@/api/pets'

export default {
  name: 'PetsContent',
  data() {
    return {
      tab: 'pets',
      loading: false,
      rows: [],
      keyword: '',
      optionsOpen: false,
      currentVote: null,
      voteOptions: []
    }
  },
  computed: {
    columns() {
      if (this.tab === 'posts') {
        return [
          { prop: 'id', label: 'ID', width: 80 },
          { prop: 'userId', label: '作者', width: 100 },
          { prop: 'cardType', label: '类型', width: 90 },
          { prop: 'content', label: '内容', minWidth: 260 },
          { prop: 'categoryL1Id', label: '分类', width: 110 },
          { prop: 'provinceName', label: 'IP 属地', width: 110 },
          { prop: 'reviewStatus', label: '审核状态', width: 110 },
          { prop: 'likeCount', label: '点赞', width: 80 },
          { prop: 'publishedAt', label: '发布时间', width: 170 }
        ]
      }
      if (this.tab === 'votes') {
        return [
          { prop: 'id', label: 'ID', width: 80 },
          { prop: 'postId', label: '帖子', width: 90 },
          { prop: 'question', label: '问题', minWidth: 260 },
          { prop: 'status', label: '状态', width: 100 },
          { prop: 'totalVotes', label: '票数', width: 90 },
          { prop: 'deadlineAt', label: '截止', width: 170 }
        ]
      }
      return [
        { prop: 'id', label: 'ID', width: 80 },
        { prop: 'adminUserId', label: '主管理员', width: 110 },
        { prop: 'name', label: '昵称', width: 140 },
        { prop: 'categoryNameSnapshot', label: '分类', width: 140 },
        { prop: 'gender', label: '性别', width: 90 },
        { prop: 'visibility', label: '可见性', width: 100 },
        { prop: 'likeCount', label: '获赞', width: 90 },
        { prop: 'mbtiTypeCode', label: 'MBTI', width: 100 }
      ]
    },
    filtered() {
      const keyword = (this.keyword || '').trim()
      if (!keyword) return this.rows
      return this.rows.filter(row => JSON.stringify(row).indexOf(keyword) >= 0)
    }
  },
  created() {
    this.loadCurrent()
  },
  methods: {
    loadCurrent() {
      this.loading = true
      listResource(this.tab, { pageNum: 1, pageSize: 100 })
        .then(res => {
          this.rows = res.rows || []
        })
        .finally(() => { this.loading = false })
    },
    takeDown(row) {
      this.$prompt('请输入下架原因', '下架内容', {
        inputValidator: value => (value && value.trim() ? true : '下架原因不能为空')
      }).then(({ value }) => {
        takeDownPost(row.id, { reason: value }).then(() => {
          this.$message.success('已下架')
          this.loadCurrent()
        })
      }).catch(() => {})
    },
    showOptions(row) {
      this.currentVote = row
      listResource('vote-options', { pageNum: 1, pageSize: 20 })
        .then(res => {
          this.voteOptions = (res.rows || []).filter(item => item.voteId === row.id)
          this.optionsOpen = true
        })
    }
  }
}
</script>
