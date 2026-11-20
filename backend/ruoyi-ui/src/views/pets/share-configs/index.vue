<template>
  <div class="app-container">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
      title="这里只维护首页和我的页等固定页面。帖子、投票、宠物和个人主页会按当前内容动态生成分享信息。"
    />

    <el-form :inline="true" size="small">
      <el-form-item label="配置键">
        <el-input v-model="keyword" clearable placeholder="搜索配置键或页面名称" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-plus" @click="handleAdd">
          新增配置
        </el-button>
        <el-button icon="el-icon-refresh" @click="loadData">刷新</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="filteredRows" row-key="id" border>
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="配置键" prop="configKey" width="160" />
      <el-table-column label="页面" prop="pageName" width="140" />
      <el-table-column label="分享标题" prop="title" min-width="220" show-overflow-tooltip />
      <el-table-column label="小程序链接" prop="linkPath" min-width="220" show-overflow-tooltip />
      <el-table-column label="分享图" width="110">
        <template slot-scope="scope">
          <el-image
            v-if="scope.row.imageUrl"
            :src="scope.row.imageUrl"
            :preview-src-list="[scope.row.imageUrl]"
            fit="cover"
            class="share-image"
          />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="允许分享" width="110">
        <template slot-scope="scope">
          <el-tag :type="scope.row.enabled ? 'success' : 'info'">
            {{ scope.row.enabled ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="更新时间" width="170">
        <template slot-scope="scope">{{ formatTime(scope.row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="handleEdit(scope.row)">
            编辑
          </el-button>
          <el-button
            type="text"
            size="mini"
            style="color: #f56c6c"
            @click="handleDelete(scope.row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="title" :visible.sync="open" width="620px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="配置键" prop="configKey">
          <el-input
            v-model="form.configKey"
            :disabled="Boolean(form.id)"
            maxlength="64"
            placeholder="例如 community_home"
          />
          <div class="form-tip">
            小写字母开头，仅支持小写字母、数字和下划线；保存后不可修改。
          </div>
        </el-form-item>
        <el-form-item label="页面名称" prop="pageName">
          <el-input v-model="form.pageName" maxlength="64" placeholder="例如 社区首页" />
        </el-form-item>
        <el-form-item label="允许分享">
          <el-switch v-model="form.enabled" />
          <span class="form-tip inline-tip">关闭后小程序会隐藏当前页分享菜单。</span>
        </el-form-item>
        <el-form-item label="分享标题" prop="title">
          <el-input v-model="form.title" maxlength="64" show-word-limit />
        </el-form-item>
        <el-form-item label="分享图片">
          <el-input v-model="form.imageUrl" maxlength="500" />
          <div class="form-tip">
            支持端内静态路径（如 /static/images/share-default.jpg）或稳定业务图片地址。
          </div>
          <el-image
            v-if="form.imageUrl"
            :src="form.imageUrl"
            fit="cover"
            class="share-preview"
          />
        </el-form-item>
        <el-form-item label="小程序链接" prop="linkPath">
          <el-input
            v-model="form.linkPath"
            maxlength="255"
            placeholder="/pages/community/index"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="2"
            maxlength="255"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">
          保存
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  addShareConfig,
  delShareConfig,
  listShareConfigs,
  updateShareConfig
} from '@/api/pets'

const EMPTY_FORM = {
  id: null,
  configKey: '',
  pageName: '',
  enabled: true,
  title: '',
  imageUrl: '',
  linkPath: '',
  remark: ''
}

export default {
  name: 'PetsShareConfigs',
  data() {
    return {
      loading: false,
      saving: false,
      rows: [],
      keyword: '',
      open: false,
      title: '',
      form: { ...EMPTY_FORM },
      rules: {
        configKey: [
          { required: true, message: '请输入配置键', trigger: 'blur' },
          {
            pattern: /^[a-z][a-z0-9_]{1,63}$/,
            message: '以小写字母开头，仅支持小写字母、数字和下划线',
            trigger: 'blur'
          }
        ],
        pageName: [{ required: true, message: '请输入页面名称', trigger: 'blur' }],
        title: [{ required: true, message: '请输入分享标题', trigger: 'blur' }],
        linkPath: [
          { required: true, message: '请输入小程序链接', trigger: 'blur' },
          {
            pattern: /^\/(?!\/).+/,
            message: '链接需要以单个 / 开头',
            trigger: 'blur'
          }
        ]
      }
    }
  },
  computed: {
    filteredRows() {
      const value = this.keyword.trim()
      if (!value) return this.rows
      return this.rows.filter(row =>
        String(row.configKey || '').includes(value) ||
        String(row.pageName || '').includes(value)
      )
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    loadData() {
      this.loading = true
      listShareConfigs({ pageNum: 1, pageSize: 100 })
        .then(response => {
          this.rows = response.rows || []
        })
        .finally(() => {
          this.loading = false
        })
    },
    handleAdd() {
      this.reset()
      this.title = '新增分享配置'
      this.open = true
    },
    handleEdit(row) {
      this.reset()
      this.title = '编辑分享配置'
      this.form = {
        id: row.id,
        configKey: row.configKey,
        pageName: row.pageName,
        enabled: row.enabled !== false,
        title: row.title || '',
        imageUrl: row.imageUrl || '',
        linkPath: row.linkPath || '',
        remark: row.remark || ''
      }
      this.open = true
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.saving = true
        const request = this.form.id
          ? updateShareConfig(this.form)
          : addShareConfig(this.form)
        request
          .then(response => {
            if (response.code !== 200) {
              this.$modal.msgError(response.msg || '保存失败')
              return
            }
            this.$modal.msgSuccess('保存成功')
            this.open = false
            this.loadData()
          })
          .finally(() => {
            this.saving = false
          })
      })
    },
    handleDelete(row) {
      this.$modal
        .confirm(`确认删除「${row.pageName}」的分享配置？`)
        .then(() => delShareConfig(row.id))
        .then(() => {
          this.$modal.msgSuccess('删除成功')
          this.loadData()
        })
        .catch(() => {})
    },
    reset() {
      this.form = { ...EMPTY_FORM }
      this.resetForm('form')
    },
    formatTime(value) {
      return value ? String(value).replace('T', ' ').replace(/\.\d+$/, '') : ''
    }
  }
}
</script>

<style scoped>
.form-tip {
  color: #909399;
  font-size: 12px;
  line-height: 18px;
}

.inline-tip {
  margin-left: 10px;
}

.share-image {
  width: 72px;
  height: 58px;
  border-radius: 6px;
}

.share-preview {
  width: 160px;
  height: 128px;
  margin-top: 8px;
  border-radius: 8px;
}
</style>
