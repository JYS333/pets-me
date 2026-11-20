<template>
  <div class="app-container">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
      title="小程序手机号注册落库后的用户信息。手机号以密文存库，页面只显示脱敏值。"
      description="注册状态 = 已绑定手机号或已写入注册时间；账号状态 disabled 表示该账号被禁用，不能继续业务操作。"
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
      <el-table-column label="操作" width="90" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="handleDetail(scope.row)">详情</el-button>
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
      <div slot="footer">
        <el-button @click="open = false">关闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listRegisteredUsers, getRegisteredUser } from '@/api/pets'

export default {
  name: 'PetsRegisteredUsers',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      open: false,
      current: null,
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
        })
        .catch(() => {
          this.current = row
          this.open = true
        })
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
.muted {
  color: #909399;
  font-size: 12px;
}
</style>
