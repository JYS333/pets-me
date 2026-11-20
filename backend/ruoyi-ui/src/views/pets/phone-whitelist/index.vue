<template>
  <div class="app-container">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
      title="小程序当前唯一手机号验证入口是白名单手工认证：只有在下方名单中且处于启用状态的手机号才能完成注册。"
      description="号码以密文 + 指纹存库，页面只显示脱敏值；换号请先删除再新增。手机号短信仍由微信侧校验，这里只是放行名单。"
    />

    <el-form :inline="true" size="small">
      <el-form-item label="手机号（脱敏）">
        <el-input
          v-model="keyword"
          placeholder="按脱敏号或备注过滤"
          clearable
          style="width: 240px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-plus" @click="handleAdd">新增号码</el-button>
        <el-button icon="el-icon-refresh" @click="loadData">刷新</el-button>
        <el-button type="warning" plain icon="el-icon-download" @click="handleExport">导出 Excel</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="filteredRows" row-key="id" size="small" border>
      <el-table-column label="ID" prop="id" width="90" />
      <el-table-column label="手机号（脱敏）" prop="phoneMasked" width="160" />
      <el-table-column label="备注" prop="remark" min-width="200" show-overflow-tooltip />
      <el-table-column label="状态" width="110">
        <template slot-scope="scope">
          <el-switch
            v-model="scope.row.enabled"
            :disabled="saving"
            @change="handleToggle(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="有效期" width="200">
        <template slot-scope="scope">
          <span v-if="!scope.row.expiresAt">长期有效</span>
          <span v-else-if="isExpired(scope.row)" style="color: #f56c6c">
            {{ formatTime(scope.row.expiresAt) }}（已过期）
          </span>
          <span v-else>{{ formatTime(scope.row.expiresAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="170">
        <template slot-scope="scope">{{ formatTime(scope.row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button
            type="text"
            size="mini"
            style="color: #f56c6c"
            @click="handleDelete(scope.row)"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="title" :visible.sync="open" width="560px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-form-item v-if="!form.id" label="手机号" prop="phone">
          <el-input
            v-model="form.phone"
            maxlength="11"
            placeholder="输入 11 位大陆手机号"
          />
          <div class="form-tip">号码只以密文与指纹保存，保存后页面只显示脱敏值。</div>
        </el-form-item>
        <el-form-item v-else label="手机号">
          <span>{{ form.phoneMasked }}</span>
          <div class="form-tip">手机号不支持修改，需要换号请删除后重新新增。</div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="2"
            maxlength="255"
            show-word-limit
            placeholder="用途或申请人，例如：小程序内测 张三"
          />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
        <el-form-item label="过期时间">
          <el-date-picker
            v-model="form.expiresAt"
            type="datetime"
            value-format="yyyy-MM-dd HH:mm:ss"
            placeholder="留空表示长期有效"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  listPhoneWhitelist,
  addPhoneWhitelist,
  updatePhoneWhitelist,
  delPhoneWhitelist
} from '@/api/pets'

const PHONE_PATTERN = /^1[3-9]\d{9}$/

export default {
  name: 'PetsPhoneWhitelist',
  data() {
    const validatePhone = (rule, value, callback) => {
      if (!value) return callback(new Error('请输入手机号'))
      if (!PHONE_PATTERN.test(String(value).trim())) {
        return callback(new Error('请输入正确的11位大陆手机号'))
      }
      return callback()
    }
    return {
      loading: false,
      saving: false,
      rows: [],
      keyword: '',
      open: false,
      title: '',
      form: { id: null, phone: '', phoneMasked: '', remark: '', enabled: true, expiresAt: '' },
      rules: { phone: [{ validator: validatePhone, trigger: 'blur' }] }
    }
  },
  computed: {
    filteredRows() {
      const key = (this.keyword || '').trim()
      if (!key) return this.rows
      return this.rows.filter(
        row => String(row.phoneMasked || '').includes(key) || String(row.remark || '').includes(key)
      )
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    handleExport() {
      this.download('pet-admin/content/phone-whitelist/export', {}, `手机号白名单-${new Date().getTime()}.xlsx`)
    },
    loadData() {
      this.loading = true
      listPhoneWhitelist({ pageNum: 1, pageSize: 500 })
        .then(res => {
          this.rows = res.rows || []
        })
        .finally(() => {
          this.loading = false
        })
    },
    handleAdd() {
      this.reset()
      this.title = '新增白名单号码'
      this.open = true
    },
    handleEdit(row) {
      this.reset()
      this.title = '编辑白名单号码'
      this.form = {
        id: row.id,
        phone: '',
        phoneMasked: row.phoneMasked,
        remark: row.remark || '',
        enabled: row.enabled !== false,
        expiresAt: row.expiresAt ? this.formatTime(row.expiresAt) : ''
      }
      this.open = true
    },
    handleToggle(row) {
      this.saving = true
      updatePhoneWhitelist({
        id: row.id,
        enabled: row.enabled,
        remark: row.remark || '',
        expiresAt: row.expiresAt ? this.formatTime(row.expiresAt) : ''
      })
        .then(res => {
          if (res.code !== 200) {
            row.enabled = !row.enabled
            this.$modal.msgError(res.msg || '状态更新失败')
            return
          }
          this.$modal.msgSuccess('状态已更新')
        })
        .catch(() => {
          row.enabled = !row.enabled
        })
        .finally(() => {
          this.saving = false
        })
    },
    handleDelete(row) {
      this.$modal
        .confirm('确认删除白名单号码「' + row.phoneMasked + '」？删除后该号码无法再完成手工认证。')
        .then(() => delPhoneWhitelist(row.id))
        .then(() => {
          this.$modal.msgSuccess('删除成功')
          this.loadData()
        })
        .catch(() => {})
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.saving = true
        const payload = {
          remark: this.form.remark || '',
          enabled: this.form.enabled !== false,
          expiresAt: this.form.expiresAt || ''
        }
        const request = this.form.id
          ? updatePhoneWhitelist({ ...payload, id: this.form.id })
          : addPhoneWhitelist({ ...payload, phone: String(this.form.phone || '').trim() })
        request
          .then(res => {
            if (res.code !== 200) {
              this.$modal.msgError(res.msg || '保存失败')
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
    reset() {
      this.form = { id: null, phone: '', phoneMasked: '', remark: '', enabled: true, expiresAt: '' }
      this.resetForm('form')
    },
    isExpired(row) {
      if (!row.expiresAt) return false
      return new Date(this.formatTime(row.expiresAt).replace(/-/g, '/')) < new Date()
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
.form-tip {
  color: #909399;
  font-size: 12px;
  line-height: 18px;
}
</style>
