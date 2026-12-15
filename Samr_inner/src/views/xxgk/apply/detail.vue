<template>
  <div class="apply-detail-page">
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/apply' }">申请办理</el-breadcrumb-item>
        <el-breadcrumb-item>申请详情</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 顶部状态栏（对齐蓝湖 box_4 / box_5）-->
    <div class="status-card">
      <div class="status-row">
        <div class="status-left">
          <el-tag :type="getStatusTagType(dict.type.apply_status, detail.status)" effect="dark" size="medium" class="status-badge">
            {{ getDictLabel(dict.type.apply_status, detail.status) }}
          </el-tag>
          <span class="apply-no">
            <i class="el-icon-document-copy" style="margin-right:6px;color:#026dc6;" />
            {{ detail.applyNo || '-' }}
          </span>
        </div>
        <div class="status-right">
          <!-- 草稿/需修改 → 去修改 -->
          <el-button
            v-hasPermi="['xxgk:apply:edit']"
            :disabled="!canEdit"
            type="warning"
            size="small"
            icon="el-icon-edit"
            @click="handleEdit"
          >去修改</el-button>
          <!-- 已提交 → 撤销 -->
          <el-button
            v-show="canRevoke"
            v-hasPermi="['xxgk:apply:revoke']"
            type="warning"
            size="small"
            icon="el-icon-close"
            @click="handleRevoke"
          >撤销</el-button>
          <!-- 需补正 → 去补正 -->
          <el-button
            v-hasPermi="['xxgk:apply:edit']"
            :disabled="!canSupplement"
            type="warning"
            size="small"
            icon="el-icon-upload2"
            @click="handleSupplement"
          >去补正</el-button>
          <!-- 草稿/已撤销/需修改 → 删除 -->
          <el-button
            v-show="canDelete"
            v-hasPermi="['xxgk:apply:remove']"
            size="small"
            type="text"
            icon="el-icon-delete"
            style="color:#f56c6c"
            @click="handleDelete"
          >删除</el-button>
          <el-button icon="el-icon-back" plain size="small" @click="goBack">返回</el-button>
        </div>
      </div>
    </div>

    <!-- 主内容卡片 -->
    <div class="content-card">
      <!-- 申请人信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-user-solid" style="color:#409EFF;" /> 申请人信息
          <el-tag size="mini" style="margin-left:8px;" :type="detail.applicantType === 'NATURAL' ? 'primary' : 'success'">
            {{ detail.applicantType === 'NATURAL' ? '自然人' : (detail.applicantType === 'CORP' ? '法人' : '其他组织') }}
          </el-tag>
        </div>
        <el-descriptions :column="3" border size="small" class="info-descriptions">
          <!-- 个人用户字段 -->
          <template v-if="detail.applicantType === 'NATURAL'">
            <el-descriptions-item label="姓名">
              {{ detail.natureName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="工作单位">
              {{ detail.natureOrgName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="证件名称">
              {{ getIdCardTypeText(detail) }}
            </el-descriptions-item>
            <el-descriptions-item label="证件号码">
              {{ detail.idCardNumberMask || detail.idCardNumber || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="联系电话">
              {{ detail.phoneMask || detail.phone || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="传真">
              {{ detail.fax || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="证件照片（正面）">
              <el-link v-if="detail.idCardPhotoFront" type="primary" icon="el-icon-view" @click="previewImage(detail.idCardPhotoFront)">查看</el-link>
              <span v-else style="color:#c0c4cc;">未上传</span>
              <span style="margin:0 6px;color:#dcdfe6;">|</span>
              <span style="color:#606266;">反面：</span>
              <el-link v-if="detail.idCardPhotoBack" type="primary" icon="el-icon-view" @click="previewImage(detail.idCardPhotoBack)">查看</el-link>
              <span v-else style="color:#c0c4cc;">未上传</span>
            </el-descriptions-item>
          </template>

          <!-- 企业用户字段 -->
          <template v-if="detail.applicantType === 'CORP'">
            <el-descriptions-item label="名称">
              {{ detail.entName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="组织机构代码">
              {{ detail.creditCode || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="法人代表">
              {{ detail.entLegalPerson || detail.legalPerson || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="联系人姓名">
              {{ detail.contactName || detail.natureName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="联系电话">
              {{ detail.phoneMask || detail.phone || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="传真">
              {{ detail.fax || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="营业执照扫描件或照片">
              <el-link v-if="detail.entLicensePhoto" type="primary" icon="el-icon-view" @click="previewImage(detail.entLicensePhoto)">查看</el-link>
              <span v-else style="color:#c0c4cc;">未上传</span>
            </el-descriptions-item>
          </template>

          <!-- 公共字段 -->
          <el-descriptions-item :span="detail.applicantType === 'NATURAL' ? 3 : 3" label="通信地址和邮编">
            {{ detail.address || '-' }}
            <span v-if="detail.postalCode" style="margin-left:20px;">邮政编码：{{ detail.postalCode }}</span>
          </el-descriptions-item>
          <el-descriptions-item :span="3" label="联系人电子邮箱">
            <i class="el-icon-message" style="margin-right:4px;color:#67c23a;" />
            {{ detail.emailMask || detail.email || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 申请信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-edit-outline" style="color:#E6A23C;" /> 申请信息
        </div>
        <el-descriptions :column="1" border size="small" class="info-descriptions">
          <el-descriptions-item label="所需信息内容描述">
            <div class="long-text">{{ detail.applyContent || '暂无内容' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="所需信息的用途">
            <dict-tag :options="dict.type.apply_usage" :value="detail.applyUsage" />
          </el-descriptions-item>
          <el-descriptions-item label="具体用途">
            <div class="long-text">{{ detail.applyPurpose || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="获取信息的方式">
            <i class="el-icon-postcard" style="margin-right:4px;color:#409EFF;" />
            <dict-tag :options="dict.type.apply_info_format" :value="detail.applyInfoFormat" />
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 附件区（对齐蓝湖 box_6）-->
      <div v-if="attachments.length > 0" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-folder-opened" style="color:#F56C6C;" /> 附件
        </div>
        <div class="file-list">
          <div v-for="(file, idx) in attachments" :key="'att_'+idx" class="file-item">
            <i class="el-icon-document" style="color:#67c23a;font-size:16px;" />
            <span class="file-name">{{ file.name }}</span>
            <span class="file-size">{{ formatFileSize(file.size) }}</span>
            <div class="file-ops">
              <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(file)">下载</el-button>
              <el-button v-if="canPreview(file)" type="text" size="mini" icon="el-icon-view" @click="previewFile(file)">查看</el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 补正材料区（对齐蓝湖 box_7）-->
      <div v-if="supplements.length > 0 || detail.suppStatus" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-warning-outline" style="color:#E6A23C;" /> 补正材料
          <el-tag
            v-if="detail.suppStatus && detail.suppStatus !== 'done'"
            size="mini"
            type="warning"
            style="margin-left:8px;"
          >{{ suppStatusText(detail.suppStatus) }}</el-tag>
          <el-tag v-else-if="detail.suppStatus === 'done'" size="mini" type="success" style="margin-left:8px;">已补正</el-tag>
        </div>
        <div v-if="supplements.length > 0" class="file-list">
          <div v-for="(file, idx) in supplements" :key="'sup_'+idx" class="file-item">
            <i class="el-icon-document" style="color:#E6A23C;font-size:16px;" />
            <span class="file-name">{{ file.name }}</span>
            <span class="file-size">{{ formatFileSize(file.size) }}</span>
            <span v-if="file.uploadAt" class="file-time">补正提交时间：{{ file.uploadAt }}</span>
            <div class="file-ops">
              <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(file)">下载</el-button>
              <el-button v-if="canPreview(file)" type="text" size="mini" icon="el-icon-view" @click="previewFile(file)">查看</el-button>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无补正材料" :image-size="60" />
      </div>

      <!-- OA文书（对齐蓝湖 box_8）-->
      <div v-if="oaDocs.length > 0" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-office-building" style="color:#8E44AD;" /> OA文书
        </div>
        <div class="file-list">
          <div v-for="(doc, idx) in oaDocs" :key="'oa_'+idx" class="file-item">
            <i class="el-icon-tickets" style="color:#8E44AD;font-size:16px;" />
            <span class="file-name">{{ doc.name }}</span>
            <span v-if="doc.uploadAt" class="file-meta">上传时间 {{ doc.uploadAt }}</span>
            <span v-if="doc.uploader" class="file-meta">上传人 {{ doc.uploader }}</span>
            <span class="file-size">{{ formatFileSize(doc.size) }}</span>
            <div class="file-ops">
              <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(doc)">下载</el-button>
              <el-button v-if="canPreview(doc)" type="text" size="mini" icon="el-icon-view" @click="previewFile(doc)">查看</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部操作栏（对齐蓝湖 box_9：提交 + 返回）-->
    <div class="footer-bar">
      <el-button size="medium" icon="el-icon-back" @click="goBack">返&nbsp;回</el-button>
      <div>
        <el-button
          v-hasPermi="['xxgk:apply:edit']"
          :disabled="!canEdit"
          type="warning"
          size="medium"
          icon="el-icon-edit"
          @click="handleEdit"
        >去修改</el-button>
        <el-button
          v-show="canRevoke"
          v-hasPermi="['xxgk:apply:revoke']"
          type="warning"
          size="medium"
          icon="el-icon-close"
          @click="handleRevoke"
        >撤销</el-button>
        <el-button
          v-hasPermi="['xxgk:apply:edit']"
          :disabled="!canSupplement"
          type="warning"
          size="medium"
          icon="el-icon-upload2"
          @click="handleSupplement"
        >去补正</el-button>
        <el-button
          v-show="canDelete"
          v-hasPermi="['xxgk:apply:remove']"
          size="medium"
          icon="el-icon-delete"
          style="border-color:#f56c6c;color:#f56c6c"
          @click="handleDelete"
        >删除</el-button>
        <el-button
          type="primary"
          size="medium"
          icon="el-icon-printer"
          plain
          @click="handlePrint"
        >打印</el-button>
      </div>
    </div>

    <!-- 补正材料上传对话框 -->
    <el-dialog
      :visible.sync="supplementDialog.visible"
      title="上传补正材料"
      width="600px"
      append-to-body
      :close-on-click-modal="false"
    >
      <div class="supplement-dialog-body">
        <div class="supplement-tip">
          <i class="el-icon-info" style="color:#026dc6;margin-right:6px;" />
          申请编号：<b>{{ detail.applyNo || '-' }}</b>，请上传需要补正的材料，支持 doc/docx/pdf/jpg/png 等格式，单个文件不超过 10MB
        </div>
        <el-upload
          ref="suppUpload"
          action="#"
          :auto-upload="false"
          :file-list="supplementDialog.fileList"
          :on-change="handleSuppUploadChange"
          :on-remove="handleSuppUploadRemove"
          multiple
        >
          <el-button size="small" type="primary" icon="el-icon-upload2">选择补正文件</el-button>
          <div slot="tip" class="el-upload__tip">已选择 {{ supplementDialog.fileList.length }} 个文件</div>
        </el-upload>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button size="medium" @click="handleSupplementCancel">取 消</el-button>
        <el-button
          size="medium"
          type="primary"
          :loading="supplementDialog.submitting"
          :disabled="supplementDialog.fileList.length === 0"
          @click="handleSupplementSubmit"
        >确认提交</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getApply, revokeApply, delApply } from '@/api/xxgk/apply'

export default {
  name: 'ApplyDetail',
  dicts: ['apply_status', 'applicant_type', 'apply_source', 'apply_info_format', 'apply_usage', 'answer_category'],
  data() {
    return {
      loading: false,
      supplementDialog: {
        visible: false,
        submitting: false,
        fileList: []
      },
      detail: {
        id: null,
        applyNo: '',
        applicantType: 'NATURAL',
        status: 'IN_PROGRESS',
        // 个人用户字段
        natureName: '',
        natureOrgName: '',
        idCardType: 'ID_CARD',
        idCardNumber: '',
        idCardNumberMask: '',
        idCardPhotoFront: '',
        idCardPhotoBack: '',
        // 企业用户字段
        entName: '',
        creditCode: '',
        entLegalPerson: '',
        legalPerson: '',
        contactName: '',
        entLicensePhoto: '',
        // 公共字段
        phone: '',
        phoneMask: '',
        fax: '',
        address: '',
        postalCode: '',
        email: '',
        emailMask: '',
        // 申请信息
        applyContent: '',
        applyUsage: '',
        applyPurpose: '',
        applyInfoFormat: '',
        suppStatus: '',
        applyAt: '',
        acceptAt: ''
      },
      attachments: [],
      supplements: [],
      oaDocs: []
    }
  },
  computed: {
    // === 按钮可点击状态（依据 /doc/输入-操作与状态变更.md 外网状态部分）===
    // 去修改：草稿/需修改状态时可修改（草稿→提交；需修改→修改后再次提交→已提交）
    canEdit() {
      return ['DRAFT', 'NEED_MODIFY'].includes(this.detail.status)
    },
    // 撤销：已提交状态下可撤销（外网用户可撤销自己已提交的申请）
    canRevoke() {
      return this.detail.status === 'SUBMITTED'
    },
    // 删除：草稿/已撤销/需修改 状态可删除（外网用户可删除未进入办理的申请）
    canDelete() {
      return ['DRAFT', 'REVOKED', 'NEED_MODIFY'].includes(this.detail.status)
    },
    // 去补正：需补正状态时可上传补正材料（需补正→上传补正材料→办理中）
    canSupplement() {
      return this.detail.status === 'NEED_SUPPLEMENT' || this.detail.suppStatus === 'pending'
    }
  },
  created() {
    this.loadDetail()
  },
  methods: {
    async loadDetail() {
      const id = (this.$route && (this.$route.params.id || this.$route.query.id)) || 1
      this.loading = true
      try {
        try {
          const res = await getApply(id)
          if (res && res.data) {
            this.detail = Object.assign(this.detail, res.data)
            if (res.data.attachments) this.attachments = res.data.attachments
            if (res.data.supplements) this.supplements = res.data.supplements
            if (res.data.oaDocs) this.oaDocs = res.data.oaDocs
          } else {
            this.mockData(id)
          }
        } catch (e) {
          console.warn('[apply/detail] 接口调用失败，使用Mock数据：', e)
          this.mockData(id)
        }
      } finally {
        this.loading = false
      }
    },
    // === Mock 数据 ===
    mockData(id) {
      const d = this.detail
      d.id = id
      d.applyNo = 'ZXSQ-20260618-JSUSH'
      d.status = 'NEED_SUPPLEMENT'
      d.applicantType = 'NATURAL'
      d.natureName = '赵佳佳'
      d.natureOrgName = '北京市某某技术发展有限公司'
      d.idCardType = 'ID_CARD'
      d.idCardNumber = '110227196902192289'
      d.idCardNumberMask = '110227********2289'
      d.idCardPhotoFront = '/static/upload/id_front.jpg'
      d.idCardPhotoBack = '/static/upload/id_back.jpg'
      d.phone = '13677266252'
      d.phoneMask = '136****6252'
      d.fax = '010-87788872'
      d.address = '北京市西城区某街道101号楼1992室'
      d.postalCode = '100000'
      d.email = 'zhaojiajiazf@163.com'
      d.emailMask = 'z*******@163.com'
      d.applyContent = '本人依据《中华人民共和国政府信息公开条例》，申请公开 XX 区 XX 街道 XX 地块房屋拆除清运相关政府信息，具体包含该片区建筑垃圾清运单位备案材料、渣土处置收费标准、合规外运车辆资质清单、小区建筑垃圾处置管理规定及对应收费票据开具管理文件，用于本人房屋装修拆除费用核对与维权使用，恳请以电子版形式予以提供。'
      d.applyUsage = 'PRODUCTION'
      d.applyPurpose = '1. 辖区住宅装修垃圾外运合规清运企业名录及备案材料；2. 建筑垃圾运输消纳统一收费指导标准；3. 渣土清运费用发票开具相关管理规定；4. 小区物业指定清运车队监管办法。本人房屋拆除清运存在无法开具正规发票、收费价格存疑问题，申请获取上述资料用于费用核验、维权举证，优先通过电子邮箱发送电子文件。'
      d.applyInfoFormat = 'PAPER'
      d.suppStatus = 'pending'
      d.applyAt = '2026-06-18 10:05:00'
      d.acceptAt = '2026-06-20 09:30:00'
      this.attachments = [
        { name: '公开信息示意文件名称.doc', size: 103 * 1024, url: '#', type: 'doc' }
      ]
      this.supplements = [
        { name: '补正材料示意文件名称.doc', size: 103 * 1024, uploadAt: '2026-06-25 16:20:00', url: '#', type: 'doc' }
      ]
      this.oaDocs = [
        { name: 'OA文书示意文件名称.doc', size: 103 * 1024, uploadAt: '2026-07-01 14:00:00', uploader: '李四', url: '#', type: 'doc' }
      ]
    },
    // === 工具方法 ===
    getStatusTagType(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item && item.raw && item.raw.listClass ? item.raw.listClass : 'info'
    },
    getDictLabel(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item ? item.label : value
    },
    getIdCardTypeText(d) {
      if (d.applicantType !== 'NATURAL') return '统一社会信用代码'
      const types = { 'ID_CARD': '身份证', 'MILITARY': '军官证', 'PASSPORT': '护照', 'HK_MACAO': '港澳通行证', 'TAIWAN': '台湾通行证', 'OTHER': '其他' }
      return types[d.idCardType] || '身份证'
    },
    suppStatusText(s) {
      return { pending: '等待补正', notifying: '通知中', submitted: '补正已提交', done: '已补正' }[s] || s
    },
    formatFileSize(bytes) {
      if (!bytes) return '-'
      if (bytes < 1024) return bytes + 'B'
      if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + 'KB'
      return (bytes / 1024 / 1024).toFixed(2) + 'MB'
    },
    goBack() {
      if (this.$route && this.$route.query && this.$route.query.back) {
        this.$router.push(this.$route.query.back)
      } else if (window.history.length > 1) {
        this.$router.back()
      } else {
        this.$router.push('/xxgk/apply')
      }
    },
    handleEdit() {
      const type = this.detail.applicantType === 'NATURAL' ? 'nature' : 'ent'
      this.$router.push({
        path: '/xxgk/apply/' + type + '/edit',
        query: { id: this.detail.id, back: this.$route.fullPath }
      })
    },
    handleRevoke() {
      this.$modal.confirm(
        `是否确认撤销申请编号为 "${this.detail.applyNo}" 的申请？撤销后将变更为已撤销状态，如有需要请重新发起。`,
        '撤销确认'
      ).then(() => {
        return revokeApply(this.detail.id, { reason: '用户主动撤销' })
      }).then(() => {
        this.$modal.msgSuccess('撤销成功')
        // 状态更新为 REVOKED 后，重新拉详情，避免局部刷新遗漏
        this.loadDetail()
      }).catch(() => {})
    },
    // 去补正：打开补正材料上传对话框
    handleSupplement() {
      this.supplementDialog.fileList = []
      this.supplementDialog.visible = true
    },
    // 对话框：选择/移除补正文件
    handleSuppUploadChange(file, fileList) {
      this.supplementDialog.fileList = fileList
    },
    handleSuppUploadRemove(file, fileList) {
      this.supplementDialog.fileList = fileList
    },
    handleSupplementCancel() {
      this.supplementDialog.visible = false
      this.supplementDialog.fileList = []
    },
    // 对话框：确认提交补正材料
    handleSupplementSubmit() {
      if (this.supplementDialog.fileList.length === 0) {
        this.$message.warning('请至少选择一个补正文件')
        return
      }
      this.supplementDialog.submitting = true
      setTimeout(() => {
        this.$modal.msgSuccess('补正材料提交成功，申请编号：' + this.detail.applyNo)
        // 把新文件追加到 supplements 展示列表
        const now = this.$moment ? this.$moment(new Date()).format('YYYY-MM-DD HH:mm:ss') : new Date().toLocaleString()
        const added = this.supplementDialog.fileList.map(f => ({
          name: f.name,
          size: f.size,
          uploadAt: now,
          url: f.url || '#'
        }))
        this.supplements = this.supplements.concat(added)
        if (!this.detail.suppStatus || this.detail.suppStatus === 'pending') {
          this.detail.suppStatus = 'submitted'
        }
        this.supplementDialog.visible = false
        this.supplementDialog.fileList = []
        this.supplementDialog.submitting = false
      }, 500)
    },
    handleDelete() {
      this.$modal.confirm(
        `是否确认删除申请编号为 "${this.detail.applyNo}" 的申请？删除后无法恢复，确定继续？`,
        '删除确认'
      ).then(() => {
        return delApply(this.detail.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        // 删除后返回列表页
        this.$router.push('/xxgk/apply')
      }).catch(() => {})
    },
    previewFile(f) { this.$message.info('查看文件：' + (f.name || '')) },
    downloadFile(f) { this.$message.success('开始下载 ' + (f.name || '')) },
    previewImage(src) { this.$message.info('图片预览：' + src) },
    // 获取文件扩展名
    getFileExt(f) {
      const name = ((f && (f.fileName || f.name)) || "").toLowerCase()
      const m = name.match(/\.([a-z0-9]+)$/)
      return m ? m[1] : ""
    },
    // 是否可预览：仅图片和 PDF 支持在线查看
    canPreview(f) {
      const ext = this.getFileExt(f).toLowerCase()
      return ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp', 'svg', 'pdf'].includes(ext)
    },
    handlePrint() { window.print() }
  }
}
</script>

<style scoped lang="scss">
.apply-detail-page {
  padding: 12px 16px 96px 16px;
  background: #f1f2f2;
  min-height: 100vh;
}

/* 页头面包屑 */
.page-header {
  margin-bottom: 12px;
  padding: 10px 14px;
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
}

/* 顶部状态栏 */
.status-card {
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  padding: 14px 20px;
  margin-bottom: 12px;
  box-shadow: 0 1px 4px rgba(7, 79, 160, 0.06);
}
.status-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}
.status-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}
.status-badge {
  font-size: 14px;
  padding: 0 14px;
  height: 30px;
  line-height: 28px;
  border-radius: 3px;
}
.apply-no {
  font-size: 18px;
  font-weight: 700;
  color: #1f2d3d;
  letter-spacing: 0.5px;
  margin-left: 10px;
}
.status-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 主内容卡片 */
.content-card {
  background: #fff;
  border-radius: 2px;
  padding: 20px 24px 8px;
  border: 1px solid #e8e8e8;
  box-shadow: 0 1px 4px rgba(7, 79, 160, 0.06);
}

/* 分区块 */
.panel-block {
  margin-bottom: 24px;
}
.panel-title {
  font-size: 15px;
  font-weight: 700;
  color: #1f2d3d;
  padding-left: 10px;
  border-left: 3px solid #026dc6;
  margin-bottom: 14px;
  display: flex;
  align-items: center;
  line-height: 16px;
}
.panel-title i {
  margin-right: 6px;
}

/* 描述列表样式 */
.info-descriptions >>> .el-descriptions__label {
  width: 140px;
  background: #f5f7fa;
  color: #606266;
  font-weight: 500;
}
.info-descriptions >>> .el-descriptions__body .el-descriptions__table .el-descriptions__cell {
  padding: 10px 12px;
}
.long-text {
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-all;
}

/* 补正上传对话框 */
.supplement-dialog-body {
  padding: 8px 4px;
}
.supplement-tip {
  padding: 10px 14px;
  background: #f0f7ff;
  border: 1px solid #c6e2ff;
  border-radius: 4px;
  margin-bottom: 16px;
  font-size: 13px;
  color: #303133;
  line-height: 1.6;
}

/* 文件列表 */
.file-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.file-item {
  display: flex;
  align-items: center;
  padding: 10px 14px;
  background: #fafbfc;
  border: 1px solid #ebeef5;
  border-radius: 2px;
  transition: all 0.2s;
}
.file-item:hover {
  border-color: #c6e2ff;
  background: #f0f7ff;
}
.file-name {
  margin-left: 10px;
  font-size: 13px;
  color: #303133;
  font-weight: 500;
}
.file-size, .file-time, .file-meta {
  margin-left: 20px;
  font-size: 12px;
  color: #909399;
}
.file-ops {
  margin-left: auto;
}

/* 底部操作栏 */
.footer-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 100;
  background: #fff;
  border-top: 1px solid #ebeef5;
  padding: 12px 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.06);
}
.footer-bar .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
  border-radius: 5px;
}
.footer-bar .el-button--default {
  border: 1px solid #026dc6;
  color: #026dc6;
  border-radius: 5px;
}

@media print {
  .footer-bar { display: none !important; }
  .apply-detail-page { background: #fff; padding: 0; }
}
</style>
