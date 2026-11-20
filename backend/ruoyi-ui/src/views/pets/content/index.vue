<template>
  <div class="app-container">
    <el-tabs v-model="tab" @tab-click="handleTabChange">
      <el-tab-pane label="帖子" name="posts" />
      <el-tab-pane label="宠物" name="pets" />
      <el-tab-pane label="投票" name="votes" />
      <el-tab-pane label="媒体" name="media" />
    </el-tabs>

    <!-- 筛选 -->
    <el-form :inline="true" size="small" @submit.native.prevent>
      <el-form-item label="关键词">
        <el-input
          v-model="query.keyword"
          placeholder="内容 / 用户ID / 帖子ID"
          clearable
          style="width: 200px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>

      <template v-if="tab === 'posts'">
        <el-form-item label="类型">
          <el-select v-model="query.cardType" placeholder="全部" clearable style="width: 110px">
            <el-option label="晒图帖" value="image" />
            <el-option label="投票帖" value="vote" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核">
          <el-select v-model="query.reviewStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="待审核" value="pending" />
            <el-option label="已通过" value="published" />
            <el-option label="已驳回" value="rejected" />
            <el-option label="草稿" value="draft" />
          </el-select>
        </el-form-item>
        <el-form-item label="IP 属地">
          <el-select v-model="query.provinceId" placeholder="全部" clearable filterable style="width: 140px">
            <el-option v-for="item in provinces" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
      </template>

      <template v-if="tab === 'pets'">
        <el-form-item label="可见性">
          <el-select v-model="query.visibility" placeholder="全部" clearable style="width: 110px">
            <el-option label="公开" value="public" />
            <el-option label="私密" value="private" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px">
            <el-option label="正常" value="normal" />
            <el-option label="停用" value="disabled" />
          </el-select>
        </el-form-item>
      </template>

      <template v-if="tab === 'media'">
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="临时" value="temporary" />
            <el-option label="已发布" value="published" />
            <el-option label="已驳回" value="rejected" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-input v-model="query.mime" placeholder="image/png" clearable style="width: 140px" />
        </el-form-item>
      </template>

      <el-form-item>
        <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
        <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
        <el-button type="warning" plain icon="el-icon-download" @click="handleExport">导出 Excel</el-button>
      </el-form-item>
    </el-form>

    <!-- 帖子 -->
    <el-table v-if="tab === 'posts'" v-loading="loading" :data="rows" size="small" border>
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="图片" width="190">
        <template slot-scope="scope">
          <div class="thumb-row">
            <el-image
              v-for="(image, index) in scope.row.images.slice(0, 3)"
              :key="image.fileId || index"
              :src="image.url"
              :preview-src-list="scope.row.images.map(item => item.url)"
              fit="cover"
              class="thumb"
            />
            <span v-if="scope.row.images.length > 3" class="thumb-more">+{{ scope.row.images.length - 3 }}</span>
            <span v-if="!scope.row.images.length" class="thumb-empty">无图</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="内容" min-width="220" show-overflow-tooltip>
        <template slot-scope="scope">
          <div class="content-cell">
            <el-tag v-if="scope.row.cardType === 'vote'" size="mini" type="warning">投票</el-tag>
            <span>{{ scope.row.content || '（无正文）' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="作者" width="130">
        <template slot-scope="scope">
          {{ scope.row.author ? scope.row.author.nickname || scope.row.author.userId : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="关联宠物" width="140">
        <template slot-scope="scope">
          <span v-if="!scope.row.pets.length">-</span>
          <el-tag
            v-for="pet in scope.row.pets"
            :key="pet.id"
            size="mini"
            type="info"
            class="pet-tag"
          >{{ pet.name }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="IP 属地" width="100">
        <template slot-scope="scope">{{ scope.row.provinceName || '-' }}</template>
      </el-table-column>
      <el-table-column label="投票" width="90">
        <template slot-scope="scope">
          <span v-if="scope.row.vote">{{ scope.row.vote.totalVotes }} 票</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="审核" width="90">
        <template slot-scope="scope">
          <el-tag size="mini" :type="reviewTagType(scope.row.reviewStatus)">
            {{ reviewText(scope.row.reviewStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="点赞" prop="likeCount" width="70" />
      <el-table-column label="创建时间" prop="createdAt" width="170" />
      <el-table-column label="操作" width="230" fixed="right" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="openPost(scope.row)">详情</el-button>
          <el-button type="text" size="mini" @click="openPostEdit(scope.row)">编辑</el-button>
          <el-button
            v-if="scope.row.reviewStatus !== 'rejected'"
            type="text"
            size="mini"
            style="color: #e6a23c"
            @click="takeDown(scope.row)"
          >下架</el-button>
          <el-button type="text" size="mini" style="color: #f56c6c" @click="removePost(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 宠物 -->
    <el-table v-if="tab === 'pets'" v-loading="loading" :data="rows" size="small" border>
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="头像" width="90">
        <template slot-scope="scope">
          <el-image
            v-if="scope.row.avatarUrl"
            :src="scope.row.avatarUrl"
            :preview-src-list="[scope.row.avatarUrl]"
            fit="cover"
            class="thumb"
          />
          <span v-else class="thumb-empty">无</span>
        </template>
      </el-table-column>
      <el-table-column label="昵称" prop="name" min-width="120" />
      <el-table-column label="分类" prop="categoryName" width="120" />
      <el-table-column label="主管理员" width="160">
        <template slot-scope="scope">
          {{ scope.row.adminNickname || '-' }}<span class="muted">#{{ scope.row.adminUserId }}</span>
        </template>
      </el-table-column>
      <el-table-column label="性别" prop="gender" width="80" />
      <el-table-column label="可见性" width="90">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.visibility === 'public' ? 'success' : 'info'">
            {{ scope.row.visibility === 'public' ? '公开' : '私密' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="绝育" width="110">
        <template slot-scope="scope">
          <span v-if="scope.row.neutered === true">已绝育</span>
          <span v-else-if="scope.row.neutered === false">未绝育</span>
          <span v-else class="muted">-</span>
          <el-tag
            size="mini"
            :type="scope.row.neuteredVisible ? 'success' : 'info'"
            style="margin-left: 4px"
          >{{ scope.row.neuteredVisible ? '公开' : '仅自己' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="照片墙" width="90">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.wallPublic === false ? 'info' : 'success'">
            {{ scope.row.wallPublic === false ? '仅养护人' : '公开' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="照片" prop="photoCount" width="70" />
      <el-table-column label="获赞" prop="likeCount" width="70" />
      <el-table-column label="MBTI" width="90">
        <template slot-scope="scope">{{ scope.row.mbtiTypeCode || '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.status === 'normal' ? 'success' : 'danger'">
            {{ scope.row.status === 'normal' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="openPet(scope.row)">详情</el-button>
          <el-button type="text" size="mini" style="color: #f56c6c" @click="removePet(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 投票 -->
    <el-table v-if="tab === 'votes'" v-loading="loading" :data="rows" size="small" border>
      <el-table-column label="投票ID" width="90">
        <template slot-scope="scope">{{ scope.row.vote ? scope.row.vote.id : '-' }}</template>
      </el-table-column>
      <el-table-column label="问题" min-width="240" show-overflow-tooltip>
        <template slot-scope="scope">{{ scope.row.vote ? scope.row.vote.question : scope.row.content }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.vote && scope.row.vote.status === 'open' ? 'success' : 'info'">
            {{ scope.row.vote ? (scope.row.vote.status === 'open' ? '进行中' : '已结束') : '-' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="总票数" width="90">
        <template slot-scope="scope">{{ scope.row.vote ? scope.row.vote.totalVotes : 0 }}</template>
      </el-table-column>
      <el-table-column label="选项数" width="90">
        <template slot-scope="scope">{{ scope.row.vote ? scope.row.vote.options.length : 0 }}</template>
      </el-table-column>
      <el-table-column label="截止时间" width="180">
        <template slot-scope="scope">{{ scope.row.vote ? scope.row.vote.deadlineAt : '-' }}</template>
      </el-table-column>
      <el-table-column label="作者" width="130">
        <template slot-scope="scope">
          {{ scope.row.author ? scope.row.author.nickname || scope.row.author.userId : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="IP 属地" width="100">
        <template slot-scope="scope">{{ scope.row.provinceName || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="110" fixed="right" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" @click="openPost(scope.row)">选项/详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 媒体 -->
    <el-table v-if="tab === 'media'" v-loading="loading" :data="rows" size="small" border>
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="预览" width="100">
        <template slot-scope="scope">
          <el-image
            v-if="isImage(scope.row)"
            :src="scope.row.url"
            :preview-src-list="[scope.row.url]"
            fit="cover"
            class="thumb"
          />
          <el-link v-else :href="scope.row.url" target="_blank" type="primary" style="font-size: 12px">打开</el-link>
        </template>
      </el-table-column>
      <el-table-column label="地址" prop="url" min-width="240" show-overflow-tooltip />
      <el-table-column label="类型" prop="mime" width="120" />
      <el-table-column label="大小" width="100">
        <template slot-scope="scope">{{ formatSize(scope.row.size) }}</template>
      </el-table-column>
      <el-table-column label="尺寸" width="110">
        <template slot-scope="scope">{{ scope.row.width || 0 }} × {{ scope.row.height || 0 }}</template>
      </el-table-column>
      <el-table-column label="上传人" width="160">
        <template slot-scope="scope">
          {{ scope.row.ownerNickname || '-' }}<span class="muted">#{{ scope.row.ownerUserId }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.status === 'published' ? 'success' : 'info'">
            {{ scope.row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" prop="createdAt" width="170" />
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="query.pageNum"
      :limit.sync="query.pageSize"
      @pagination="loadData"
    />

    <!-- 帖子详情 -->
    <el-dialog :title="postTitle" :visible.sync="postOpen" width="860px" append-to-body>
      <div v-if="currentPost" class="detail">
        <div v-if="currentPost.images.length" class="detail__images">
          <el-image
            v-for="(image, index) in currentPost.images"
            :key="image.fileId || index"
            :src="image.url"
            :preview-src-list="currentPost.images.map(item => item.url)"
            fit="cover"
            class="detail__image"
          />
        </div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="帖子ID">{{ currentPost.id }}</el-descriptions-item>
          <el-descriptions-item label="类型">
            {{ currentPost.cardType === 'vote' ? '投票' : '晒图' }}
          </el-descriptions-item>
          <el-descriptions-item label="作者">
            {{ currentPost.author ? (currentPost.author.nickname || currentPost.author.userId) : '-' }}
            <span class="muted">#{{ currentPost.author ? currentPost.author.userId : '' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="IP 属地">{{ currentPost.provinceName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ currentPost.categoryL1Id || '-' }}</el-descriptions-item>
          <el-descriptions-item label="审核状态">{{ reviewText(currentPost.reviewStatus) }}</el-descriptions-item>
          <el-descriptions-item label="点赞">{{ currentPost.likeCount }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ currentPost.createdAt }}</el-descriptions-item>
          <el-descriptions-item label="发布时间">{{ currentPost.publishedAt || '-' }}</el-descriptions-item>
          <el-descriptions-item label="关联宠物">
            <el-tag v-for="pet in currentPost.pets" :key="pet.id" size="mini" type="info" class="pet-tag">
              {{ pet.name }}
            </el-tag>
            <span v-if="!currentPost.pets.length">-</span>
          </el-descriptions-item>
        </el-descriptions>
        <div class="detail__body">{{ currentPost.content || '（无正文）' }}</div>

        <template v-if="currentPost.vote">
          <el-divider content-position="left">投票选项</el-divider>
          <el-table :data="currentPost.vote.options" size="small" border>
            <el-table-column label="选项" prop="text" min-width="180" />
            <el-table-column label="票数" prop="voteCount" width="90" />
            <el-table-column label="比例" width="100">
              <template slot-scope="scope">{{ percent(scope.row.voteCount) }}</template>
            </el-table-column>
            <el-table-column label="配图" width="120">
              <template slot-scope="scope">
                <el-image
                  v-if="scope.row.imageUrl"
                  :src="scope.row.imageUrl"
                  :preview-src-list="[scope.row.imageUrl]"
                  fit="cover"
                  class="thumb"
                />
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>
          <p class="muted muted--block">
            状态：{{ currentPost.vote.status === 'open' ? '进行中' : '已结束' }} ·
            总票数 {{ currentPost.vote.totalVotes }} · 截止 {{ currentPost.vote.deadlineAt }}
          </p>
        </template>
      </div>
    </el-dialog>

    <!-- 帖子编辑 -->
    <el-dialog title="编辑帖子" :visible.sync="postEditOpen" width="620px" append-to-body>
      <el-form :model="postForm" label-width="90px" size="small">
        <el-form-item label="正文">
          <el-input v-model="postForm.content" type="textarea" :rows="4" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="一级分类">
          <el-input v-model="postForm.categoryL1Id" placeholder="例如 cat / dog，留空表示未分类" />
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="postForm.reviewStatus" style="width: 200px">
            <el-option label="待审核" value="pending" />
            <el-option label="已通过" value="published" />
            <el-option label="已驳回" value="rejected" />
            <el-option label="草稿" value="draft" />
          </el-select>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="postEditOpen = false">取消</el-button>
        <el-button type="primary" @click="savePost">保存</el-button>
      </span>
    </el-dialog>

    <!-- 宠物详情 -->
    <el-dialog :title="petTitle" :visible.sync="petOpen" width="900px" append-to-body>
      <div v-if="currentPet" v-loading="petLoading" class="detail">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="宠物ID">{{ currentPet.pet.id }}</el-descriptions-item>
          <el-descriptions-item label="昵称">{{ currentPet.pet.name }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ currentPet.pet.categoryName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="主管理员">
            {{ currentPet.pet.adminNickname || '-' }}<span class="muted">#{{ currentPet.pet.adminUserId }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="可见性">
            {{ currentPet.pet.visibility === 'public' ? '公开' : '私密' }}
          </el-descriptions-item>
          <el-descriptions-item label="时间线">
            {{ currentPet.pet.timelinePublic ? '公开' : '私密' }}
          </el-descriptions-item>
          <el-descriptions-item label="绝育状态">
            {{ currentPet.pet.neutered === true ? '已绝育' : (currentPet.pet.neutered === false ? '未绝育' : '-') }}
            · {{ currentPet.pet.neuteredVisible ? '对外公开' : '仅自己' }}
          </el-descriptions-item>
          <el-descriptions-item label="照片墙公开">
            {{ currentPet.pet.wallPublic === false ? '仅养护人可见' : '公开' }}
          </el-descriptions-item>
          <el-descriptions-item label="获赞">{{ currentPet.pet.likeCount }}</el-descriptions-item>
          <el-descriptions-item label="MBTI">{{ currentPet.pet.mbtiTypeCode || '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ currentPet.pet.createdAt }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">相册（{{ currentPet.photos.length }}）</el-divider>
        <div class="detail__images">
          <el-image
            v-for="photo in currentPet.photos"
            :key="photo.fileId"
            :src="photo.url"
            :preview-src-list="currentPet.photos.map(item => item.url)"
            fit="cover"
            class="detail__image"
          />
          <span v-if="!currentPet.photos.length" class="muted">暂无照片</span>
        </div>

        <template v-if="currentPet.wall">
          <el-divider content-position="left">照片墙</el-divider>
          <p class="muted muted--block">
            模板 {{ currentPet.wall.layoutId }} · 模式 {{ currentPet.wall.mode }} ·
            间距 {{ currentPet.wall.gap }} · 照片 {{ (currentPet.wall.photoIds || []).join(',') || '无' }}
          </p>
        </template>

        <el-divider content-position="left">健康记录（{{ currentPet.careRecords.length }}）</el-divider>
        <el-table :data="currentPet.careRecords" size="mini" border>
          <el-table-column label="类型" prop="type" width="90" />
          <el-table-column label="标题" prop="title" min-width="160" />
          <el-table-column label="产品" prop="productName" width="140" />
          <el-table-column label="发生日期" prop="happenedAt" width="110" />
          <el-table-column label="下次到期" prop="nextDueAt" width="110" />
        </el-table>

        <el-divider content-position="left">时间线（{{ currentPet.timeline.length }}）</el-divider>
        <el-table :data="currentPet.timeline" size="mini" border>
          <el-table-column label="标题" prop="title" min-width="150" />
          <el-table-column label="发生时间" prop="occurredAt" width="180" />
          <el-table-column label="可见性" width="80">
            <template slot-scope="scope">{{ scope.row.visibility === 'public' ? '公开' : '私密' }}</template>
          </el-table-column>
          <el-table-column label="来源" prop="origin" width="90" />
          <el-table-column label="照片" width="200">
            <template slot-scope="scope">
              <el-image
                v-for="photo in scope.row.photos"
                :key="photo.fileId"
                :src="photo.url"
                :preview-src-list="scope.row.photos.map(item => item.url)"
                fit="cover"
                class="thumb thumb--mini"
              />
              <span v-if="!scope.row.photos.length">-</span>
            </template>
          </el-table-column>
        </el-table>

        <el-divider content-position="left">共同养护（{{ currentPet.members.length }}）</el-divider>
        <el-table :data="currentPet.members" size="mini" border>
          <el-table-column label="成员ID" prop="userId" width="100" />
          <el-table-column label="昵称" prop="nickname" min-width="140" />
          <el-table-column label="公开号" prop="publicUserNo" width="120" />
          <el-table-column label="槽位" prop="slotNo" width="80" />
          <el-table-column label="加入时间" prop="joinedAt" width="180" />
        </el-table>
        <p v-if="!currentPet.members.length" class="muted muted--block">无共同养护成员</p>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  listContentPosts,
  getContentPost,
  delContentPost,
  listContentPets,
  getContentPet,
  listContentMedia,
  listRegions,
  updateResource,
  delResource,
  takeDownPost
} from '@/api/pets'

const REVIEW_TEXT = {
  pending: '待审核',
  published: '已通过',
  rejected: '已驳回',
  draft: '草稿'
}

export default {
  name: 'PetsContent',
  data() {
    return {
      tab: 'posts',
      loading: false,
      rows: [],
      total: 0,
      query: {
        pageNum: 1,
        pageSize: 10,
        keyword: '',
        cardType: undefined,
        reviewStatus: undefined,
        provinceId: undefined,
        visibility: undefined,
        status: undefined,
        mime: ''
      },
      provinces: [],
      postOpen: false,
      postTitle: '',
      currentPost: null,
      postEditOpen: false,
      postForm: { id: null, content: '', categoryL1Id: '', reviewStatus: 'pending' },
      petOpen: false,
      petTitle: '',
      petLoading: false,
      currentPet: null
    }
  },
  created() {
    this.loadProvinces()
    this.loadData()
  },
  methods: {
    reviewText(status) {
      return REVIEW_TEXT[status] || status || '-'
    },
    reviewTagType(status) {
      if (status === 'published') return 'success'
      if (status === 'rejected') return 'danger'
      if (status === 'pending') return 'warning'
      return 'info'
    },
    isImage(row) {
      return (row.mime || '').indexOf('image') === 0
    },
    formatSize(size) {
      if (!size) return '0 B'
      if (size < 1024) return `${size} B`
      if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
      return `${(size / 1024 / 1024).toFixed(2)} MB`
    },
    percent(voteCount) {
      const total = this.currentPost && this.currentPost.vote ? this.currentPost.vote.totalVotes : 0
      if (!total) return '0%'
      return `${Math.round((voteCount / total) * 100)}%`
    },
    loadProvinces() {
      if (this.provinces.length) return
      listRegions({ level: 1 }).then(res => {
        this.provinces = res.data || []
      })
    },
    handleTabChange() {
      this.rows = []
      this.total = 0
      this.query.pageNum = 1
      this.loadData()
    },
    handleQuery() {
      this.query.pageNum = 1
      this.loadData()
    },
    resetQuery() {
      this.query = {
        pageNum: 1,
        pageSize: 10,
        keyword: '',
        cardType: undefined,
        reviewStatus: undefined,
        provinceId: undefined,
        visibility: undefined,
        status: undefined,
        mime: ''
      }
      this.loadData()
    },
    buildParams() {
      const params = { pageNum: this.query.pageNum, pageSize: this.query.pageSize }
      if (this.query.keyword) params.keyword = this.query.keyword
      if (this.tab === 'posts') {
        if (this.query.cardType) params.cardType = this.query.cardType
        if (this.query.reviewStatus) params.reviewStatus = this.query.reviewStatus
        if (this.query.provinceId) params.provinceId = this.query.provinceId
      }
      if (this.tab === 'pets') {
        if (this.query.visibility) params.visibility = this.query.visibility
        if (this.query.status) params.status = this.query.status
      }
      if (this.tab === 'media') {
        if (this.query.status) params.status = this.query.status
        if (this.query.mime) params.mime = this.query.mime
      }
      return params
    },
    loadData() {
      this.loading = true
      const params = this.buildParams()
      let request
      if (this.tab === 'posts') {
        request = listContentPosts(params)
      } else if (this.tab === 'votes') {
        params.cardType = 'vote'
        request = listContentPosts(params)
      } else if (this.tab === 'pets') {
        request = listContentPets(params)
      } else {
        delete params.keyword
        request = listContentMedia(params)
      }
      request
        .then(res => {
          this.rows = res.rows || []
          this.total = res.total || 0
        })
        .finally(() => {
          this.loading = false
        })
    },
    openPost(row) {
      this.postTitle = `帖子详情 #${row.id}`
      this.currentPost = row
      this.postOpen = true
      getContentPost(row.id).then(res => {
        if (res.data) this.currentPost = res.data
      })
    },
    openPostEdit(row) {
      this.postForm = {
        id: row.id,
        content: row.content,
        categoryL1Id: row.categoryL1Id,
        reviewStatus: row.reviewStatus
      }
      this.postEditOpen = true
    },
    savePost() {
      updateResource('posts', {
        id: this.postForm.id,
        content: this.postForm.content,
        categoryL1Id: this.postForm.categoryL1Id,
        reviewStatus: this.postForm.reviewStatus
      }).then(() => {
        this.$modal.msgSuccess('保存成功')
        this.postEditOpen = false
        this.loadData()
      })
    },
    takeDown(row) {
      this.$prompt('请输入下架原因', '下架内容', {
        inputValidator: value => (value && value.trim() ? true : '下架原因不能为空')
      }).then(({ value }) => {
        takeDownPost(row.id, { reason: value }).then(() => {
          this.$modal.msgSuccess('已下架')
          this.loadData()
        })
      }).catch(() => {})
    },
    removePost(row) {
      this.$modal
        .confirm(`确认删除帖子 #${row.id}？图片、投票与关联数据会一并清理。`)
        .then(() => delContentPost(row.id))
        .then(() => {
          this.$modal.msgSuccess('删除成功')
          this.loadData()
        })
        .catch(() => {})
    },
    openPet(row) {
      this.petTitle = `宠物详情 #${row.id} ${row.name}`
      this.currentPet = null
      this.petOpen = true
      this.petLoading = true
      getContentPet(row.id)
        .then(res => {
          this.currentPet = res.data
        })
        .finally(() => {
          this.petLoading = false
        })
    },
    removePet(row) {
      this.$modal
        .confirm(`确认删除宠物「${row.name}」？该操作会物理删除宠物及其照片记录。`)
        .then(() => delResource('pets', row.id))
        .then(() => {
          this.$modal.msgSuccess('删除成功')
          this.loadData()
        })
        .catch(() => {})
    },
    handleExport() {
      const params = this.buildParams()
      delete params.pageNum
      delete params.pageSize
      const actions = {
        posts: 'pet-admin/content/posts/export',
        votes: 'pet-admin/content/votes/export',
        pets: 'pet-admin/content/pets/export',
        media: 'pet-admin/content/media/export'
      }
      if (this.tab === 'votes') params.cardType = 'vote'
      this.download(actions[this.tab], params, `${this.tab}-${new Date().getTime()}.xlsx`)
    }
  }
}
</script>

<style scoped>
.thumb-row {
  display: flex;
  align-items: center;
  gap: 4px;
}
.thumb {
  width: 48px;
  height: 48px;
  border-radius: 4px;
  background: #f5f7fa;
}
.thumb--mini {
  width: 32px;
  height: 32px;
  margin-right: 4px;
}
.thumb-more {
  font-size: 12px;
  color: #909399;
}
.thumb-empty {
  font-size: 12px;
  color: #c0c4cc;
}
.content-cell {
  display: flex;
  align-items: center;
  gap: 6px;
}
.pet-tag {
  margin-right: 4px;
}
.muted {
  color: #909399;
  font-size: 12px;
  margin-left: 4px;
}
.muted--block {
  display: block;
  margin-top: 8px;
}
.detail__images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}
.detail__image {
  width: 120px;
  height: 120px;
  border-radius: 6px;
  background: #f5f7fa;
}
.detail__body {
  margin-top: 12px;
  padding: 10px 12px;
  background: #f8f9fb;
  border-radius: 6px;
  white-space: pre-wrap;
  line-height: 1.6;
}
</style>
