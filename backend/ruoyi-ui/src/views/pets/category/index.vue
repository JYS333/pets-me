<template>
  <div class="app-container">
    <el-form :inline="true" size="small">
      <el-form-item label="一级分类">
        <el-select v-model="level1" placeholder="全部" clearable style="width: 160px">
          <el-option v-for="item in firstLevels" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-plus" @click="handleAdd()">新增二级分类</el-button>
        <el-button icon="el-icon-refresh" @click="loadData">刷新</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" row-key="id" size="small" border>
      <el-table-column label="ID" prop="id" width="160" />
      <el-table-column label="层级" prop="level" width="80">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.level === 1 ? 'success' : 'info'">
            {{ scope.row.level === 1 ? '一级' : '二级' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="名称" prop="name" min-width="160" />
      <el-table-column label="别名" min-width="180">
        <template slot-scope="scope">{{ (scope.row.aliases || []).join('、') }}</template>
      </el-table-column>
      <el-table-column label="启用" width="100">
        <template slot-scope="scope">
          <el-switch
            v-model="scope.row.enabled"
            :disabled="scope.row.id === 'large-wildcat'"
            @change="handleToggle(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="排序" prop="sortOrder" width="90" />
      <el-table-column label="操作" width="160" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button
            type="text"
            size="mini"
            style="color: #f56c6c"
            :disabled="scope.row.level === 1"
            @click="handleDelete(scope.row)"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="title" :visible.sync="open" width="560px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="例如 狸花猫" />
        </el-form-item>
        <el-form-item label="别名">
          <el-input v-model="form.aliasesText" placeholder="多个别名用逗号分隔，例如 大橘,橘猫" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listResource, addResource, updateResource, delResource } from '@/api/pets'

export default {
  name: 'PetsCategory',
  data() {
    return {
      loading: false,
      rows: [],
      level1: '',
      open: false,
      title: '',
      form: { id: '', name: '', aliasesText: '', enabled: true, sortOrder: 0 },
      rules: { name: [{ required: true, message: '名称不能为空', trigger: 'blur' }] }
    }
  },
  computed: {
    firstLevels() {
      return this.rows.filter(row => row.level === 1)
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    loadData() {
      this.loading = true
      listResource('categories', { pageNum: 1, pageSize: 500 })
        .then(res => {
          const raw = res.rows || []
          this.rows = raw
            .filter(row => !this.level1 || row.level === 1 || row.parentId === this.level1)
            .map(row => ({
              ...row,
              aliases: this.parseAliases(row.aliases),
              sortOrder: row.sortOrder || 0
            }))
            .sort((a, b) => (a.level - b.level) || (a.parentId > b.parentId ? 1 : -1) || (a.sortOrder - b.sortOrder))
        })
        .finally(() => { this.loading = false })
    },
    parseAliases(value) {
      if (!value) return []
      if (Array.isArray(value)) return value
      try {
        return JSON.parse(value)
      } catch (e) {
        return []
      }
    },
    handleAdd(parent) {
      const parentRow = parent || this.firstLevels.find(item => item.id === this.level1)
      if (!parentRow) {
        this.$message.warning('请先在左侧选择一级分类')
        return
      }
      this.title = `新增「${parentRow.name}」下的二级分类`
      this.form = {
        id: '',
        parentId: parentRow.id,
        name: '',
        aliasesText: '',
        enabled: true,
        sortOrder: 0,
        level: 2
      }
      this.open = true
    },
    handleEdit(row) {
      this.title = `编辑「${row.name}」`
      this.form = {
        id: row.id,
        parentId: row.parentId,
        name: row.name,
        aliasesText: (row.aliases || []).join(','),
        enabled: row.enabled,
        sortOrder: row.sortOrder || 0,
        level: row.level
      }
      this.open = true
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const aliases = this.form.aliasesText
          ? this.form.aliasesText.split(/[,，、]/).map(item => item.trim()).filter(Boolean)
          : []
        const payload = {
          id: this.form.id,
          parentId: this.form.parentId,
          level: this.form.level,
          code: this.form.id,
          name: this.form.name,
          aliases: JSON.stringify(aliases),
          enabled: this.form.enabled,
          sortOrder: this.form.sortOrder
        }
        const request = this.form.id
          ? updateResource('categories', payload)
          : addResource('categories', payload)
        request.then(() => {
          this.$message.success('保存成功')
          this.open = false
          this.loadData()
        })
      })
    },
    handleToggle(row) {
      updateResource('categories', {
        id: row.id,
        name: row.name,
        parentId: row.parentId,
        level: row.level,
        code: row.id,
        aliases: JSON.stringify(row.aliases || []),
        enabled: row.enabled,
        sortOrder: row.sortOrder || 0
      }).then(() => this.$message.success('已更新'))
    },
    handleDelete(row) {
      this.$modal.confirm(`确认删除分类「${row.name}」？`)
        .then(() => delResource('categories', row.id))
        .then(() => {
          this.$message.success('删除成功')
          this.loadData()
        })
        .catch(() => {})
    }
  }
}
</script>
