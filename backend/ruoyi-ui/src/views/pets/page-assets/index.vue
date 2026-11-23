<template>
  <div class="app-container">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
      title="页面配置：按 key 组织的运营图片位（首页 Banner、活动头图等），小程序匿名按 key 取图。"
    >
      <p class="alert-line">
        与「分享配置」的分工：本页只管<b>图片位 + 点击跳转</b>；分享卡片的标题、分享图和站内链接在
        <b>宠物社区 → 分享配置</b>（表 <code>pm_share_config</code>）维护，两者互不覆盖。
      </p>
      <p class="alert-line">
        每张图可以单独配置跳转方式与跳转路径；<code>none</code> 表示纯展示、不可点击。
        图片先上传再建配置，地址与尺寸以服务端解析结果为准。
      </p>
    </el-alert>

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
      <el-table-column label="配置 key" prop="assetKey" width="170" show-overflow-tooltip />
      <el-table-column label="标题 / 文案" prop="title" min-width="150" show-overflow-tooltip>
        <template slot-scope="scope">
          <span v-if="scope.row.title">{{ scope.row.title }}</span>
          <span v-else class="muted">未填</span>
        </template>
      </el-table-column>
      <el-table-column label="点击跳转" min-width="260">
        <template slot-scope="scope">
          <el-tag :type="jumpTagType(scope.row.jumpType)" size="mini" disable-transitions>
            {{ jumpLabel(scope.row.jumpType) }}
          </el-tag>
          <span v-if="scope.row.jumpPath" class="jump-path" :title="scope.row.jumpPath">
            {{ scope.row.jumpPath }}
          </span>
          <span v-else class="muted">（不可点击）</span>
        </template>
      </el-table-column>
      <el-table-column label="尺寸" width="105">
        <template slot-scope="scope">{{ scope.row.width }} × {{ scope.row.height }}</template>
      </el-table-column>
      <el-table-column label="排序" prop="sortOrder" width="70" />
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
      <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
      <el-table-column label="更新时间" width="165">
        <template slot-scope="scope">{{ formatTime(scope.row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center" fixed="right">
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

    <el-dialog title="上传并新建配置" :visible.sync="uploadOpen" width="680px" append-to-body>
      <el-form :model="uploadForm" label-width="96px" size="small">
        <el-form-item label="配置 key" required>
          <el-input
            v-model="uploadForm.assetKey"
            maxlength="64"
            placeholder="直接填写 key，例如 home-banner"
          />
          <p class="hint">
            key 在这里直接输入，服务端没有单独的「选项字典」要维护；同一个 key 可以配置一张或多张图片。
            只能使用小写字母、数字和短横线：运营图片位按用途自拟，例如 <code>home-banner</code>、
            <code>activity-spring</code>。
            <template v-if="existingKeys.length">
              已配置的 key：{{ existingKeys.join('、') }}。
            </template>
          </p>
        </el-form-item>
        <el-form-item label="标题 / 文案">
          <el-input v-model="uploadForm.title" maxlength="64" show-word-limit placeholder="运营备注，例如：双十一活动头图" />
        </el-form-item>
        <el-form-item label="跳转方式">
          <el-select v-model="uploadForm.jumpType" style="width: 240px" @change="handleUploadJumpTypeChange">
            <el-option
              v-for="item in jumpTypes"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <p class="hint">{{ jumpHint(uploadForm.jumpType) }}</p>
        </el-form-item>
        <el-form-item v-if="uploadForm.jumpType !== 'none'" label="跳转路径">
          <el-input
            v-model="uploadForm.jumpPath"
            maxlength="512"
            :placeholder="jumpPlaceholder(uploadForm.jumpType)"
          />
          <p v-if="uploadForm.jumpType === 'page'" class="hint">
            常用页面：
            <el-link
              v-for="preset in pagePresets"
              :key="preset"
              type="primary"
              :underline="false"
              style="margin-right: 8px"
              @click="uploadForm.jumpPath = preset"
            >{{ preset }}</el-link>
          </p>
          <p v-if="uploadForm.jumpType === 'tab'" class="hint">
            tabBar 只有两个页面：
            <el-link
              type="primary"
              :underline="false"
              style="margin-right: 8px"
              @click="uploadForm.jumpPath = '/pages/community/index'"
            >/pages/community/index</el-link>
            <el-link
              type="primary"
              :underline="false"
              @click="uploadForm.jumpPath = '/pages/mine/index'"
            >/pages/mine/index</el-link>
          </p>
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
          <p class="hint">
            支持 jpg/png/webp/gif，单张不超过 {{ maxSizeMb }}MB；多张时按列表顺序依次分配排序值。
            多张图片会共用这里填写的跳转；每张图要跳不同页面时，先上传再逐条编辑。
          </p>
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

    <el-dialog title="编辑配置" :visible.sync="editOpen" width="600px" append-to-body>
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
        <el-form-item label="标题 / 文案">
          <el-input v-model="editForm.title" maxlength="64" show-word-limit />
        </el-form-item>
        <el-form-item label="跳转方式">
          <el-select v-model="editForm.jumpType" style="width: 240px" @change="handleEditJumpTypeChange">
            <el-option
              v-for="item in jumpTypes"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <p class="hint">{{ jumpHint(editForm.jumpType) }}</p>
        </el-form-item>
        <el-form-item v-if="editForm.jumpType !== 'none'" label="跳转路径">
          <el-input
            v-model="editForm.jumpPath"
            maxlength="512"
            :placeholder="jumpPlaceholder(editForm.jumpType)"
          />
          <p v-if="editForm.jumpType === 'page'" class="hint">
            常用页面：
            <el-link
              v-for="preset in pagePresets"
              :key="preset"
              type="primary"
              :underline="false"
              style="margin-right: 8px"
              @click="editForm.jumpPath = preset"
            >{{ preset }}</el-link>
          </p>
          <p v-if="editForm.jumpType === 'tab'" class="hint">
            tabBar 只有两个页面：
            <el-link
              type="primary"
              :underline="false"
              style="margin-right: 8px"
              @click="editForm.jumpPath = '/pages/community/index'"
            >/pages/community/index</el-link>
            <el-link
              type="primary"
              :underline="false"
              @click="editForm.jumpPath = '/pages/mine/index'"
            >/pages/mine/index</el-link>
          </p>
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

const PRESET_KEYS = ['home-banner']
const MAX_SIZE_MB = 10
const KEY_PATTERN = /^[a-z0-9][a-z0-9-]{0,63}$/

// 与后端 PageAssetService 的跳转类型保持一致
const JUMP_TYPES = [
  { value: 'none', label: '不跳转（纯展示）' },
  { value: 'page', label: '小程序页面（navigateTo）' },
  { value: 'tab', label: 'tabBar 页面（switchTab）' },
  { value: 'webview', label: '网页（webview）' },
  { value: 'copy', label: '复制文本' }
]

const JUMP_HINTS = {
  none: '纯展示：用户点击图片不触发任何动作。',
  page: '打开小程序普通页面，可带 query，例如 /packages/pet/pages/detail/index?id=12。',
  tab: '切换底部 tab 页，必须用 switchTab，且不支持携带参数。',
  webview: '打开网页，必须以 http:// 或 https:// 开头；正式环境建议 https。',
  copy: '点击后复制这段文本（微信号、口令等），路径就是文案本身。'
}

const JUMP_PLACEHOLDERS = {
  page: '/packages/community/pages/ranking/index?period=week',
  tab: '/pages/community/index',
  webview: 'https://example.com/activity',
  copy: '复制内容，例如微信号 petsme2026'
}

export default {
  name: 'PetsPageAssets',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      keySummaries: [],
      jumpTypes: JUMP_TYPES,
      pagePresets: [
        '/packages/community/pages/ranking/index',
        '/packages/community/pages/search/index',
        '/packages/compose/pages/post/index',
        '/packages/profile/pages/settings/index'
      ],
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
        sortOrder: 0,
        jumpType: 'none',
        jumpPath: ''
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
        jumpType: 'none',
        jumpPath: '',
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
    jumpLabel(type) {
      const matched = JUMP_TYPES.find(item => item.value === (type || 'none'))
      return matched ? matched.label : type
    },
    jumpTagType(type) {
      switch (type) {
        case 'page':
          return 'success'
        case 'tab':
          return 'warning'
        case 'webview':
          return 'primary'
        case 'copy':
          return 'info'
        default:
          return 'info'
      }
    },
    jumpHint(type) {
      return JUMP_HINTS[type || 'none']
    },
    jumpPlaceholder(type) {
      return JUMP_PLACEHOLDERS[type] || ''
    },
    handleUploadJumpTypeChange(type) {
      if (type === 'none') this.uploadForm.jumpPath = ''
    },
    handleEditJumpTypeChange(type) {
      if (type === 'none') this.editForm.jumpPath = ''
    },
    /**
     * 与后端 PageAssetService#normalizeJump 保持同一套规则，先在端上拦住明显错误。
     */
    validateJump(type, path, fail) {
      if (!type || type === 'none') return true
      const value = (path || '').trim()
      if (!value) {
        fail('请填写跳转路径')
        return false
      }
      if (value.length > 512) {
        fail('跳转路径不能超过 512 个字符')
        return false
      }
      if (type === 'page' || type === 'tab') {
        if (!value.startsWith('/') || value.startsWith('//')) {
          fail('小程序页面路径必须以单个 / 开头')
          return false
        }
        if (/\s/.test(value)) {
          fail('小程序页面路径不能包含空白字符')
          return false
        }
        if (value.includes('://')) {
          fail('网页地址请把跳转方式改为「网页」')
          return false
        }
        if (type === 'tab' && value.includes('?')) {
          fail('tabBar 页面不支持带参数，请改用「小程序页面」')
          return false
        }
      }
      if (type === 'webview' && !/^https?:\/\/\S+$/i.test(value)) {
        fail('网页跳转路径必须以 http:// 或 https:// 开头')
        return false
      }
      return true
    },
    openUpload() {
      this.uploadForm = {
        assetKey: this.query.assetKey || '',
        title: '',
        remark: '',
        sortOrder: 0,
        jumpType: 'none',
        jumpPath: ''
      }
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
      if (!KEY_PATTERN.test(assetKey)) {
        this.$modal.msgWarning('key 只能是小写字母、数字和短横线')
        return
      }
      if (!this.fileList.length) {
        this.$modal.msgWarning('请选择要上传的图片')
        return
      }
      if (!this.validateJump(this.uploadForm.jumpType, this.uploadForm.jumpPath, msg => this.$modal.msgWarning(msg))) {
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
              jumpType: this.uploadForm.jumpType,
              jumpPath: this.uploadForm.jumpType === 'none' ? '' : this.uploadForm.jumpPath.trim(),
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
        jumpType: row.jumpType || 'none',
        jumpPath: row.jumpPath || '',
        remark: row.remark
      }
      this.editOpen = true
    },
    submitEdit() {
      const assetKey = (this.editForm.assetKey || '').trim()
      if (!KEY_PATTERN.test(assetKey)) {
        this.$modal.msgWarning('key 只能是小写字母、数字和短横线')
        return
      }
      if (!this.validateJump(this.editForm.jumpType, this.editForm.jumpPath, msg => this.$modal.msgWarning(msg))) {
        return
      }
      this.saving = true
      updatePageAsset({
        id: this.editForm.id,
        assetKey,
        title: this.editForm.title,
        sortOrder: this.editForm.sortOrder,
        enabled: this.editForm.enabled,
        jumpType: this.editForm.jumpType,
        jumpPath: this.editForm.jumpType === 'none' ? '' : this.editForm.jumpPath.trim(),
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

.alert-line {
  margin: 0;
  line-height: 1.6;
  font-size: 12px;
}

.jump-path {
  margin-left: 6px;
  font-size: 12px;
  color: #606266;
  display: inline-block;
  max-width: 190px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: middle;
}
</style>
