<template>
  <div class="app-container">
    <el-form :inline="true" size="small" @submit.native.prevent>
      <el-form-item label="层级">
        <el-select v-model="query.level" placeholder="全部" clearable style="width: 120px">
          <el-option label="省" :value="1" />
          <el-option label="市" :value="2" />
          <el-option label="区县" :value="3" />
        </el-select>
      </el-form-item>
      <el-form-item label="名称">
        <el-input
          v-model="query.keyword"
          placeholder="按名称模糊查询"
          clearable
          style="width: 180px"
          @keyup.enter.native="loadData"
        />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.enabled" placeholder="全部" clearable style="width: 120px">
          <el-option label="启用" :value="true" />
          <el-option label="停用" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" @click="loadData">查询</el-button>
        <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
        <el-button
          v-permission="['pets:region:add']"
          type="primary"
          plain
          icon="el-icon-plus"
          @click="handleAdd()"
        >新增省级</el-button>
        <el-button type="warning" plain icon="el-icon-download" @click="handleExport">导出 Excel</el-button>
        <el-button icon="el-icon-sort" @click="toggleExpandAll">
          {{ expandAll ? '一键折叠' : '一键展开' }}
        </el-button>
      </el-form-item>
    </el-form>

    <el-table
      ref="table"
      v-loading="loading"
      :data="rows"
      row-key="id"
      size="small"
      border
      :default-expand-all="expandAll"
      :tree-props="{ children: 'children' }"
    >
      <el-table-column label="名称" prop="name" min-width="200" />
      <el-table-column label="层级" width="90" align="center">
        <template slot-scope="scope">
          <el-tag size="mini" :type="levelTagType(scope.row.level)">{{ levelText(scope.row.level) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="编码" prop="code" width="130" />
      <el-table-column label="ID" prop="id" width="100" />
      <el-table-column label="排序" prop="sortOrder" width="80" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.enabled ? 'success' : 'info'">
            {{ scope.row.enabled ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="更新时间" prop="updatedAt" width="170" />
      <el-table-column label="操作" width="220" align="center">
        <template slot-scope="scope">
          <el-button
            v-if="scope.row.level < 3"
            v-permission="['pets:region:add']"
            type="text"
            size="mini"
            @click="handleAdd(scope.row)"
          >新增下级</el-button>
          <el-button
            v-permission="['pets:region:edit']"
            type="text"
            size="mini"
            @click="handleEdit(scope.row)"
          >编辑</el-button>
          <el-button
            v-permission="['pets:region:remove']"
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
        <el-form-item label="上级区域">
          <el-cascader
            v-model="form.parentPath"
            :options="parentOptions"
            :props="{ checkStrictly: true, value: 'id', label: 'name', children: 'children' }"
            placeholder="不选表示省级区域"
            clearable
            style="width: 100%"
            @change="handleParentChange"
          />
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="例如 江苏省 / 南京市 / 玄武区" maxlength="64" />
        </el-form-item>
        <el-form-item label="行政区划代码" prop="code">
          <el-input v-model="form.code" placeholder="GB/T 2260 代码，例如 320000 / 320100 / 320102" maxlength="12" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
          <span class="form-tip">留 0 表示自动排在末位</span>
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
          <span class="form-tip">停用后小程序选择器不再返回该区域</span>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listRegions, addRegion, updateRegion, delRegion } from '@/api/pets'

export default {
  name: 'PetsRegion',
  data() {
    return {
      loading: false,
      submitting: false,
      expandAll: false,
      flatRows: [],
      rows: [],
      query: { level: undefined, keyword: '', enabled: undefined },
      open: false,
      title: '',
      form: { id: null, parentId: 0, parentPath: [], name: '', code: '', sortOrder: 0, enabled: true },
      rules: {
        name: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
        code: [
          { required: true, message: '行政区划代码不能为空', trigger: 'blur' },
          { pattern: /^\d{2,12}$/, message: '必须为 2~12 位数字', trigger: 'blur' }
        ]
      }
    }
  },
  computed: {
    // 上级选择器只到市级（区县下不能再建子级）
    parentOptions() {
      return this.flatRows.filter(row => row.level === 1)
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    levelText(level) {
      return { 1: '省', 2: '市', 3: '区县' }[level] || '-'
    },
    levelTagType(level) {
      return { 1: 'success', 2: 'warning', 3: 'info' }[level] || 'info'
    },
    loadData() {
      this.loading = true
      listRegions({
        level: this.query.level,
        keyword: this.query.keyword || undefined,
        enabled: this.query.enabled
      })
        .then(res => {
          this.flatRows = res.data || []
          this.rows = this.buildTree(this.flatRows)
        })
        .finally(() => {
          this.loading = false
        })
    },
    buildTree(rows) {
      const map = {}
      const roots = []
      rows.forEach(row => {
        map[row.id] = { ...row, children: [] }
      })
      rows.forEach(row => {
        const node = map[row.id]
        if (row.parentId && map[row.parentId]) {
          map[row.parentId].children.push(node)
        } else {
          roots.push(node)
        }
      })
      // 叶子节点不要保留空 children，否则 el-table 会画出展开箭头
      Object.values(map).forEach(node => {
        if (node.children.length === 0) {
          delete node.children
        }
      })
      return roots
    },
    handleExport() {
      const params = {}
      if (this.query.level) params.level = this.query.level
      if (this.query.keyword) params.keyword = this.query.keyword
      if (this.query.enabled !== undefined && this.query.enabled !== '') params.enabled = this.query.enabled
      this.download('pet-admin/content/regions/export', params, `省市区-${new Date().getTime()}.xlsx`)
    },
    resetQuery() {
      this.query = { level: undefined, keyword: '', enabled: undefined }
      this.loadData()
    },
    toggleExpandAll() {
      this.expandAll = !this.expandAll
      const table = this.$refs.table
      if (!table) return
      // el-table 的 default-expand-all 只在渲染时生效，切换后重建表格
      const data = this.rows
      this.rows = []
      this.$nextTick(() => {
        this.rows = data
      })
    },
    handleAdd(parent) {
      this.title = parent ? `新增「${parent.name}」的下级区域` : '新增省级区域'
      this.form = {
        id: null,
        parentId: parent ? parent.id : 0,
        parentPath: parent ? this.parentPathOf(parent) : [],
        name: '',
        code: '',
        sortOrder: 0,
        enabled: true
      }
      this.open = true
      this.$nextTick(() => this.$refs.form && this.$refs.form.clearValidate())
    },
    handleEdit(row) {
      this.title = `编辑「${row.name}」`
      this.form = {
        id: row.id,
        parentId: row.parentId || 0,
        parentPath: row.parentId ? this.parentPathOf(this.findRow(row.parentId)) : [],
        name: row.name,
        code: row.code,
        sortOrder: row.sortOrder || 0,
        enabled: row.enabled
      }
      this.open = true
      this.$nextTick(() => this.$refs.form && this.$refs.form.clearValidate())
    },
    findRow(id) {
      return this.flatRows.find(item => item.id === id)
    },
    parentPathOf(row) {
      if (!row) return []
      const path = [row.id]
      let current = row
      while (current && current.parentId) {
        current = this.findRow(current.parentId)
        if (current) path.unshift(current.id)
      }
      return path
    },
    handleParentChange(value) {
      this.form.parentId = Array.isArray(value) && value.length ? value[value.length - 1] : 0
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.submitting = true
        const payload = {
          id: this.form.id,
          parentId: this.form.parentId,
          name: this.form.name,
          code: this.form.code,
          sortOrder: this.form.sortOrder,
          enabled: this.form.enabled
        }
        const request = this.form.id ? updateRegion(payload) : addRegion(payload)
        request
          .then(() => {
            this.$message.success('保存成功')
            this.open = false
            this.loadData()
          })
          .finally(() => {
            this.submitting = false
          })
      })
    },
    handleDelete(row) {
      this.$modal
        .confirm(`确认删除「${row.name}」？已有下级区域时请先删除下级，或改为停用。`)
        .then(() => delRegion(row.id))
        .then(() => {
          this.$message.success('删除成功')
          this.loadData()
        })
        .catch(() => {})
    }
  }
}
</script>

<style scoped>
.form-tip {
  margin-left: 10px;
  color: #909399;
  font-size: 12px;
}
</style>
