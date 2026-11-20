<template>
  <div class="app-container">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
      title="小程序站内信：互动、服务、审核结果由业务事件自动写入，管理端只做查看、统计与人工补发系统通知。"
      description="人工发送只写 system 类消息（不伪造互动与审核回执），标题与正文必填，并记入操作日志。"
    />

    <el-row :gutter="12" class="stats">
      <el-col :span="6">
        <div class="stat-card">
          <span class="stat-card__label">消息总数</span>
          <strong class="stat-card__value">{{ stats.total }}</strong>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <span class="stat-card__label">未读</span>
          <strong class="stat-card__value" style="color: #f56c6c">{{ stats.unread }}</strong>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <span class="stat-card__label">互动 / 服务</span>
          <strong class="stat-card__value">{{ stats.interaction }} / {{ stats.service }}</strong>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <span class="stat-card__label">系统</span>
          <strong class="stat-card__value">{{ stats.system }}</strong>
        </div>
      </el-col>
    </el-row>

    <el-form :inline="true" size="small">
      <el-form-item label="收件人 ID">
        <el-input v-model="query.userId" placeholder="用户 ID" clearable style="width: 120px" />
      </el-form-item>
      <el-form-item label="类型">
        <el-select v-model="query.type" placeholder="全部" clearable style="width: 130px">
          <el-option label="互动" value="interaction" />
          <el-option label="服务" value="service" />
          <el-option label="系统" value="system" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.isRead" placeholder="全部" clearable style="width: 120px">
          <el-option label="未读" :value="false" />
          <el-option label="已读" :value="true" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字">
        <el-input
          v-model="query.keyword"
          placeholder="标题 / 正文"
          clearable
          style="width: 200px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
        <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
        <el-button
          v-hasPermi="['pets:message:send']"
          type="success"
          plain
          icon="el-icon-chat-line-square"
          @click="openSend"
        >发送站内信</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" size="small" border>
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="收件人" min-width="160">
        <template slot-scope="scope">
          <span>{{ scope.row.userNickname || '（无昵称）' }}</span>
          <span class="muted"> #{{ scope.row.userId }}</span>
          <span v-if="scope.row.userPublicNo" class="muted"> {{ scope.row.userPublicNo }}</span>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="100">
        <template slot-scope="scope">
          <el-tag size="mini" :type="typeTag(scope.row.type)">{{ typeText(scope.row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="标题" prop="title" min-width="180" show-overflow-tooltip />
      <el-table-column label="正文" prop="body" min-width="240" show-overflow-tooltip />
      <el-table-column label="跳转" width="150">
        <template slot-scope="scope">
          <span v-if="scope.row.targetType && scope.row.targetType !== 'none'">
            {{ scope.row.targetType }}#{{ scope.row.targetId }}
          </span>
          <span v-else class="muted">无</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.isRead ? 'info' : 'warning'">
            {{ scope.row.isRead ? '已读' : '未读' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="170">
        <template slot-scope="scope">{{ formatTime(scope.row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="90" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="openDetail(scope.row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="query.pageNum"
      :limit.sync="query.pageSize"
      @pagination="loadData"
    />

    <el-dialog title="消息详情" :visible.sync="detailOpen" width="600px" append-to-body>
      <el-descriptions v-if="current" :column="2" border size="small">
        <el-descriptions-item label="消息ID">{{ current.id }}</el-descriptions-item>
        <el-descriptions-item label="收件人">
          {{ current.userNickname || '（无昵称）' }} #{{ current.userId }}
        </el-descriptions-item>
        <el-descriptions-item label="类型">{{ typeText(current.type) }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ current.isRead ? '已读' : '未读' }}</el-descriptions-item>
        <el-descriptions-item label="跳转目标">
          {{ current.targetType === 'none' || !current.targetType
            ? '无' : current.targetType + '#' + current.targetId }}
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatTime(current.createdAt) }}</el-descriptions-item>
        <el-descriptions-item label="标题" :span="2">{{ current.title }}</el-descriptions-item>
        <el-descriptions-item label="正文" :span="2">
          <div class="detail-body">{{ current.body }}</div>
        </el-descriptions-item>
      </el-descriptions>
      <span slot="footer">
        <el-button @click="detailOpen = false">关闭</el-button>
      </span>
    </el-dialog>

    <el-dialog title="发送系统站内信" :visible.sync="sendOpen" width="560px" append-to-body>
      <el-form :model="form" label-width="96px" size="small">
        <el-form-item label="发送范围">
          <el-radio-group v-model="form.scope">
            <el-radio label="all">全部用户</el-radio>
            <el-radio label="pick">指定用户</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.scope === 'pick'" label="收件人 ID">
          <el-input
            v-model="form.userIds"
            type="textarea"
            :rows="2"
            placeholder="多个用户 ID 用逗号或空格分隔，例如：1,2,3"
          />
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="form.title" maxlength="64" show-word-limit placeholder="例如：活动通知" />
        </el-form-item>
        <el-form-item label="正文">
          <el-input
            v-model="form.body"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="正文内容，最多 500 字"
          />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="sendOpen = false">取消</el-button>
        <el-button type="primary" :loading="sending" @click="submitSend">发送</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { listMessages, getMessageStats, sendMessage } from '@/api/pets'

const TYPE_TEXT = {
  interaction: '互动',
  service: '服务',
  system: '系统'
}

export default {
  name: 'PetsMessages',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      stats: { total: 0, unread: 0, interaction: 0, service: 0, system: 0 },
      query: {
        userId: '',
        type: '',
        isRead: '',
        keyword: '',
        pageNum: 1,
        pageSize: 10
      },
      detailOpen: false,
      current: null,
      sendOpen: false,
      sending: false,
      form: {
        scope: 'pick',
        userIds: '',
        title: '',
        body: ''
      }
    }
  },
  created() {
    this.loadData()
    this.loadStats()
  },
  methods: {
    buildQuery() {
      const params = {
        pageNum: this.query.pageNum,
        pageSize: this.query.pageSize
      }
      if (this.query.userId) params.userId = this.query.userId
      if (this.query.type) params.type = this.query.type
      if (this.query.isRead === true || this.query.isRead === false) params.isRead = this.query.isRead
      if (this.query.keyword) params.keyword = this.query.keyword
      return params
    },
    loadData() {
      this.loading = true
      listMessages(this.buildQuery())
        .then(res => {
          this.rows = res.rows || []
          this.total = res.total || 0
        })
        .finally(() => {
          this.loading = false
        })
    },
    loadStats() {
      const params = {}
      if (this.query.userId) params.userId = this.query.userId
      if (this.query.keyword) params.keyword = this.query.keyword
      getMessageStats(params).then(res => {
        this.stats = res.data || this.stats
      })
    },
    handleQuery() {
      this.query.pageNum = 1
      this.loadData()
      this.loadStats()
    },
    resetQuery() {
      this.query = {
        userId: '',
        type: '',
        isRead: '',
        keyword: '',
        pageNum: 1,
        pageSize: 10
      }
      this.loadData()
      this.loadStats()
    },
    openDetail(row) {
      this.current = row
      this.detailOpen = true
    },
    openSend() {
      this.form = { scope: 'pick', userIds: '', title: '', body: '' }
      this.sendOpen = true
    },
    submitSend() {
      const title = (this.form.title || '').trim()
      const body = (this.form.body || '').trim()
      if (!title) {
        this.$modal.msgWarning('标题不能为空')
        return
      }
      if (!body) {
        this.$modal.msgWarning('正文不能为空')
        return
      }
      let userIds = []
      if (this.form.scope === 'pick') {
        userIds = (this.form.userIds || '')
          .split(/[\s,，;；]+/)
          .map(item => item.trim())
          .filter(item => item !== '')
        if (!userIds.length) {
          this.$modal.msgWarning('请填写收件人 ID，或选择「全部用户」')
          return
        }
      }
      this.sending = true
      sendMessage({
        userIds,
        sendToAll: this.form.scope === 'all',
        title,
        body
      })
        .then(res => {
          this.$modal.msgSuccess(res.msg || '已发送')
          this.sendOpen = false
          this.handleQuery()
        })
        .finally(() => {
          this.sending = false
        })
    },
    typeText(type) {
      return TYPE_TEXT[type] || type || '-'
    },
    typeTag(type) {
      if (type === 'interaction') return 'success'
      if (type === 'service') return 'warning'
      return 'info'
    },
    formatTime(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').replace(/(\.\d+)?([+-]\d{2}:\d{2})?$/, '')
    }
  }
}
</script>

<style scoped>
.stats {
  margin-bottom: 4px;
}

.stat-card {
  background: #f5f7fa;
  border-radius: 4px;
  padding: 10px 14px;
  margin-bottom: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.stat-card__label {
  color: #909399;
  font-size: 12px;
}

.stat-card__value {
  font-size: 20px;
}

.muted {
  color: #909399;
  font-size: 12px;
}

.detail-body {
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
