<template>
  <div class="app-container">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
      title="小程序手机号注册落库后的用户信息。手机号以密文存库，页面只显示脱敏值。"
      description="注册状态 = 已绑定手机号或已写入注册时间；封禁后账号不能继续业务操作，已有 Token 也会立即失效。"
    />

    <el-form :inline="true" size="small">
      <el-form-item label="关键字">
        <el-input
          v-model="query.keyword"
          placeholder="昵称 / 用户号 / 完整手机号"
          clearable
          style="width: 220px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="城市">
        <el-input
          v-model="query.city"
          placeholder="按城市模糊筛选"
          clearable
          style="width: 150px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="注册状态">
        <el-select v-model="query.registered" placeholder="全部" clearable style="width: 130px">
          <el-option label="已注册" value="registered" />
          <el-option label="未注册" value="unregistered" />
        </el-select>
      </el-form-item>
      <el-form-item label="账号状态">
        <el-select v-model="query.accountStatus" placeholder="全部" clearable style="width: 130px">
          <el-option label="正常" value="active" />
          <el-option label="禁用" value="disabled" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
        <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
        <el-button type="warning" plain icon="el-icon-download" @click="handleExport">导出 Excel</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" row-key="userId" size="small" border>
      <el-table-column label="用户ID" prop="userId" width="90" />
      <el-table-column label="昵称" prop="nickname" min-width="130" show-overflow-tooltip />
      <el-table-column label="用户号" prop="publicUserNo" width="120" />
      <el-table-column label="小程序身份" width="200">
        <template slot-scope="scope">
          <div class="identity-line">
            <span class="identity-key">openid</span>
            <span class="identity-value">{{ scope.row.openid || '—' }}</span>
          </div>
          <div class="identity-line">
            <span class="identity-key">unionid</span>
            <span class="identity-value">{{ scope.row.unionid || '—' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="手机号" width="130">
        <template slot-scope="scope">
          <span v-if="scope.row.phoneMasked">{{ scope.row.phoneMasked }}</span>
          <span v-else style="color: #c0c4cc">未绑定</span>
        </template>
      </el-table-column>
      <el-table-column label="性别" width="90">
        <template slot-scope="scope">{{ genderText(scope.row.gender) }}</template>
      </el-table-column>
      <el-table-column label="城市" width="120">
        <template slot-scope="scope">
          <span v-if="scope.row.city">{{ scope.row.city }}</span>
          <span v-else style="color: #c0c4cc">未填</span>
        </template>
      </el-table-column>
      <el-table-column label="注册状态" width="110">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.registrationStatus === 'registered' ? 'success' : 'info'">
            {{ scope.row.registrationStatus === 'registered' ? '已注册' : '未注册' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="账号状态" width="100">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.accountStatus === 'active' ? 'success' : 'danger'">
            {{ scope.row.accountStatus === 'active' ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="170">
        <template slot-scope="scope">{{ formatTime(scope.row.registeredAt) || '—' }}</template>
      </el-table-column>
      <el-table-column label="内容" width="140">
        <template slot-scope="scope">
          <span class="muted">帖 {{ scope.row.postCount }} · 宠 {{ scope.row.petCount }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="handleDetail(scope.row)">详情</el-button>
          <el-button type="text" size="mini" @click="openContent(scope.row)">查看内容</el-button>
          <el-button
            v-hasPermi="['pets:user:edit']"
            type="text"
            size="mini"
            :style="{ color: scope.row.accountStatus === 'active' ? '#f56c6c' : '#67c23a' }"
            @click="changeStatus(scope.row)"
          >{{ scope.row.accountStatus === 'active' ? '封禁' : '解封' }}</el-button>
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

    <el-dialog title="注册用户详情" :visible.sync="open" width="640px" append-to-body>
      <el-descriptions v-if="current" :column="2" border size="small">
        <el-descriptions-item label="用户ID">{{ current.userId }}</el-descriptions-item>
        <el-descriptions-item label="用户号">{{ current.publicUserNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="昵称">{{ current.nickname || '—' }}</el-descriptions-item>
        <el-descriptions-item label="手机号">
          {{ current.phoneMasked || '未绑定' }}
        </el-descriptions-item>
        <el-descriptions-item label="性别">{{ genderText(current.gender) }}</el-descriptions-item>
        <el-descriptions-item label="性别是否公开">
          {{ current.isGenderVisible ? '公开' : '不公开' }}
        </el-descriptions-item>
        <el-descriptions-item label="城市">{{ current.city || '未填' }}</el-descriptions-item>
        <el-descriptions-item label="生日">{{ current.birthday || '未填' }}</el-descriptions-item>
        <el-descriptions-item label="注册状态">
          {{ current.registrationStatus === 'registered' ? '已注册' : '未注册' }}
        </el-descriptions-item>
        <el-descriptions-item label="账号状态">
          {{ current.accountStatus === 'active' ? '正常' : '禁用' }}
        </el-descriptions-item>
        <el-descriptions-item label="注册时间">
          {{ formatTime(current.registeredAt) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="账号创建">{{ formatTime(current.userCreatedAt) || '—' }}</el-descriptions-item>
        <el-descriptions-item label="最近登录">
          {{ formatTime(current.lastLoginAt) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="小程序 AppID">{{ current.appId || '—' }}</el-descriptions-item>
        <el-descriptions-item label="openid">
          <span class="mono">{{ current.openid || '—' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="unionid" :span="2">
          <span class="mono">{{ current.unionid || '—' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="简介" :span="2">{{ current.bio || '—' }}</el-descriptions-item>
        <el-descriptions-item label="帖子/获赞">
          {{ current.postCount }} / {{ current.likeCount }}
        </el-descriptions-item>
        <el-descriptions-item label="宠物/发起投票">
          {{ current.petCount }} / {{ current.createdVoteCount }}
        </el-descriptions-item>
        <el-descriptions-item label="粉丝/关注">
          {{ current.followerCount }} / {{ current.followingCount }}
        </el-descriptions-item>
      </el-descriptions>
      <el-divider content-position="left">封禁/解封记录</el-divider>
      <el-table v-loading="statusLoading" :data="statusLogs" size="mini" border>
        <el-table-column label="操作时间" width="170">
          <template slot-scope="scope">{{ formatTime(scope.row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="变化" width="120">
          <template slot-scope="scope">
            {{ statusText(scope.row.beforeStatus) }} → {{ statusText(scope.row.afterStatus) }}
          </template>
        </el-table-column>
        <el-table-column label="原因" prop="reason" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作人" width="140">
          <template slot-scope="scope">
            {{ scope.row.operatorName || scope.row.operatorId }}
          </template>
        </el-table-column>
      </el-table>
      <p v-if="!statusLoading && !statusLogs.length" class="muted">暂无状态操作记录</p>
      <div slot="footer">
        <el-button
          v-if="current && current.accountStatus === 'active'"
          v-hasPermi="['pets:user:edit']"
          type="danger"
          :loading="statusSaving"
          @click="changeStatus(current)"
        >封禁账号</el-button>
        <el-button
          v-else-if="current"
          v-hasPermi="['pets:user:edit']"
          type="success"
          :loading="statusSaving"
          @click="changeStatus(current)"
        >解封账号</el-button>
        <el-button @click="open = false">关闭</el-button>
      </div>
    </el-dialog>

    <el-dialog
      :title="contentTitle"
      :visible.sync="contentOpen"
      width="1000px"
      append-to-body
    >
      <el-tabs v-model="contentTab" @tab-click="handleContentTabChange">
        <el-tab-pane label="帖子/投票" name="posts" />
        <el-tab-pane label="宠物" name="pets" />
      </el-tabs>

      <el-table
        v-if="contentTab === 'posts'"
        v-loading="contentLoading"
        :data="contentRows"
        size="small"
        border
      >
        <el-table-column label="ID" prop="id" width="80" />
        <el-table-column label="类型" width="90">
          <template slot-scope="scope">
            {{ scope.row.cardType === 'vote' ? '投票' : '帖子' }}
          </template>
        </el-table-column>
        <el-table-column label="内容" min-width="260" show-overflow-tooltip>
          <template slot-scope="scope">{{ scope.row.content || '（无正文）' }}</template>
        </el-table-column>
        <el-table-column label="审核状态" width="100">
          <template slot-scope="scope">
            <el-tag size="mini" :type="reviewTagType(scope.row.reviewStatus)">
              {{ reviewText(scope.row.reviewStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="点赞" prop="likeCount" width="70" />
        <el-table-column label="创建时间" width="170">
          <template slot-scope="scope">{{ formatTime(scope.row.createdAt) }}</template>
        </el-table-column>
      </el-table>

      <el-table
        v-else
        v-loading="contentLoading"
        :data="contentRows"
        size="small"
        border
      >
        <el-table-column label="ID" prop="id" width="80" />
        <el-table-column label="宠物名" prop="name" min-width="140" />
        <el-table-column label="分类" prop="categoryName" width="120" />
        <el-table-column label="可见性" width="90">
          <template slot-scope="scope">{{ scope.row.visibility === 'public' ? '公开' : '私密' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template slot-scope="scope">{{ scope.row.status === 'normal' ? '正常' : '停用' }}</template>
        </el-table-column>
        <el-table-column label="照片" prop="photoCount" width="70" />
        <el-table-column label="获赞" prop="likeCount" width="70" />
        <el-table-column label="创建时间" width="170">
          <template slot-scope="scope">{{ formatTime(scope.row.createdAt) }}</template>
        </el-table-column>
      </el-table>

      <p v-if="!contentLoading && !contentRows.length" class="muted">该用户暂无相关内容</p>
      <pagination
        v-show="contentTotal > 0"
        :total="contentTotal"
        :page.sync="contentQuery.pageNum"
        :limit.sync="contentQuery.pageSize"
        @pagination="loadContent"
      />
    </el-dialog>
  </div>
</template>

<script>
import {
  listRegisteredUsers,
  getRegisteredUser,
  updateRegisteredUserStatus,
  listRegisteredUserStatusLogs,
  listRegisteredUserContent
} from '@/api/pets'

const REVIEW_TEXT = {
  draft: '草稿',
  pending: '待审核',
  published: '已通过',
  rejected: '已驳回'
}

export default {
  name: 'PetsRegisteredUsers',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      open: false,
      current: null,
      statusSaving: false,
      statusLoading: false,
      statusLogs: [],
      contentOpen: false,
      contentTitle: '',
      contentTab: 'posts',
      contentLoading: false,
      contentRows: [],
      contentTotal: 0,
      contentQuery: {
        userId: '',
        pageNum: 1,
        pageSize: 10
      },
      query: {
        keyword: '',
        city: '',
        registered: '',
        accountStatus: '',
        pageNum: 1,
        pageSize: 10
      }
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    loadData() {
      this.loading = true
      listRegisteredUsers(this.query)
        .then(res => {
          this.rows = res.rows || []
          this.total = res.total || 0
        })
        .finally(() => {
          this.loading = false
        })
    },
    handleQuery() {
      this.query.pageNum = 1
      this.loadData()
    },
    resetQuery() {
      this.query = {
        keyword: '',
        city: '',
        registered: '',
        accountStatus: '',
        pageNum: 1,
        pageSize: 10
      }
      this.loadData()
    },
    handleExport() {
      const params = {}
      if (this.query.keyword) params.keyword = this.query.keyword
      if (this.query.city) params.city = this.query.city
      if (this.query.registered) params.registered = this.query.registered
      if (this.query.accountStatus) params.accountStatus = this.query.accountStatus
      this.download('pet-admin/content/registered-users/export', params, `注册用户-${new Date().getTime()}.xlsx`)
    },
    handleDetail(row) {
      getRegisteredUser(row.userId)
        .then(res => {
          this.current = res.data || row
          this.open = true
          this.loadStatusLogs()
        })
        .catch(() => {
          this.current = row
          this.open = true
        })
    },
    loadStatusLogs() {
      if (!this.current) return
      this.statusLoading = true
      listRegisteredUserStatusLogs(this.current.userId, { pageNum: 1, pageSize: 20 })
        .then(res => {
          this.statusLogs = res.rows || []
        })
        .finally(() => {
          this.statusLoading = false
        })
    },
    changeStatus(row) {
      if (!row || this.statusSaving) return
      const nextStatus = row.accountStatus === 'active' ? 'disabled' : 'active'
      const action = nextStatus === 'disabled' ? '封禁' : '解封'
      this.$prompt(`请输入${action}原因（1-200 字）`, `${action}账号`, {
        inputType: 'textarea',
        inputValidator: value => {
          const text = (value || '').trim()
          if (!text) return '原因不能为空'
          if (text.length > 200) return '原因不能超过 200 字'
          return true
        }
      }).then(({ value }) => {
        this.statusSaving = true
        updateRegisteredUserStatus(row.userId, {
          status: nextStatus,
          reason: value.trim()
        })
          .then(res => {
            this.$modal.msgSuccess(`${action}成功`)
            if (this.current && this.current.userId === row.userId) {
              this.current = res.data || { ...this.current, accountStatus: nextStatus }
            }
            this.loadData()
            this.loadStatusLogs()
          })
          .finally(() => {
            this.statusSaving = false
          })
      }).catch(() => {})
    },
    openContent(row) {
      this.contentTitle = `用户内容 #${row.userId} ${row.nickname || ''}`
      this.contentQuery = {
        userId: row.userId,
        pageNum: 1,
        pageSize: 10
      }
      this.contentTab = 'posts'
      this.contentRows = []
      this.contentTotal = 0
      this.contentOpen = true
      this.loadContent()
    },
    handleContentTabChange() {
      this.contentQuery.pageNum = 1
      this.contentRows = []
      this.contentTotal = 0
      this.loadContent()
    },
    loadContent() {
      if (!this.contentQuery.userId) return
      this.contentLoading = true
      listRegisteredUserContent(this.contentQuery.userId, {
        type: this.contentTab,
        pageNum: this.contentQuery.pageNum,
        pageSize: this.contentQuery.pageSize
      })
        .then(res => {
          this.contentRows = res.rows || []
          this.contentTotal = res.total || 0
        })
        .finally(() => {
          this.contentLoading = false
        })
    },
    statusText(status) {
      if (status === 'active') return '正常'
      if (status === 'disabled') return '禁用'
      return status || '-'
    },
    reviewText(status) {
      return REVIEW_TEXT[status] || status || '-'
    },
    reviewTagType(status) {
      if (status === 'published') return 'success'
      if (status === 'rejected') return 'danger'
      if (status === 'pending') return 'warning'
      return 'info'
    },
    genderText(gender) {
      if (gender === 1) return '男生'
      if (gender === 2) return '女生'
      return '不公开'
    },
    formatTime(value) {
      if (!value) return ''
      if (Array.isArray(value)) {
        const [year, month, day, hour, minute, second] = value
        return [year, this.pad(month), this.pad(day)].join('-') + ' ' +
          [this.pad(hour || 0), this.pad(minute || 0), this.pad(second || 0)].join(':')
      }
      return String(value).replace('T', ' ').replace(/\.\d+$/, '')
    },
    pad(value) {
      return String(value).padStart(2, '0')
    }
  }
}
</script>

<style scoped>
.identity-line {
  display: flex;
  gap: 6px;
  line-height: 1.4;
}

.identity-key {
  flex: 0 0 auto;
  color: #909399;
  font-size: 12px;
}

.identity-value {
  flex: 1 1 auto;
  overflow: hidden;
  color: #303133;
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mono {
  font-family: Menlo, Consolas, monospace;
  word-break: break-all;
}
.muted {
  color: #909399;
  font-size: 12px;
}
</style>
