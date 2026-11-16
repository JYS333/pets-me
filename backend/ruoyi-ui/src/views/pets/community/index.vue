<template>
  <div class="app-container">
    <el-form :inline="true">
      <el-form-item label="数据资源">
        <el-select v-model="resource" filterable @change="handleResourceChange">
          <el-option
            v-for="item in resources"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" @click="loadData">查询</el-button>
        <el-button
          v-if="currentResource.primaryKey"
          v-hasPermi="[currentResource.permission + ':add']"
          type="success"
          icon="el-icon-plus"
          @click="openEditor()"
        >
          新增
        </el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" border>
      <el-table-column
        v-for="column in currentResource.columns"
        :key="column.prop"
        :prop="column.prop"
        :label="column.label"
        :min-width="column.width || 120"
        show-overflow-tooltip
      />
      <el-table-column label="操作" width="260" fixed="right">
        <template slot-scope="scope">
          <el-button
            v-if="currentResource.primaryKey"
            v-hasPermi="[currentResource.permission + ':edit']"
            type="text"
            icon="el-icon-edit"
            @click="openEditor(scope.row)"
          >
            编辑
          </el-button>
          <el-button
            v-if="resource === 'posts'"
            v-hasPermi="['pets:audit:edit']"
            type="text"
            @click="review(scope.row, true)"
          >
            通过
          </el-button>
          <el-button
            v-if="resource === 'posts'"
            v-hasPermi="['pets:audit:edit']"
            type="text"
            @click="review(scope.row, false)"
          >
            驳回
          </el-button>
          <el-button
            v-if="resource === 'reports' && scope.row.status === 'pending'"
            v-hasPermi="['pets:report:edit']"
            type="text"
            @click="handleReport(scope.row, true)"
          >
            受理
          </el-button>
          <el-button
            v-if="resource === 'reports' && scope.row.status === 'pending'"
            v-hasPermi="['pets:report:edit']"
            type="text"
            @click="handleReport(scope.row, false)"
          >
            驳回
          </el-button>
          <el-button
            v-if="currentResource.primaryKey"
            v-hasPermi="[currentResource.permission + ':remove']"
            type="text"
            icon="el-icon-delete"
            class="danger-action"
            @click="removeRow(scope.row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="loadData"
    />

    <el-dialog :title="editorTitle" :visible.sync="editorVisible" width="720px">
      <el-input
        v-model="editorJson"
        type="textarea"
        :rows="20"
        placeholder="请输入资源 JSON"
      />
      <span slot="footer">
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEditor">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import request from '@/utils/request'

const RESOURCES = [
  { label: '用户资料', value: 'profiles', permission: 'pets:profile', primaryKey: true, columns: [{ prop: 'userId', label: '用户ID' }, { prop: 'nickname', label: '昵称' }, { prop: 'postCount', label: '帖子数' }, { prop: 'likeCount', label: '获赞数' }] },
  { label: '宠物档案', value: 'pets', permission: 'pets:pet', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'userId', label: '主人ID' }, { prop: 'name', label: '昵称' }, { prop: 'species', label: '物种' }, { prop: 'visibility', label: '可见性' }, { prop: 'status', label: '状态' }] },
  { label: '健康记录', value: 'care-records', permission: 'pets:care', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'type', label: '类型' }, { prop: 'title', label: '标题' }, { prop: 'nextDueAt', label: '到期日' }] },
  { label: '成长时间轴', value: 'timeline', permission: 'pets:timeline', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'content', label: '内容' }, { prop: 'happenedAt', label: '发生时间' }] },
  { label: '大事年表', value: 'milestones', permission: 'pets:milestone', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'type', label: '类型' }, { prop: 'title', label: '标题' }, { prop: 'happenedAt', label: '日期' }] },
  { label: '媒体文件', value: 'media', permission: 'pets:media', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'ownerUserId', label: '上传人' }, { prop: 'mime', label: '类型' }, { prop: 'size', label: '大小' }, { prop: 'status', label: '状态' }] },
  { label: '帖子', value: 'posts', permission: 'pets:post', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'userId', label: '作者' }, { prop: 'cardType', label: '类型' }, { prop: 'content', label: '内容', width: 260 }, { prop: 'reviewStatus', label: '审核状态' }, { prop: 'likeCount', label: '点赞数' }] },
  { label: '帖子图片', value: 'post-images', permission: 'pets:postImage', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'postId', label: '帖子ID' }, { prop: 'mediaFileId', label: '媒体ID' }, { prop: 'sortOrder', label: '顺序' }] },
  { label: '点赞关系', value: 'post-likes', permission: 'pets:postLike', primaryKey: false, columns: [{ prop: 'postId', label: '帖子ID' }, { prop: 'userId', label: '用户ID' }, { prop: 'createdAt', label: '时间' }] },
  { label: '推荐排除', value: 'feed-dismissals', permission: 'pets:dismissal', primaryKey: false, columns: [{ prop: 'postId', label: '帖子ID' }, { prop: 'userId', label: '用户ID' }, { prop: 'createdAt', label: '时间' }] },
  { label: '投票', value: 'votes', permission: 'pets:vote', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'postId', label: '帖子ID' }, { prop: 'question', label: '问题', width: 260 }, { prop: 'status', label: '状态' }, { prop: 'totalVotes', label: '票数' }, { prop: 'deadlineAt', label: '截止时间' }] },
  { label: '投票选项', value: 'vote-options', permission: 'pets:voteOption', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'voteId', label: '投票ID' }, { prop: 'text', label: '选项' }, { prop: 'voteCount', label: '票数' }] },
  { label: '投票记录', value: 'vote-ballots', permission: 'pets:ballot', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'voteId', label: '投票ID' }, { prop: 'userId', label: '用户ID' }, { prop: 'reason', label: '理由', width: 260 }] },
  { label: '站内消息', value: 'messages', permission: 'pets:message', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'userId', label: '接收人' }, { prop: 'messageType', label: '类型' }, { prop: 'title', label: '标题' }, { prop: 'isRead', label: '已读' }] },
  { label: '审核任务', value: 'audit-tasks', permission: 'pets:audit', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'targetType', label: '目标类型' }, { prop: 'targetId', label: '目标ID' }, { prop: 'machineStatus', label: '机审' }, { prop: 'humanStatus', label: '人工' }] },
  { label: '举报', value: 'reports', permission: 'pets:report', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'targetType', label: '目标类型' }, { prop: 'targetId', label: '目标ID' }, { prop: 'reason', label: '原因' }, { prop: 'status', label: '状态' }] },
  { label: '形象配置', value: 'avatar-configs', permission: 'pets:avatar', primaryKey: false, columns: [{ prop: 'petId', label: '宠物ID' }, { prop: 'baseId', label: '基底' }, { prop: 'renderStatus', label: '渲染状态' }, { prop: 'renderTaskId', label: '任务ID' }] },
  { label: '媒体清理', value: 'media-cleanup', permission: 'pets:mediaCleanup', primaryKey: true, columns: [{ prop: 'id', label: 'ID' }, { prop: 'objectKey', label: '对象键', width: 260 }, { prop: 'status', label: '状态' }, { prop: 'retryCount', label: '重试次数' }, { prop: 'lastError', label: '错误' }] }
]

