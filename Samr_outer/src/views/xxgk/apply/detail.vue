<template>
  <div class="apply-detail-page">
    <!-- 页头面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/apply' }">申请办理</el-breadcrumb-item>
        <el-breadcrumb-item>申请详情</el-breadcrumb-item>
      </el-breadcrumb>
      <div class="page-header-right">
        <el-button icon="el-icon-back" @click="goBack">返 回</el-button>
      </div>
    </div>

    <!-- 顶部状态栏-->
    <div class="status-card">
      <!-- 第一行：当前状态 + 申请编号 + 提交日期 + 受理日期（如果有） + 驳回理由（如果有）-->
      <div class="status-row status-row-first">
        <div class="status-left">
          <el-tag :type="getStatusTagType(dict.type.outer_status, detail.outerStatus)" effect="light" size="small" class="status-badge">
            {{ getDictLabel(dict.type.outer_status, detail.outerStatus) }}
          </el-tag>
          <span class="status-info-item">
            <i class="el-icon-document-copy" />
            <span class="status-info-label">申请编号：</span>
            <b>{{ detail.userApplyNo || detail.applyNo || '-' }}</b>
          </span>
          <span v-if="detail.applyAt" class="status-info-item">
            <i class="el-icon-time" />
            <span class="status-info-label">提交日期：</span>
            {{ parseDateTime(detail.applyAt) }}
          </span>
          <!--                 暂时隐藏受理时间-->
          <span v-if="false && detail.acceptAt" class="status-info-item">
            <i class="el-icon-circle-check" />
            <span class="status-info-label">受理日期：</span>
            {{ parseDate(detail.acceptAt) }}
          </span>
        </div>
        <div class="status-right">
          <!-- 草稿/需修改 → 去修改 -->
          <el-button
            v-hasPermi="['xxgk:apply:edit']"
            :disabled="detail.canEdit !== 1"
            type="primary"
            plain
            size="small"
            icon="el-icon-edit"
            @click="handleEdit"
          >去修改</el-button>
          <!-- 已提交 → 撤销 -->
          <el-button
            v-show="detail.canRevoke === 1"
            v-hasPermi="['xxgk:apply:revoke']"
            type="primary"
            plain
            size="small"
            icon="el-icon-close"
            @click="handleRevoke"
          >撤 销</el-button>
          <!-- 需补正 → 去补正 -->
          <el-button
            v-hasPermi="['xxgk:apply:edit']"
            :disabled="detail.canUploadSupp !== 1"
            type="primary"
            plain
            size="small"
            icon="el-icon-upload2"
            @click="handleSupplement"
          >去补正</el-button>
          <!-- 草稿/已撤销/需修改 → 删除 -->
          <el-button
            v-show="detail.canDelete === 1"
            v-hasPermi="['xxgk:apply:remove']"
            type="danger"
            plain
            size="small"
            style="color:#f56c6c"
            icon="el-icon-delete"
            @click="handleDelete"
          >删 除</el-button>
        </div>
      </div>
      <!-- 第二行：形式审查驳回理由（仅有值时显示，取申请单 FORM_VIEW_REMARK 字段）-->
      <div v-if="detail.formViewRemark" class="status-row status-row-reject">
        <div class="reject-reason">
          <i class="el-icon-warning" style="color:#E6A23C;margin-right:6px;" />
          <span class="status-info-label">形式审查驳回理由：</span>
          <span class="reject-reason-text">{{ detail.formViewRemark }}</span>
        </div>
      </div>
    </div>

    <!-- 主内容卡片 -->
    <div class="content-card">
      <!-- 申请人信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-user-solid" style="color:#409EFF;" /> 申请人信息
          <el-tag size="mini" style="margin-left:8px;display:none;" :type="isApplicantNature(detail.applicantType) ? 'primary' : 'success'">
            {{ getDictLabel(dict.type.applicant_type, detail.applicantType) }}
          </el-tag>
        </div>
        <el-descriptions :column="3" border size="small" class="info-descriptions">
          <!-- 个人用户字段 -->
          <template v-if="isApplicantNature(detail.applicantType)">
            <el-descriptions-item label="姓名">
              {{ detail.natureName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="工作单位">
              {{ detail.natureOrgName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="联系电话">
              {{ detail.contactPhoneMask || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="证件名称">
              {{ getDictLabel(dict.type.id_card_type, detail.natureIdcardType) }}
            </el-descriptions-item>
            <el-descriptions-item label="证件号码">
              {{ detail.idCardNoMask || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="证件照片">
              <span style="color:#606266;">正面：</span>
              <el-link v-if="detail.natureIdcardFront" type="primary" icon="el-icon-view" @click="previewImage(detail.natureIdcardFront)">查看</el-link>
              <span v-else style="color:#c0c4cc;">未上传</span>
              <span style="margin:0 6px;color:#dcdfe6;">|</span>
              <span style="color:#606266;">反面：</span>
              <el-link v-if="detail.natureIdcardBack" type="primary" icon="el-icon-view" @click="previewImage(detail.natureIdcardBack)">查看</el-link>
              <span v-else style="color:#c0c4cc;">未上传</span>
            </el-descriptions-item>
          </template>

          <!-- 企业用户字段 -->
          <template v-else>
            <el-descriptions-item label="名称">
              {{ detail.entName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="统一社会信用代码">
              {{ detail.entCreditCode || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="法人代表">
              {{ detail.entLegalPerson || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="联系人姓名">
              {{ detail.entContactName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="联系电话">
              {{ detail.contactPhoneMask || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="营业执照扫描件或照片">
              <el-link v-if="detail.entLicensePhoto" type="primary" icon="el-icon-view" @click="previewImage(detail.entLicensePhoto)">查看</el-link>
              <span v-else style="color:#c0c4cc;">未上传</span>
            </el-descriptions-item>
          </template>

          <!-- 公共字段 -->
          <el-descriptions-item label="联系人电子邮箱">
            <i class="el-icon-message" style="margin-right:4px;color:#67c23a;" />
            {{ detail.emailMask || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="通信地址和邮编">
            {{ detail.mailAddressMask || '-' }}
            <span v-if="detail.contactZip" style="margin-left:20px;">邮政编码：{{ detail.contactZip }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="传真">
            {{ detail.contactFax || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 申请信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-edit-outline" style="color:#E6A23C;" /> 申请信息
        </div>
        <el-descriptions :column="2" border size="small" class="info-descriptions">
          <el-descriptions-item label="所需信息的用途">
            <el-tag size="small">{{ getDictLabel(dict.type.apply_usage, detail.applyUsage) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="获取信息的方式">
            <i class="el-icon-postcard" style="margin-right:4px;color:#409EFF;" />
            {{ getDictLabel(dict.type.apply_info_format, detail.applyInfoFormat) }}
          </el-descriptions-item>
          <el-descriptions-item :span="2"  label="具体用途">
            <div class="long-text">{{ detail.applyPurpose || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item :span="2"  label="所需信息内容描述">
            <div class="long-text">{{ detail.applyContent || '暂无内容' }}</div>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 附件区-->
      <div v-if="attachments.length > 0" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-folder-opened" style="color:#F56C6C;" /> 附件
        </div>
        <div class="file-list">
          <div v-for="(file, idx) in attachments" :key="'att_'+idx" class="file-item">
            <dict-tag :options="dict.type.attach_type" size="small"  effect="light" :value="file.attachType" />
            <span class="file-name">{{ file.name }}</span>
            <span class="file-size">{{ formatFileSize(file.size) }}</span>
            <span v-if="file.createTime" class="file-time">{{ file.createTime }}</span>
            <div class="file-ops">
              <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(file)">下载</el-button>
              <el-button v-if="canPreview(file)" type="text" size="mini" icon="el-icon-view" @click="previewFile(file)">查看</el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 补正材料区-->
      <div v-if="supplements.length > 0 || detail.suppStatus" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-warning-outline" style="color:#E6A23C;" /> 补正材料
          <dict-tag :options="dict.type.supp_status" :value="detail.suppStatus" />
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
          <i class="el-icon-office-building" style="color:#8E44AD;" /> 相关文书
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

      <!-- 相关文书：DISPLAY_FLG=1 的对外公示文书（答复书、补正通知书、延期告知书） -->
      <div v-if="replyDocs.length > 0" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-document-checked" style="color:#67C23A;" /> 相关文书
        </div>
        <div class="file-list">
          <div v-for="(doc, idx) in replyDocs" :key="'reply_'+idx" class="file-item">
            <dict-tag :options="dict.type.oa_doc_type" :value="doc.attachType" />
            <i class="el-icon-document-checked" style="color:#67C23A;font-size:16px;" />
            <span class="file-name">{{ doc.fileName || doc.name }}</span>
            <span class="file-size">{{ formatFileSize(doc.fileSize || doc.size) }}</span>
            <span v-if="doc.createTime" class="file-meta">上传时间 {{ doc.createTime }}</span>
            <div class="file-ops">
              <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(doc)">下载</el-button>
              <el-button v-if="canPreview(doc)" type="text" size="mini" icon="el-icon-view" @click="previewFile(doc)">查看</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部操作栏 -->
    <div class="footer-bar">
      <el-button size="medium" icon="el-icon-back" @click="goBack">返 回</el-button>
      <div>
        <el-button
          v-hasPermi="['xxgk:apply:edit']"
          :disabled="detail.canEdit !== 1"
          type="primary"
          plain
          size="medium"
          icon="el-icon-edit"
          @click="handleEdit"
        >去修改</el-button>
        <el-button
          v-show="detail.canRevoke === 1"
          v-hasPermi="['xxgk:apply:revoke']"
          type="primary"
          plain
          size="medium"
          icon="el-icon-close"
          @click="handleRevoke"
        >撤 销</el-button>
        <el-button
          v-hasPermi="['xxgk:apply:edit']"
          :disabled="detail.canUploadSupp !== 1"
          type="primary"
          plain
          size="medium"
          icon="el-icon-upload2"
          @click="handleSupplement"
        >去补正</el-button>
        <el-button
          v-show="detail.canDelete === 1"
          v-hasPermi="['xxgk:apply:remove']"
          type="danger"
          plain
          size="medium"
          icon="el-icon-delete"
          @click="handleDelete"
        >删 除</el-button>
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
          申请编号：<b>{{ detail.userApplyNo || detail.applyNo || '-' }}</b>，请上传需要补正的材料，支持 doc/docx/pdf/jpg/png 等格式，单个文件不超过 10MB
        </div>
        <xxgk-file-upload
          ref="suppUpload"
          v-model="supplementDialog.fileList"
          temp-mode
          :limit="5"
          :file-size="10"
          attach-type="SUPPLEMENT_MAT"
        />
        <div class="el-upload__tip" v-if="supplementDialog.fileList.length > 0">已上传 {{ supplementDialog.fileList.length }} 个文件</div>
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
    <!-- 文件预览弹窗 -->
    <file-preview
      :visible.sync="filePreview.visible"
      :file-id="filePreview.fileId"
      :file-name="filePreview.fileName"
      :file-type="filePreview.fileType"
    />
  </div>
</template>

<script>
import { getMyApplyDetail, revokeApply, delApply, getReplyDocs, getApplyAttachs, uploadSuppMaterial } from '@/api/xxgk/apply'
import { downloadAttach, previewAttach } from '@/api/xxgk/attach'
import { saveAs } from 'file-saver'
import FilePreview from '@/components/FilePreview'
import XxgkFileUpload from '@/components/XxgkFileUpload'
import request from '@/utils/request'

export default {
  name: 'ApplyDetail',
  components: { FilePreview, XxgkFileUpload },
  dicts: ['apply_status', 'outer_status', 'applicant_type', 'id_card_type', 'apply_usage', 'apply_info_format', 'attach_type', 'supp_status', 'oa_doc_type'],
  data() {
    return {
      loading: false,
      // 文件预览弹窗状态
      filePreview: {
        visible: false,
        fileId: null,
        fileName: '',
        fileType: ''
      },
      // 答复文书列表（display_flg=1 的附件）
      replyDocs: [],
      supplementDialog: {
        visible: false,
        submitting: false,
        fileList: []
      },
      detail: {
        id: null,
        applyNo: '',
        applicantType: 'NATURAL',
        applyStatus: '',
        // 顶部状态栏字段
        applyAt: null,           // 提交日期
        acceptAt: null,          // 受理日期（形式审查通过后写入）
        formViewRemark: '',      // 形式审查驳回备注（XXGK_APPLY.FORM_VIEW_REMARK）
        // 个人用户字段
        natureName: '',
        natureOrgName: '',
        natureIdcardType: '',
        idCardNoMask: '',
        natureIdcardFront: '',
        natureIdcardBack: '',
        // 企业用户字段
        entName: '',
        entCreditCode: '',
        entLegalPerson: '',
        entContactName: '',
        entLicensePhoto: '',
        // 公共字段
        contactPhoneMask: '',
        contactPhone: '',
        contactFax: '',
        mailAddressMask: '',
        contactZip: '',
        contactEmail: '',
        emailMask: '',
        contactAddress: '',
        // 申请信息
        applyContent: '',
        applyUsage: '',
        applyPurpose: '',
        applyInfoFormat: '',
        suppStatus: '',
        applyAt: '',
        acceptAt: '',
        // VO 派生字段（来自 V_XXGK_APPLY_USER 视图）
        outerStatus: '',
        canEdit: 0,
        canSubmit: 0,
        canDelete: 0,
        canUploadSupp: 0,
        canRevoke: 0
      },
      attachments: [],
      supplements: [],
      oaDocs: []
    }
  },
  created() {
    this.loadDetail()
  },
  methods: {
    async loadDetail() {
      const id = this.$route && (this.$route.params.id || this.$route.query.id)
      if (!id) {
        this.$modal.msgWarning('缺少申请ID参数')
        return
      }
      this.loading = true
      try {
        const res = await getMyApplyDetail(id)
        if (res && res.data) {
          this.detail = Object.assign(this.detail, res.data)
          if (res.data.oaDocs) this.oaDocs = res.data.oaDocs
          // 拉取附件列表并按 attachType 分类到附件区/补正区
          if (this.detail.applyNo) {
            await this.loadApplyAttachs(this.detail.applyNo)
          }
          // 加载答复/延期/补正等对外公示文书（DISPLAY_FLG=1 由后端过滤）
          // 注：不能限制 applyStatus==='ANSWERED'，否则 PROCESSING 阶段的延期告知书/补正通知书外网不可见
          if (this.detail.applyNo) {
            this.loadReplyDocs(this.detail.applyNo)
          }
        }
      } catch (e) {
        this.$modal.msgError('加载申请详情失败')
      } finally {
        this.loading = false
      }
    },
    // 加载申请单附件列表，按 attachType 分类
    // APPLY_MAT → 附件区（证件照/营业执照单独区域展示）；SUPPLEMENT_MAT → 补正材料区
    async loadApplyAttachs(applyNo) {
      try {
        const res = await getApplyAttachs(applyNo)
        if (res && res.data && Array.isArray(res.data)) {
          const atts = []
          const supps = []
          for (const a of res.data) {
            const t = a.attachType || a.attach_type
            // 字段映射：后端返回 fileName/fileSize/createTime，模板用 name/size/createTime
            const item = {
              ...a,
              id: a.id || a.attachId,
              name: a.fileName || a.name,
              size: a.fileSize || a.size,
              attachType: t
            }
            if (t === 'SUPPLEMENT_MAT') {
              supps.push(item)
            } else if (t === 'APPLY_MAT') {
              atts.push(item)
            }
          }
          this.attachments = atts
          this.supplements = supps
        }
      } catch (e) {
        console.error('[loadApplyAttachs] 加载附件列表失败：', e)
      }
    },
    // === 工具方法 ===
    // 加载答复文书及通知书（display_flg=1 的附件，前端展示答复书、补正通知书、延期告知书）
    async loadReplyDocs(applyNo) {
      try {
        const res = await getReplyDocs(applyNo)
        if (res && res.data) {
          this.replyDocs = res.data.filter(d => d.attachType === 'ANSWER_DOC' || d.attachType === 'SUPPLEMENT_DOC' || d.attachType === 'EXTEND_DOC')
        }
      } catch (e) {
        console.error('[loadReplyDocs] 加载答复文书失败：', e)
      }
    },
    getStatusTagType(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item && item.raw && item.raw.listClass ? item.raw.listClass : 'info'
    },
    getDictLabel(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item ? item.label : value
    },
    parseDateTime(dt) {
      if (!dt) return '-'
      // 兼容字符串、时间戳、Date 对象
      let d
      if (typeof dt === 'string') {
        d = new Date(dt.replace(/-/g, '/'))
      } else if (typeof dt === 'number') {
        d = new Date(dt)
      } else {
        d = new Date(dt)
      }
      if (isNaN(d.getTime())) return '-'
      const pad = (n) => (n < 10 ? '0' + n : '' + n)
      return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) +
        ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes())
    },
    // 仅显示日期（受理日/办结日等不带时分秒的场景）
    parseDate(dt) {
      if (!dt) return '-'
      let d
      if (typeof dt === 'string') {
        d = new Date(dt.replace(/-/g, '/'))
      } else if (typeof dt === 'number') {
        d = new Date(dt)
      } else {
        d = new Date(dt)
      }
      if (isNaN(d.getTime())) return '-'
      const pad = (n) => (n < 10 ? '0' + n : '' + n)
      return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
    },
    isApplicantNature(t) {
      return t === 'NATURAL'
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
      const type = this.isApplicantNature(this.detail.applicantType) ? 'nature' : 'ent'
      this.$router.push({
        path: '/xxgk/apply/' + type + '/edit',
        query: { id: this.detail.id, back: this.$route.fullPath }
      })
    },
    handleRevoke() {
      // ★ 展示用编号优先用户年月编号，接口一律用 id
      const displayNo = this.detail.userApplyNo || this.detail.applyNo
      const applyStatus = this.detail.applyStatus
      const outerStatus = this.detail.outerStatus

      // 场景1：受理前撤销（SUBMITTED）→ 回退草稿，可重新编辑
      if (applyStatus === 'SUBMITTED') {
        this.$modal.confirm(
          `是否确认撤销申请编号为 "${displayNo}" 的申请？\n撤销后将回退为草稿状态，您可重新编辑或重新提交。`,
          '撤销确认'
        ).then(() => {
          return revokeApply(this.detail.id, { reason: '用户主动撤销' })
        }).then(() => {
          this.$modal.msgSuccess('撤销成功，申请已回退为草稿')
          this.loadDetail()
        }).catch(() => {})
        return
      }

      // 场景2：受理后 + 协商撤销中（NEGO_REVOKE）→ 确认撤销终态
      // 后台自动遍历所有 NEGO_REVOKE 办理单逐个撤销，办理单对用户透明
      if (outerStatus === 'NEGO_REVOKE') {
        this.$modal.confirm(
          `办件员已发起协商撤销，是否确认撤销申请编号为 "${displayNo}" 的申请？\n` +
          `确认后申请将变更为"已撤销"状态，不可恢复。`,
          '协商撤销确认'
        ).then(() => {
          return revokeApply(this.detail.id, { reason: '用户确认撤销' })
        }).then(() => {
          this.$modal.msgSuccess('撤销成功')
          this.loadDetail()
        }).catch(() => {})
        return
      }

      // 场景3：受理后 + 未协商 → 提示联系办件员
      this.$modal.msgWarning('办件员尚未发起协商撤销，暂不可自行撤销。请联系办件员')
    },
    // 去补正：打开补正材料上传对话框
    handleSupplement() {
      this.supplementDialog.fileList = []
      // ★ 清空组件 removedAttachIds，防止上次打开删除过的文件残留到本次提交（串场）
      this.$nextTick(() => {
        const ref = this.$refs.suppUpload
        if (ref && ref.clearRemoved) ref.clearRemoved()
      })
      this.supplementDialog.visible = true
    },
    handleSupplementCancel() {
      this.supplementDialog.visible = false
      this.supplementDialog.fileList = []
      const ref = this.$refs.suppUpload
      if (ref && ref.clearRemoved) ref.clearRemoved()
    },
    // 对话框：确认提交补正材料
    // 文件已在 XxgkFileUpload 上传成功后立即写入 XXGK_ATTACH（attachType=SUPPLEMENT_MAT）
    // ★ 新流程（uploadTemp + 状态机 processOaAttachments 转正）：
    //   1. 组件 temp-mode 自动调 uploadTemp → 写 XXGK_ATTACH(APPLY_NO=null) → 返回真实 attachId
    //   2. 组件 fileList[i].attachId = res.attachId
    //   3. 本方法从组件 ref 拿 validAttachIds（当前保留的）+ deletedAttachIds（已删除的）
    //   4. 组装成 body 调接口，状态机 Rule 内部 processOaAttachments 自动转正 + 软删
    async handleSupplementSubmit() {
      if (this.supplementDialog.fileList.length === 0) {
        this.$message.warning('请至少上传一个补正文件')
        return
      }

      // ★ 从组件 ref 拿附件 IDs（和内网 OA 文书上传一致）
      const uploadRef = this.$refs.suppUpload
      const validAttachIds = []
      for (const f of this.supplementDialog.fileList) {
        if (f && f.attachId) validAttachIds.push(f.attachId)
      }
      const deletedAttachIds = uploadRef ? (uploadRef.removedAttachIds || []) : []

      if (validAttachIds.length === 0) {
        this.$message.warning('文件上传未完成，请稍候')
        return
      }

      this.supplementDialog.submitting = true
      try {
        await uploadSuppMaterial(this.detail.applyNo, {
          validAttachIds:   validAttachIds,
          deletedAttachIds: deletedAttachIds,
          attachType:       'SUPPLEMENT_MAT',
          attachSource:     'APPLICANT'
        })
        // ★ 提交成功后清空组件 removedAttachIds（避免下次串场）
        if (uploadRef && uploadRef.clearRemoved) uploadRef.clearRemoved()
        this.$modal.msgSuccess('补正材料提交成功')
        this.supplementDialog.visible = false
        this.supplementDialog.fileList = []
        // 状态机更新后重新拉取详情与附件，确保展示最新状态
        this.loadDetail()
      } catch (e) {
        this.$modal.msgError('提交失败：' + (e.msg || e.message || ''))
      } finally {
        this.supplementDialog.submitting = false
      }
    },
    handleDelete() {
      const displayNo = this.detail.userApplyNo || this.detail.applyNo
      this.$modal.confirm(
        `是否确认删除申请编号为 "${displayNo}" 的申请？删除后无法恢复，确定继续？`,
        '删除确认'
      ).then(() => {
        return delApply(this.detail.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        // 删除后返回列表页
        this.$router.push('/xxgk/apply')
      }).catch(() => {})
    },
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
    // 文件预览：DOCX 用 FilePreview 组件，DOC/XLS/XLSX/PPT/PPTX 用 FilePreview(提示下载)，其他用 window.open
    previewFile(f) {
      if (!f || !f.id) {
        this.$modal.msgWarning('文件信息不完整，无法预览')
        return
      }
      const ext = this.getFileExt(f)
      const needDialog = ["doc", "docx", "xls", "xlsx", "ppt", "pptx"].includes(ext)
      if (needDialog) {
        this.filePreview = {
          visible: true,
          fileId: f.id,
          fileName: f.fileName || f.name || "",
          fileType: ext
        }
        return
      }
      this.previewByWindowOpen(f)
    },
    async previewByWindowOpen(f) {
      try {
        const res = await previewAttach(f.id)
        if (res.type && res.type.indexOf('application/json') !== -1) {
          const text = await res.text()
          const rspObj = JSON.parse(text)
          this.$modal.msgError(rspObj.msg || '文件预览失败')
          return
        }
        const blob = new Blob([res], { type: res.type })
        const url = window.URL.createObjectURL(blob)
        window.open(url, '_blank')
        setTimeout(() => window.URL.revokeObjectURL(url), 60000)
      } catch (e) {
        console.error('[previewFile] 预览失败：', e)
        this.$modal.msgError('文件预览失败')
      }
    },
    // 文件下载：通过 axios 携带 Token 获取文件流，用 file-saver 触发下载
    async downloadFile(f) {
      if (!f || !f.id) {
        this.$modal.msgWarning('文件信息不完整，无法下载')
        return
      }
      try {
        const res = await downloadAttach(f.id)
        // 后端返回错误时可能是 JSON
        if (res.type && res.type.indexOf('application/json') !== -1) {
          const text = await res.text()
          const rspObj = JSON.parse(text)
          this.$modal.msgError(rspObj.msg || '文件下载失败')
          return
        }
        const fileName = f.fileName || f.name || '下载文件'
        saveAs(new Blob([res]), fileName)
      } catch (e) {
        console.error('[downloadFile] 下载失败：', e)
        this.$modal.msgError('文件下载失败')
      }
    },
    previewImage(attachId) {
      if (!attachId) { this.$modal.msgWarning('证件照片未上传'); return }
      this.previewFile({ id: attachId, fileName: '证件照片.jpg' })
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
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  padding: 10px 14px;
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
}

.page-header-right {
  flex-shrink: 0;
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
.status-row-first {
  flex: 1;
}
.status-row-reject {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed #ebeef5;
}
.status-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 18px;
}
.status-badge {
  font-size: 14px;
  padding: 0 14px;
  height: 30px;
  line-height: 28px;
  border-radius: 3px;
}
.status-info-item {
  font-size: 14px;
  color: #5a6a7a;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.status-info-item i {
  color: #026dc6;
  font-size: 15px;
}
.status-info-item b {
  color: #1f2d3d;
  font-size: 15px;
}
.status-info-label {
  color: #909399;
}
.reject-reason {
  display: flex;
  align-items: flex-start;
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
  width: 100%;
}
.reject-reason-text {
  color: #E6A23C;
  flex: 1;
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
  padding: 24px 28px 8px;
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
.file-item >>> .dict-tag,
.file-item ::v-deep .dict-tag {
  margin-right: 10px;
}
.file-ops {
  margin-left: auto;
}

/* 底部操作栏 */
.footer-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 95px;
  z-index: 100;
  background: #fff;
  border-top: 1px solid #ebeef5;
  padding: 12px 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.06);
}

/* 顶部状态栏 + 底部操作栏按钮：对齐 index.vue 卡片按钮风格 */
.status-right .el-button--primary.is-plain,
.footer-bar .el-button--primary.is-plain {
  color: #0650a0 !important;
  border-color: #0650a0 !important;
  background-color: #FFFFFF !important;
}
.status-right .el-button--primary.is-plain:hover,
.footer-bar .el-button--primary.is-plain:hover {
  color: #fff !important;
  background-color: #0650a0 !important;
  border-color: #0650a0 !important;
}
/* 禁用态：灰色覆盖 */
.status-right .el-button--primary.is-plain.is-disabled,
.footer-bar .el-button--primary.is-plain.is-disabled {
  color: #c0c4cc !important;
  border-color: #dcdfe6 !important;
  background-color: #f5f7fa !important;
  cursor: not-allowed;
}
.status-right .el-button--danger.is-plain,
.footer-bar .el-button--danger.is-plain {
  color: #f56c6c !important;
  border-color: #f56c6c !important;
  background-color: #FFFFFF !important;
}
.status-right .el-button--danger.is-plain:hover,
.footer-bar .el-button--danger.is-plain:hover {
  color: #fff !important;
  background-color: #f56c6c !important;
  border-color: #f56c6c !important;
}
/* 删除按钮禁用态：灰色覆盖 */
.status-right .el-button--danger.is-plain.is-disabled,
.footer-bar .el-button--danger.is-plain.is-disabled {
  color: #c0c4cc !important;
  border-color: #dcdfe6 !important;
  background-color: #f5f7fa !important;
  cursor: not-allowed;
}


@media print {
  .footer-bar { display: none !important; }
  .apply-detail-page { background: #fff; padding: 0; }
}
</style>
