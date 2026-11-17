<template>
  <div class="app-container">
    <el-tabs v-model="tab">
      <el-tab-pane label="题库" name="questions">
        <el-form :inline="true" size="small">
          <el-form-item label="物种">
            <el-select v-model="questionQuery.species" clearable placeholder="全部" style="width: 120px" @change="loadQuestions">
              <el-option label="猫" value="cat" />
              <el-option label="狗" value="dog" />
            </el-select>
          </el-form-item>
          <el-form-item label="维度">
            <el-select v-model="questionQuery.dimension" clearable placeholder="全部" style="width: 120px" @change="loadQuestions">
              <el-option label="精力 E" value="E" />
              <el-option label="依恋 A" value="A" />
              <el-option label="胆量 B" value="B" />
              <el-option label="情绪 N" value="N" />
            </el-select>
          </el-form-item>
        </el-form>
        <el-table v-loading="questionLoading" :data="questions" size="small" border>
          <el-table-column label="题号" prop="id" width="90" />
          <el-table-column label="物种" prop="species" width="80" />
          <el-table-column label="维度" prop="dimension" width="80" />
          <el-table-column label="题干" prop="question" min-width="220" />
          <el-table-column label="选项" min-width="300">
            <template slot-scope="scope">{{ (scope.row.options || []).map(o => o.text).join(' / ') }}</template>
          </el-table-column>
          <el-table-column label="决胜题" width="90">
            <template slot-scope="scope">{{ scope.row.isTiebreaker ? '是' : '否' }}</template>
          </el-table-column>
          <el-table-column label="版本" prop="version" width="80" />
          <el-table-column label="启用" width="90">
            <template slot-scope="scope">
              <el-switch v-model="scope.row.enabled" @change="toggleQuestion(scope.row)" />
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="16 型文案" name="types">
        <el-table v-loading="typeLoading" :data="types" size="small" border>
          <el-table-column label="位键" prop="bitKey" width="90" />
          <el-table-column label="类型词" prop="typeCode" width="120" />
          <el-table-column label="中文名" prop="typeName" width="150" />
          <el-table-column label="画像" prop="portrait" min-width="260" />
          <el-table-column label="标签" min-width="160">
            <template slot-scope="scope">{{ (scope.row.tags || []).join('、') }}</template>
          </el-table-column>
          <el-table-column label="相处建议" prop="advice" min-width="220" />
          <el-table-column label="编辑" width="90" align="center">
            <template slot-scope="scope">
              <el-button type="text" size="mini" @click="openTypeEditor(scope.row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog :title="'编辑类型 ' + typeForm.bitKey" :visible.sync="typeOpen" width="640px">
      <el-form :model="typeForm" label-width="90px">
        <el-form-item label="类型词"><el-input v-model="typeForm.typeCode" /></el-form-item>
        <el-form-item label="中文名"><el-input v-model="typeForm.typeName" /></el-form-item>
        <el-form-item label="画像"><el-input v-model="typeForm.portrait" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="标签"><el-input v-model="typeForm.tagsText" placeholder="逗号分隔" /></el-form-item>
        <el-form-item label="建议"><el-input v-model="typeForm.advice" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="typeForm.enabled" /></el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="typeOpen = false">取消</el-button>
        <el-button type="primary" @click="saveType">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listResource, updateResource } from '@/api/pets'

export default {
  name: 'PetsMbti',
  data() {
    return {
      tab: 'questions',
      questionLoading: false,
      typeLoading: false,
      questions: [],
      types: [],
      questionQuery: { species: '', dimension: '' },
      typeOpen: false,
      typeForm: { bitKey: '', typeCode: '', typeName: '', portrait: '', tagsText: '', advice: '', enabled: true }
    }
  },
  created() {
    this.loadQuestions()
    this.loadTypes()
  },
  methods: {
    loadQuestions() {
      this.questionLoading = true
      listResource('mbti-questions', { pageNum: 1, pageSize: 200 })
        .then(res => {
          this.questions = (res.rows || [])
            .filter(row => !this.questionQuery.species || row.species === this.questionQuery.species)
            .filter(row => !this.questionQuery.dimension || row.dimension === this.questionQuery.dimension)
            .map(row => ({ ...row, options: this.parseJson(row.options) }))
            .sort((a, b) => (a.species === b.species
              ? (a.dimension === b.dimension ? (a.sortOrder - b.sortOrder) : a.dimension.localeCompare(b.dimension))
              : a.species.localeCompare(b.species)))
        })
        .finally(() => { this.questionLoading = false })
    },
    loadTypes() {
      this.typeLoading = true
      listResource('mbti-types', { pageNum: 1, pageSize: 50 })
        .then(res => {
          this.types = (res.rows || [])
            .map(row => ({ ...row, tags: this.parseJson(row.tags) }))
            .sort((a, b) => (b.bitKey > a.bitKey ? 1 : -1))
        })
        .finally(() => { this.typeLoading = false })
    },
    parseJson(value) {
      if (!value) return []
      if (Array.isArray(value)) return value
      try {
        return JSON.parse(value)
      } catch (e) {
        return []
      }
    },
    toggleQuestion(row) {
      updateResource('mbti-questions', {
        id: row.id,
        species: row.species,
        dimension: row.dimension,
        question: row.question,
        options: JSON.stringify(row.options || []),
        isTiebreaker: row.isTiebreaker,
        enabled: row.enabled,
        version: row.version,
        sortOrder: row.sortOrder
      }).then(() => this.$message.success('已更新'))
    },
    openTypeEditor(row) {
      this.typeForm = {
        bitKey: row.bitKey,
        typeCode: row.typeCode,
        typeName: row.typeName,
        portrait: row.portrait,
        tagsText: (row.tags || []).join(','),
        advice: row.advice,
        enabled: row.enabled
      }
      this.typeOpen = true
    },
    saveType() {
      const tags = this.typeForm.tagsText
        ? this.typeForm.tagsText.split(/[,，、]/).map(item => item.trim()).filter(Boolean)
        : []
      updateResource('mbti-types', {
        bitKey: this.typeForm.bitKey,
        typeCode: this.typeForm.typeCode,
        typeName: this.typeForm.typeName,
        portrait: this.typeForm.portrait,
        tags: JSON.stringify(tags),
        advice: this.typeForm.advice,
        enabled: this.typeForm.enabled
      }).then(() => {
        this.$message.success('保存成功')
        this.typeOpen = false
        this.loadTypes()
      })
    }
  }
}
</script>
