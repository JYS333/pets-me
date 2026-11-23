<template>
  <div class="app-container">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
      title="页面图片配置：同一个 key 可以配置一张或多张图片，小程序按 key 取图（匿名可读）。"
      description="常见用途：首页/我的页分享图（单张）、首页 Banner（多张按顺序轮播）。配置 key 由上传时直接填写（无独立选项字典），图片先上传再建配置，地址与尺寸以服务端解析结果为准。"
    />

    <el-form :inline="true" size="small">
      <el-form-item label="配置 key">
        <el-select
          v-model="query.assetKey"
          placeholder="全部"
          clearable
          filterable
          style="width: 200px"
        >
          <el-option
            v-for="item in keyOptions"
            :key="item.key"
            :label="`${item.key}（${item.enabledCount}/${item.total}）`"
            :value="item.key"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.enabled" placeholder="全部" clearable style="width: 120px">
          <el-option label="启用" :value="true" />
          <el-option label="停用" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字">
        <el-input
          v-model="query.keyword"
          placeholder="标题 / 备注 / key"
          clearable
          style="width: 200px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
        <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
        <el-button
          v-hasPermi="['pets:pageAsset:upload']"
          type="success"
          plain
          icon="el-icon-upload2"
          @click="openUpload"
        >上传图片</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" size="small" border>
      <el-table-column label="预览" width="120" align="center">
        <template slot-scope="scope">
          <el-image
            v-if="scope.row.url"
            :src="scope.row.url"
            :preview-src-list="previewList(scope.row)"
            fit="cover"
            style="width: 84px; height: 56px; border-radius: 4px"
          />
          <span v-else class="muted">无图</span>
        </template>
      </el-table-column>
      <el-table-column label="配置 key" prop="assetKey" width="180" show-overflow-tooltip />
      <el-table-column label="标题" prop="title" min-width="160" show-overflow-tooltip>
        <template slot-scope="scope">
          <span v-if="scope.row.title">{{ scope.row.title }}</span>
          <span v-else class="muted">未填</span>
        </template>
      </el-table-column>
      <el-table-column label="尺寸" width="110">
        <template slot-scope="scope">{{ scope.row.width }} × {{ scope.row.height }}</template>
      </el-table-column>
      <el-table-column label="排序" prop="sortOrder" width="80" />
      <el-table-column label="状态" width="100">
        <template slot-scope="scope">
          <el-switch
            v-hasPermi="['pets:pageAsset:edit']"
            :value="scope.row.enabled"
            active-text="启用"
            inactive-text="停用"
            @change="value => toggleEnabled(scope.row, value)"
          />
        </template>
      </el-table-column>
      <el-table-column label="备注" prop="remark" min-width="160" show-overflow-tooltip />
      <el-table-column label="更新时间" width="170">
        <template slot-scope="scope">{{ formatTime(scope.row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="160" align="center" fixed="right">
        <template slot-scope="scope">
          <el-button
            v-hasPermi="['pets:pageAsset:edit']"
            type="text"
            size="mini"
            @click="openEdit(scope.row)"
          >编辑</el-button>
          <el-button
            v-hasPermi="['pets:pageAsset:remove']"
            type="text"
            size="mini"
            style="color: #f56c6c"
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

    <el-dialog title="上传并新建配置" :visible.sync="uploadOpen" width="640px" append-to-body>
      <el-form :model="uploadForm" label-width="96px" size="small">
        <el-form-item label="配置 key" required>
          <el-input
            v-model="uploadForm.assetKey"
            maxlength="64"
            placeholder="直接填写 key，例如 share-home"
          />
          <p class="hint">
            key 在这里直接输入，服务端没有单独的「选项字典」要维护；同一个 key 可以配置一张或多张图片。
            只能使用小写字母、数字和短横线：分享图用 `share-home` / `share-mine`，Banner 用 `home-banner`。
            <template v-if="existingKeys.length">
              已配置的 key：{{ existingKeys.join('、') }}。
            </template>
          </p>
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="uploadForm.title" maxlength="64" show-word-limit placeholder="运营备注，例如：双十一活动头图" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="uploadForm.remark" maxlength="200" show-word-limit placeholder="可选说明" />
        </el-form-item>
        <el-form-item label="选择图片">
          <el-upload
            ref="uploader"
            :auto-upload="false"
            :multiple="true"
            :limit="10"
            accept="image/png,image/jpeg,image/webp,image/gif"
            list-type="picture-card"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            :file-list="fileList"
          >
            <i class="el-icon-plus" />
          </el-upload>
          <p class="hint">支持 jpg/png/webp/gif，单张不超过 {{ maxSizeMb }}MB；多张时按列表顺序依次分配排序值。</p>
        </el-form-item>
        <el-form-item label="起始排序">
          <el-input-number v-model="uploadForm.sortOrder" :min="0" :max="9999" />
          <span class="hint" style="margin-left: 8px">多张图片依次 +1</span>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="uploadOpen = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="submitUpload">
          上传并保存{{ fileList.length > 1 ? `（${fileList.length} 张）` : '' }}
        </el-button>
      </span>
    </el-dialog>

    <el-dialog title="编辑配置" :visible.sync="editOpen" width="560px" append-to-body>
      <el-form :model="editForm" label-width="96px" size="small">
        <el-form-item label="预览">
          <el-image
            v-if="editForm.url"
            :src="editForm.url"
            :preview-src-list="[editForm.url]"
            fit="cover"
            style="width: 160px; height: 100px; border-radius: 4px"
          />
        </el-form-item>
        <el-form-item label="配置 key">
          <el-input v-model="editForm.assetKey" maxlength="64" />
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="editForm.title" maxlength="64" show-word-limit />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="editForm.sortOrder" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="editForm.enabled" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="editForm.remark" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="editOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEdit">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import {
  listPageAssets,
  listPageAssetKeys,
  addPageAsset,
  updatePageAsset,
  delPageAsset,
  uploadPageAssetImage
} from '@/api/pets'

const PRESET_KEYS = ['share-home', 'share-mine', 'home-banner']
const MAX_SIZE_MB = 10

export default {
  name: 'PetsPageAssets',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      keySummaries: [],
      query: {
        assetKey: '',
        enabled: '',
        keyword: '',
        pageNum: 1,
        pageSize: 20
      },
      uploadOpen: false,
      uploading: false,
      uploadForm: {
        assetKey: '',
        title: '',
        remark: '',
        sortOrder: 0
      },
      fileList: [],
      editOpen: false,
      saving: false,
      editForm: {
        id: null,
        assetKey: '',
        url: '',
        title: '',
        sortOrder: 0,
        enabled: true,
        remark: ''
      },
      maxSizeMb: MAX_SIZE_MB
    }
  },
  computed: {
    existingKeys() {
      return this.keySummaries
        .map(item => item.key)
        .filter(Boolean)
        .slice(0, 12)
    },
    keyOptions() {
      const map = new Map()
      PRESET_KEYS.forEach(key => map.set(key, { key, total: 0, enabledCount: 0 }))
      this.keySummaries.forEach(item => map.set(item.key, item))
      return Array.from(map.values())
    }
  },
  created() {
    this.loadData()
    this.loadKeys()
  },
  methods: {
    loadData() {
      this.loading = true
      const params = { pageNum: this.query.pageNum, pageSize: this.query.pageSize }
      if (this.query.assetKey) params.assetKey = this.query.assetKey
      if (this.query.enabled === true || this.query.enabled === false) params.enabled = this.query.enabled
      if (this.query.keyword) params.keyword = this.query.keyword
      listPageAssets(params)
        .then(res => {
          this.rows = res.rows || []
          this.total = res.total || 0
        })
        .finally(() => {
          this.loading = false
        })
    },
    loadKeys() {
      listPageAssetKeys().then(res => {
        this.keySummaries = res.data || []
      })
    },
    handleQuery() {
      this.query.pageNum = 1
      this.loadData()
      this.loadKeys()
    },
    resetQuery() {
      this.query = { assetKey: '', enabled: '', keyword: '', pageNum: 1, pageSize: 20 }
      this.loadData()
      this.loadKeys()
    },
    previewList(row) {
      return row.url ? [row.url] : []
    },
    openUpload() {
      this.uploadForm = { assetKey: this.query.assetKey || '', title: '', remark: '', sortOrder: 0 }
      this.fileList = []
      this.uploadOpen = true
    },
    handleFileChange(file, fileList) {
      const raw = file.raw || {}
      const isImage = (raw.type || '').startsWith('image/')
      if (!isImage) {
        this.$modal.msgWarning('只支持图片文件')
        this.fileList = fileList.filter(item => item.uid !== file.uid)
        return
      }
      if (raw.size > MAX_SIZE_MB * 1024 * 1024) {
        this.$modal.msgWarning(`单张图片不能超过 ${MAX_SIZE_MB}MB`)
        this.fileList = fileList.filter(item => item.uid !== file.uid)
        return
      }
      this.fileList = fileList
    },
    handleFileRemove(file, fileList) {
      this.fileList = fileList
    },
    submitUpload() {
      const assetKey = (this.uploadForm.assetKey || '').trim()
      if (!assetKey) {
        this.$modal.msgWarning('请填写配置 key')
        return
      }
      if (!/^[a-z0-9][a-z0-9-]{0,63}$/.test(assetKey)) {
        this.$modal.msgWarning('key 只能是小写字母、数字和短横线')
        return
      }
      if (!this.fileList.length) {
        this.$modal.msgWarning('请选择要上传的图片')
        return
      }
      this.uploading = true
      const files = this.fileList.map(item => item.raw).filter(Boolean)
      const created = []
      const failed = []
      const run = (index) => {
        if (index >= files.length) {
          this.uploading = false
          this.uploadOpen = false
          this.$modal.msgSuccess(`已保存 ${created.length} 张${failed.length ? `，失败 ${failed.length} 张` : ''}`)
          this.handleQuery()
          return
        }
        const baseSort = Number(this.uploadForm.sortOrder) || 0
        uploadPageAssetImage(files[index])
          .then(res => {
            const media = res.data || {}
            return addPageAsset({
              assetKey,
              fileId: media.fileId,
              title: this.uploadForm.title,
              sortOrder: baseSort + index,
              enabled: true,
              remark: this.uploadForm.remark
            })
          })
          .then(() => {
            created.push(files[index].name)
          })
          .catch(() => {
            failed.push(files[index].name)
          })
          .then(() => run(index + 1))
      }
      run(0)
    },
    openEdit(row) {
      this.editForm = {
        id: row.id,
        assetKey: row.assetKey,
        url: row.url,
        title: row.title,
        sortOrder: row.sortOrder,
        enabled: row.enabled,
        remark: row.remark
      }
      this.editOpen = true
    },
    submitEdit() {
      if (!/^[a-z0-9][a-z0-9-]{0,63}$/.test((this.editForm.assetKey || '').trim())) {
        this.$modal.msgWarning('key 只能是小写字母、数字和短横线')
        return
      }
      this.saving = true
      updatePageAsset({
        id: this.editForm.id,
        assetKey: (this.editForm.assetKey || '').trim(),
        title: this.editForm.title,
        sortOrder: this.editForm.sortOrder,
        enabled: this.editForm.enabled,
        remark: this.editForm.remark
      })
        .then(() => {
          this.$modal.msgSuccess('已保存')
          this.editOpen = false
          this.handleQuery()
        })
        .finally(() => {
          this.saving = false
        })
    },
    toggleEnabled(row, value) {
      updatePageAsset({ id: row.id, enabled: value })
        .then(() => {
          row.enabled = value
          this.$modal.msgSuccess(value ? '已启用' : '已停用')
          this.loadKeys()
        })
        .catch(() => {})
    },
    handleDelete(row) {
      this.$modal.confirm(`确认删除「${row.assetKey}」下的这张配置图片？图片文件会在没有其他引用时回收。`)
        .then(() => delPageAsset(row.id))
        .then(() => {
          this.$modal.msgSuccess('已删除')
          this.handleQuery()
        })
        .catch(() => {})
    },
    formatTime(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').replace(/(\.\d+)?([+-]\d{2}:\d{2})?$/, '')
    }
  }
}
</script>

<style scoped>
.muted {
  color: #909399;
  font-size: 12px;
}

.hint {
  color: #909399;
  font-size: 12px;
  margin: 4px 0 0;
  line-height: 1.5;
}
</style>
