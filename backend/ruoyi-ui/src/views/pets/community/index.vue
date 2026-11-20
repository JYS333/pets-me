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
        <el-button type="warning" plain icon="el-icon-download" @click="exportCsv">导出 CSV</el-button>
        <el-button icon="el-icon-document" @click="exportJson">导出 JSON</el-button>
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
      <el-table-column v-if="imageField" label="预览" width="100">
        <template slot-scope="scope">
          <el-image
            v-if="scope.row[imageField]"
            :src="scope.row[imageField]"
            :preview-src-list="[scope.row[imageField]]"
            fit="cover"
            class="data-thumb"
          />
          <span v-else>-</span>
        </template>
      </el-table-column>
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
  { label: '用户资料', value: 'profiles', columns: [{ prop: 'userId', label: '用户ID' }, { prop: 'publicUserNo', label: '公开号' }, { prop: 'nickname', label: '昵称' }, { prop: 'followerCount', label: '粉丝' }, { prop: 'petCount', label: '宠物数' }, { prop: 'postCount', label: '帖子数' }] },
  { label: '分享配置', value: 'share-configs', columns: [{ prop: 'id', label: 'ID' }, { prop: 'configKey', label: '配置键' }, { prop: 'pageName', label: '页面' }, { prop: 'enabled', label: '启用' }, { prop: 'title', label: '标题', width: 240 }, { prop: 'linkPath', label: '链接', width: 240 }] },
  { label: '关注关系', value: 'user-follows', primaryKey: false, columns: [{ prop: 'followerId', label: '关注人' }, { prop: 'followeeId', label: '被关注人' }, { prop: 'createdAt', label: '时间' }] },
  { label: '宠物分类', value: 'categories', columns: [{ prop: 'id', label: 'ID' }, { prop: 'parentId', label: '父级' }, { prop: 'level', label: '层级' }, { prop: 'name', label: '名称' }, { prop: 'enabled', label: '启用' }, { prop: 'sortOrder', label: '顺序' }] },
  { label: '宠物档案', value: 'pets', columns: [{ prop: 'id', label: 'ID' }, { prop: 'adminUserId', label: '主管理员' }, { prop: 'name', label: '昵称' }, { prop: 'categoryNameSnapshot', label: '分类' }, { prop: 'visibility', label: '可见性' }, { prop: 'likeCount', label: '获赞' }] },
  { label: '宠物照片', value: 'pet-photos', columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'mediaFileId', label: '媒体ID' }, { prop: 'sortOrder', label: '顺序' }] },
  { label: '照片墙', value: 'photo-walls', primaryKey: false, columns: [{ prop: 'petId', label: '宠物ID' }, { prop: 'layoutId', label: '模板' }, { prop: 'mode', label: '模式' }, { prop: 'gap', label: '间距' }] },
  { label: '共同养护', value: 'care-members', columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'userId', label: '成员' }, { prop: 'slotNo', label: '槽位' }, { prop: 'joinedAt', label: '加入时间' }] },
  { label: '养护日志', value: 'care-member-logs', columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'userId', label: '用户ID' }, { prop: 'action', label: '动作' }, { prop: 'operatorId', label: '操作人' }, { prop: 'createdAt', label: '时间' }] },
  { label: '健康记录', value: 'care-records', columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'type', label: '类型' }, { prop: 'title', label: '标题' }, { prop: 'nextDueAt', label: '到期日' }] },
  { label: '时间线', value: 'timeline', columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'title', label: '标题' }, { prop: 'occurredAt', label: '发生时间' }, { prop: 'visibility', label: '可见性' }, { prop: 'origin', label: '来源' }] },
  { label: '时间线照片', value: 'timeline-photos', columns: [{ prop: 'id', label: 'ID' }, { prop: 'timelineEventId', label: '记录ID' }, { prop: 'mediaFileId', label: '媒体ID' }, { prop: 'sortOrder', label: '顺序' }] },
  { label: '宠物点赞', value: 'pet-likes', primaryKey: false, columns: [{ prop: 'petId', label: '宠物ID' }, { prop: 'userId', label: '用户ID' }, { prop: 'createdAt', label: '时间' }] },
  { label: '周获赞', value: 'pet-weekly-stats', primaryKey: false, columns: [{ prop: 'petId', label: '宠物ID' }, { prop: 'weekStart', label: '周起始' }, { prop: 'likeCount', label: '获赞' }] },
  { label: '榜单批次', value: 'ranking-periods', columns: [{ prop: 'id', label: 'ID' }, { prop: 'periodType', label: '类型' }, { prop: 'periodStart', label: '开始' }, { prop: 'periodEnd', label: '结束' }, { prop: 'categoryL1Id', label: '一级分类' }, { prop: 'status', label: '状态' }] },
  { label: '榜单条目', value: 'ranking-snapshots', columns: [{ prop: 'id', label: 'ID' }, { prop: 'periodId', label: '批次' }, { prop: 'rankNo', label: '名次' }, { prop: 'nameSnapshot', label: '宠物' }, { prop: 'likeCount', label: '获赞' }] },
  { label: '媒体文件', value: 'media', columns: [{ prop: 'id', label: 'ID' }, { prop: 'ownerUserId', label: '上传人' }, { prop: 'mime', label: '类型' }, { prop: 'size', label: '大小' }, { prop: 'status', label: '状态' }] },
  { label: '帖子', value: 'posts', columns: [{ prop: 'id', label: 'ID' }, { prop: 'userId', label: '作者' }, { prop: 'cardType', label: '类型' }, { prop: 'content', label: '内容', width: 260 }, { prop: 'reviewStatus', label: '审核状态' }, { prop: 'likeCount', label: '点赞数' }] },
  { label: '帖子图片', value: 'post-images', columns: [{ prop: 'id', label: 'ID' }, { prop: 'postId', label: '帖子ID' }, { prop: 'mediaFileId', label: '媒体ID' }, { prop: 'sortOrder', label: '顺序' }] },
  { label: '点赞关系', value: 'post-likes', primaryKey: false, columns: [{ prop: 'postId', label: '帖子ID' }, { prop: 'userId', label: '用户ID' }, { prop: 'createdAt', label: '时间' }] },
  { label: '推荐排除', value: 'feed-dismissals', primaryKey: false, columns: [{ prop: 'postId', label: '帖子ID' }, { prop: 'userId', label: '用户ID' }, { prop: 'createdAt', label: '时间' }] },
  { label: '投票', value: 'votes', columns: [{ prop: 'id', label: 'ID' }, { prop: 'postId', label: '帖子ID' }, { prop: 'question', label: '问题', width: 260 }, { prop: 'status', label: '状态' }, { prop: 'totalVotes', label: '票数' }, { prop: 'deadlineAt', label: '截止时间' }] },
  { label: '投票选项', value: 'vote-options', columns: [{ prop: 'id', label: 'ID' }, { prop: 'voteId', label: '投票ID' }, { prop: 'text', label: '选项' }, { prop: 'voteCount', label: '票数' }] },
  { label: '投票补充图', value: 'vote-images', columns: [{ prop: 'id', label: 'ID' }, { prop: 'voteId', label: '投票ID' }, { prop: 'mediaFileId', label: '媒体ID' }, { prop: 'sortOrder', label: '顺序' }] },
  { label: '投票记录', value: 'vote-ballots', columns: [{ prop: 'id', label: 'ID' }, { prop: 'voteId', label: '投票ID' }, { prop: 'userId', label: '用户ID' }, { prop: 'reason', label: '理由', width: 260 }] },
  { label: '站内消息', value: 'messages', columns: [{ prop: 'id', label: 'ID' }, { prop: 'userId', label: '接收人' }, { prop: 'messageType', label: '类型' }, { prop: 'title', label: '标题' }, { prop: 'isRead', label: '已读' }] },
  { label: '审核任务', value: 'audit-tasks', columns: [{ prop: 'id', label: 'ID' }, { prop: 'targetType', label: '目标类型' }, { prop: 'targetId', label: '目标ID' }, { prop: 'source', label: '来源' }, { prop: 'machineStatus', label: '机审' }, { prop: 'humanStatus', label: '人工' }] },
  { label: '举报', value: 'reports', columns: [{ prop: 'id', label: 'ID' }, { prop: 'targetType', label: '目标类型' }, { prop: 'targetId', label: '目标ID' }, { prop: 'reason', label: '原因' }, { prop: 'status', label: '状态' }] },
  { label: '性格测试结果', value: 'mbti-results', columns: [{ prop: 'id', label: 'ID' }, { prop: 'petId', label: '宠物ID' }, { prop: 'bitKey', label: '位键' }, { prop: 'typeCode', label: '类型' }, { prop: 'typeName', label: '名称' }, { prop: 'testVersion', label: '题库版本' }] },
  { label: '形象配置', value: 'avatar-configs', primaryKey: false, columns: [{ prop: 'petId', label: '宠物ID' }, { prop: 'baseId', label: '基底' }, { prop: 'renderStatus', label: '渲染状态' }, { prop: 'renderTaskId', label: '任务ID' }] },
  { label: '媒体清理', value: 'media-cleanup', columns: [{ prop: 'id', label: 'ID' }, { prop: 'objectKey', label: '对象键', width: 260 }, { prop: 'status', label: '状态' }, { prop: 'retryCount', label: '重试次数' }, { prop: 'lastError', label: '错误' }] }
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
    },
    // 资源里带图片地址时，表格右侧给一列可直接预览的缩略图
    imageField() {
      const candidates = ['url', 'imageUrl', 'avatarUrl', 'coverUrl', 'avatar']
      const columns = this.currentResource.columns || []
      const hit = columns.find(column => candidates.includes(column.prop))
      return hit ? hit.prop : ''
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
    exportCsv() {
      if (!this.rows.length) {
        this.$modal.msgWarning('当前没有数据可导出')
        return
      }
      // 导出全部字段，避免列定义漏掉后端新增字段
      const keys = Array.from(new Set(this.rows.reduce((all, row) => all.concat(Object.keys(row)), [])))
      const lines = [keys.join(',')]
      this.rows.forEach(row => {
        lines.push(keys.map(key => this.csvCell(row[key])).join(','))
      })
      const blob = new Blob(['\ufeff' + lines.join('\n')], { type: 'text/csv;charset=utf-8' })
      const link = document.createElement('a')
      link.href = URL.createObjectURL(blob)
      link.download = `${this.currentResource.label}-${new Date().getTime()}.csv`
      link.click()
      URL.revokeObjectURL(link.href)
    },
    csvCell(value) {
      if (value === null || value === undefined) return ''
      const text = typeof value === 'object' ? JSON.stringify(value) : String(value)
      return `"${text.replace(/"/g, '""')}"`
    },
    exportJson() {
      if (!this.rows.length) {
        this.$modal.msgWarning('当前没有数据可导出')
        return
      }
      const blob = new Blob([JSON.stringify(this.rows, null, 2)], { type: 'application/json;charset=utf-8' })
      const link = document.createElement('a')
      link.href = URL.createObjectURL(blob)
      link.download = `${this.currentResource.label}-${new Date().getTime()}.json`
      link.click()
      URL.revokeObjectURL(link.href)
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
        url: `/pet-admin/moderation/audits/${row.id}/review`,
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
.data-thumb {
  width: 44px;
  height: 44px;
  border-radius: 4px;
  background: #f5f7fa;
}
</style>
