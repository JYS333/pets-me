<template>
  <div class="app-container">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
      title="协议配置：小程序设置页「协议与规范」的入口与正文，匿名可读（GET /api/v1/policies）。"
    >
      <p class="alert-line">
        关键字（keyword）是稳定标识，设置页入口、登录确认浮层和外部深链都按它寻址，<b>创建后不可修改</b>。
      </p>
      <p class="alert-line">
        <code>privacy</code>（用户隐私协议）必须保持启用且不允许删除；其余协议可改标题、正文、排序与启用状态。
        正文按白名单过滤后入库，脚本、事件属性和危险链接会被剥离。
      </p>
    </el-alert>

    <el-form :inline="true" size="small">
      <el-form-item label="关键字">
        <el-input
          v-model="query.keyword"
          clearable
          placeholder="搜索关键字"
          style="width: 160px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="标题">
        <el-input
          v-model="query.title"
          clearable
          placeholder="搜索标题"
          style="width: 180px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.enabled" placeholder="全部" clearable style="width: 120px">
          <el-option label="启用" :value="true" />
          <el-option label="停用" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
        <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
        <el-button
          v-hasPermi="['pets:policy:add']"
          type="success"
          plain
          icon="el-icon-plus"
          @click="handleAdd"
        >新增协议</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" row-key="id" size="small" border>
      <el-table-column label="关键字" prop="keyword" width="200">
        <template slot-scope="scope">
          <code>{{ scope.row.keyword }}</code>
          <el-tag
            v-if="scope.row.keyword === 'privacy'"
            type="danger"
            size="mini"
            disable-transitions
            style="margin-left: 4px"
          >必填</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="标题" prop="title" min-width="180" show-overflow-tooltip />
      <el-table-column label="正文摘要" min-width="240">
        <template slot-scope="scope">
          <span class="summary">{{ summarize(scope.row.content) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="排序" prop="sortOrder" width="70" />
      <el-table-column label="状态" width="90">
        <template slot-scope="scope">
          <el-tag :type="scope.row.enabled ? 'success' : 'info'" disable-transitions>
            {{ scope.row.enabled ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
      <el-table-column label="更新时间" width="165">
        <template slot-scope="scope">{{ formatTime(scope.row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="190" align="center" fixed="right">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="preview(scope.row)">预览</el-button>
          <el-button
            v-hasPermi="['pets:policy:edit']"
            type="text"
            size="mini"
            @click="handleEdit(scope.row)"
          >编辑</el-button>
          <el-button
            v-hasPermi="['pets:policy:remove']"
            type="text"
            size="mini"
            style="color: #f56c6c"
            :disabled="scope.row.keyword === 'privacy'"
            @click="handleDelete(scope.row)"
          >删除</el-button>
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

    <el-dialog :title="title" :visible.sync="open" width="760px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="96px" size="small">
        <el-form-item label="关键字" prop="keyword">
          <el-input
            v-model="form.keyword"
            :disabled="Boolean(form.editing)"
            maxlength="64"
            placeholder="例如 privacy、community-guidelines"
          />
          <p class="hint">
            仅支持小写字母、数字和短横线；新增后不可修改，改键会让设置页入口和外部深链失效。
          </p>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="正文 HTML" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="12"
            maxlength="200000"
            placeholder="<h3>标题</h3><p>正文段落</p>"
          />
          <p class="hint">
            服务端按白名单过滤：保留排版标签与 http(s) 链接，去掉 script/style/iframe、on* 事件属性和
            javascript: 链接。保存后小程序 rich-text 直接渲染。
          </p>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
          <span class="hint" style="margin-left: 8px">小的在前</span>
        </el-form-item>
        <el-form-item label="启用">
          <el-switch
            v-model="form.enabled"
            :disabled="form.keyword === 'privacy'"
            active-text="启用"
            inactive-text="停用"
          />
          <span v-if="form.keyword === 'privacy'" class="hint" style="margin-left: 8px">
            用户隐私协议必须保持启用
          </span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </span>
    </el-dialog>

    <el-dialog
      :title="previewTitle"
      :visible.sync="previewOpen"
      width="720px"
      append-to-body
    >
      <div class="policy-preview" v-html="previewContent" />
      <span slot="footer">
        <el-button @click="previewOpen = false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import {
  addPolicy,
  delPolicy,
  listPolicies,
  updatePolicy
} from '@/api/pets'

const EMPTY_FORM = {
  editing: false,
  keyword: '',
  title: '',
  content: '',
  enabled: true,
  sortOrder: 0,
  remark: ''
}

export default {
  name: 'PetsPolicies',
  data() {
    return {
      loading: false,
      saving: false,
      rows: [],
      total: 0,
      query: {
        keyword: '',
        title: '',
        enabled: '',
        pageNum: 1,
        pageSize: 20
      },
      open: false,
      title: '',
      form: { ...EMPTY_FORM },
      previewOpen: false,
      previewTitle: '',
      previewContent: '',
      rules: {
        keyword: [
          { required: true, message: '请输入协议关键字', trigger: 'blur' },
          {
            pattern: /^[a-z0-9][a-z0-9-]{0,63}$/,
            message: '仅支持小写字母、数字和短横线',
            trigger: 'blur'
          }
        ],
        title: [{ required: true, message: '请输入协议标题', trigger: 'blur' }],
        content: [{ required: true, message: '请输入协议正文', trigger: 'blur' }]
      }
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    loadData() {
      this.loading = true
      const params = { pageNum: this.query.pageNum, pageSize: this.query.pageSize }
      if (this.query.keyword) params.keyword = this.query.keyword
      if (this.query.title) params.title = this.query.title
      if (this.query.enabled === true || this.query.enabled === false) params.enabled = this.query.enabled
      listPolicies(params)
        .then(response => {
          this.rows = response.rows || []
          this.total = response.total || 0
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
      this.query = { keyword: '', title: '', enabled: '', pageNum: 1, pageSize: 20 }
      this.loadData()
    },
    handleAdd() {
      this.reset()
      this.title = '新增协议'
      this.open = true
    },
    handleEdit(row) {
      this.reset()
      this.title = `编辑协议：${row.keyword}`
      this.form = {
        editing: true,
        keyword: row.keyword,
        title: row.title || '',
        content: row.content || '',
        enabled: row.enabled !== false,
        sortOrder: row.sortOrder || 0,
        remark: row.remark || ''
      }
      this.open = true
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.saving = true
        const payload = {
          keyword: this.form.keyword.trim(),
          title: this.form.title,
          content: this.form.content,
          enabled: this.form.enabled,
          sortOrder: this.form.sortOrder,
          remark: this.form.remark
        }
        const request = this.form.editing
          ? updatePolicy(payload)
          : addPolicy(payload)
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
      if (row.keyword === 'privacy') {
        this.$modal.msgWarning('用户隐私协议不允许删除')
        return
      }
      this.$modal
        .confirm(`确认删除协议「${row.title}」（${row.keyword}）？删除后小程序入口会立即消失。`)
        .then(() => delPolicy(row.keyword))
        .then(response => {
          if (response && response.code !== 200) {
            this.$modal.msgError(response.msg || '删除失败')
            return
          }
          this.$modal.msgSuccess('删除成功')
          this.loadData()
        })
        .catch(() => {})
    },
    preview(row) {
      this.previewTitle = `预览：${row.title}`
      this.previewContent = row.content || '<p class="muted">（正文为空）</p>'
      this.previewOpen = true
    },
    summarize(content) {
      const text = String(content || '')
        .replace(/<[^>]*>/g, ' ')
        .replace(/\s+/g, ' ')
        .trim()
      if (!text) return '（正文为空）'
      return text.length > 60 ? `${text.slice(0, 60)}…` : text
    },
    reset() {
      this.form = { ...EMPTY_FORM }
      this.resetForm('form')
    },
    formatTime(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').replace(/(\.\d+)?([+-]\d{2}:\d{2})?$/, '')
    }
  }
}
</script>

<style scoped>
.hint {
  color: #909399;
  font-size: 12px;
  margin: 4px 0 0;
  line-height: 1.5;
}

.alert-line {
  margin: 0;
  line-height: 1.6;
  font-size: 12px;
}

.summary {
  color: #606266;
  font-size: 12px;
}

.policy-preview {
  max-height: 520px;
  overflow-y: auto;
  line-height: 1.7;
  color: #303133;
}

.policy-preview >>> h1,
.policy-preview >>> h2,
.policy-preview >>> h3 {
  font-size: 16px;
  margin: 12px 0 8px;
}

.policy-preview >>> p {
  margin: 0 0 10px;
}
</style>