export default {
  name: 'PetsCommunity',
  data() {
    return {
      resources: RESOURCES,
      resource: 'posts',
      loading: false,
      rows: [],
      total: 0,
      queryParams: { pageNum: 1, pageSize: 10 },
      editorVisible: false,
      editorTitle: '',
      editorJson: '',
      editing: false
    }
  },
  computed: {
    currentResource() {
      return this.resources.find(item => item.value === this.resource) || this.resources[0]
    }
  },
  created() {
    if (this.$route.path.includes('/audit')) this.resource = 'audit-tasks'
    if (this.$route.path.includes('/reports')) this.resource = 'reports'
    if (this.$route.path.includes('/cleanup')) this.resource = 'media-cleanup'
    this.loadData()
  },
  methods: {
    handleResourceChange() {
      this.queryParams.pageNum = 1
      this.loadData()
    },
    loadData() {
      this.loading = true
      request({
        url: `/pet-admin/${this.resource}/list`,
        method: 'get',
        params: this.queryParams
      }).then(response => {
        this.rows = response.rows || []
        this.total = response.total || 0
      }).finally(() => {
        this.loading = false
      })
    },
    openEditor(row) {
      this.editing = Boolean(row)
      this.editorTitle = this.editing ? '编辑数据' : '新增数据'
      this.editorJson = JSON.stringify(row || {}, null, 2)
      this.editorVisible = true
    },
    saveEditor() {
      let payload
      try {
        payload = JSON.parse(this.editorJson)
      } catch (error) {
        this.$modal.msgError('JSON 格式无效')
        return
      }
      request({
        url: `/pet-admin/${this.resource}`,
        method: this.editing ? 'put' : 'post',
        data: payload
      }).then(() => {
        this.$modal.msgSuccess('保存成功')
        this.editorVisible = false
        this.loadData()
      })
    },
    removeRow(row) {
      const id = row.id || row.userId || row.petId
      this.$modal.confirm(`确认删除 ${id}？`).then(() => request({
        url: `/pet-admin/${this.resource}/${id}`,
        method: 'delete'
      })).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.loadData()
      }).catch(() => {})
    },
    review(row, approved) {
      const reason = approved ? '' : window.prompt('请输入驳回原因')
      if (!approved && !reason) return
      request({
        url: `/pet-admin/moderation/posts/${row.id}/review`,
        method: 'post',
        data: { approved, reason }
      }).then(() => {
        this.$modal.msgSuccess('审核完成')
        this.loadData()
      })
    },
    handleReport(row, accepted) {
      const reason = window.prompt(accepted ? '请输入处理说明' : '请输入驳回说明') || ''
      request({
        url: `/pet-admin/moderation/reports/${row.id}/handle`,
        method: 'post',
        data: { accepted, reason }
      }).then(() => {
        this.$modal.msgSuccess('举报已处理')
        this.loadData()
      })
    }
  }
}
</script>

<style scoped>
.danger-action {
  color: #f56c6c;
}
</style>
