<template>
  <div class="apply-nature-add-page">
    <!-- 页头面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/apply' }">公开申请</el-breadcrumb-item>
        <el-breadcrumb-item>在线申请（个人用户）</el-breadcrumb-item>
      </el-breadcrumb>
      <div class="page-header-right">
        <el-button icon="el-icon-back" @click="goBack">返 回</el-button>
      </div>
    </div>

    <!-- 主内容卡片 -->
    <div class="content-card">
      <el-form ref="form" :model="form" :rules="rules" label-width="140px">
        <!-- 申请人基本信息 -->
        <div class="panel-block">
          <div class="panel-title">
            <i class="el-icon-user-solid" style="color:#409EFF;" /> 个人信息
            <el-button
              type="primary"
              size="mini"
              plain
              icon="el-icon-refresh"
              :loading="refreshing"
              style="margin-left:auto;display:none;"
              @click="handleRefreshUser"
            >刷新用户信息</el-button>
          </div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="姓名" prop="natureName">
                <el-input v-model="form.natureName" placeholder="请输入姓名" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="工作单位" prop="natureOrgName">
                <el-input v-model="form.natureOrgName" maxlength="100" show-word-limit placeholder="请输入工作单位（选填，最多100字）" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="证件名称" prop="natureIdcardType">
                <el-select v-model="form.natureIdcardType" placeholder="请选择证件类型" style="width: 100%" disabled>
                  <el-option
                    v-for="dict in dict.type.id_card_type"
                    :key="dict.value"
                    :label="dict.label"
                    :value="dict.value"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="证件号码" prop="idCardNoMask">
                <el-input v-model="form.idCardNoMask" placeholder="请输入证件号码" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系电话" prop="contactPhoneMask">
                <el-input v-model="form.contactPhoneMask" placeholder="请输入联系电话" readonly />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="传真" prop="contactFax">
                <el-input v-model="form.contactFax" maxlength="100" placeholder="请输入传真号码（选填，最多100字符）" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="证件照片（正面）" prop="natureIdcardFront">
                <xxgk-file-upload
                  ref="frontUpload"
                  v-model="frontPhotoList"
                  :temp-mode="true"
                  :limit="1"
                  :file-size="10"
                  :file-type="['jpg', 'jpeg', 'png']"
                  attach-type="ID_CARD"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="证件照片（反面）" prop="natureIdcardBack">
                <xxgk-file-upload
                  ref="backUpload"
                  v-model="backPhotoList"
                  :temp-mode="true"
                  :limit="1"
                  :file-size="10"
                  :file-type="['jpg', 'jpeg', 'png']"
                  attach-type="ID_CARD"
                />
              </el-form-item>
            </el-col>
            <el-col :span="16">
              <el-form-item label="通信地址" prop="contactAddress">
                <el-input v-model="form.contactAddress" maxlength="300" show-word-limit placeholder="请输入通信地址（最多300字）" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="邮政编码" prop="contactZip">
                <el-input v-model="form.contactZip" placeholder="请输入邮政编码" maxlength="6" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系人电子邮箱" prop="contactEmailMask">
                <el-input v-model="form.contactEmailMask" readonly />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 申请内容 -->
        <div class="panel-block">
          <div class="panel-title">
            <i class="el-icon-edit-outline" style="color:#E6A23C;" /> 申请内容
          </div>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="所需信息内容描述" prop="applyContent">
                <el-input
                  v-model="form.applyContent"
                  type="textarea"
                  :rows="4"
                  :maxlength="1000"
                  show-word-limit
                  placeholder="请详细描述所申请公开的政府信息内容（最多1000字）"
                />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="所需信息的用途" prop="applyUsage">
                <el-radio-group v-model="form.applyUsage">
                  <el-radio
                    v-for="dict in dict.type.apply_usage"
                    :key="dict.value"
                    :label="dict.value"
                  >{{ dict.label }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="具体用途" prop="applyPurpose">
                <el-input
                  v-model="form.applyPurpose"
                  type="textarea"
                  :rows="3"
                  :maxlength="500"
                  show-word-limit
                  placeholder="请输入具体用途说明（最多500字）"
                />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="获取信息的方式" prop="applyInfoFormat">
                <el-radio-group v-model="form.applyInfoFormat">
                  <el-radio
                    v-for="dict in dict.type.apply_info_format.filter(d => d.value !== 'EMAIL')"
                    :key="dict.value"
                    :label="dict.value"
                  >{{ dict.label }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 文件上传 -->
        <div class="panel-block">
          <div class="panel-title">
            <i class="el-icon-folder-opened" style="color:#F56C6C;" /> 文件上传
          </div>
          <el-form-item label="附件" prop="attachments">
            <xxgk-file-upload
              ref="attachUpload"
              v-model="attachmentList"
              :temp-mode="true"
              :limit="3"
              :file-size="10"
              :file-type="['doc', 'docx', 'pdf', 'jpg', 'jpeg', 'png']"
              attach-type="APPLY_MAT"
            />
          </el-form-item>
        </div>

        <!-- 提示 -->
        <div class="confirm-tip">
          <i class="el-icon-info" style="color:#026dc6;margin-right:6px;" />
          请确认信息无误后提交
        </div>
      </el-form>
    </div>

    <!-- 底部操作栏 -->
    <div class="footer-bar">
      <el-button size="medium" icon="el-icon-back" @click="goBack">返 回</el-button>
      <div>
        <el-button size="medium" icon="el-icon-document" :loading="saving" @click="handleSave">保 存</el-button>
        <el-button type="primary" size="medium" icon="el-icon-check" :loading="submitting" @click="handleSubmit">提 交</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { addApply } from '@/api/xxgk/apply'
import { getUserXxgkProfile } from '@/api/xxgk/user'
import XxgkFileUpload from '@/components/XxgkFileUpload'

export default {
  name: 'ApplyNatureAdd',
  components: { XxgkFileUpload },
  dicts: ['id_card_type', 'apply_usage', 'apply_info_format', 'apply_source', 'applicant_type'],
  data() {
    return {
      submitting: false,
      saving: false,
      refreshing: false,
      frontPhotoList: [],
      backPhotoList: [],
      attachmentList: [],
      form: {
        applicantType: 'NATURAL',
        applyStatus: 'DRAFT',
        authUserId: '',
        natureName: '',
        natureOrgName: '',
        natureIdcardType: '111',
        idCardNoMask: '',
        contactPhoneMask: '',
        contactFax: '',
        natureIdcardFront: '',
        natureIdcardBack: '',
        contactAddress: '',
        contactZip: '',
        contactEmailMask: '',
        applyContent: '',
        applyUsage: 'PRODUCTION',
        applyPurpose: '',
        applyInfoFormat: 'ONLINE_REPLY',
        applySource: 'WEBSITE'
      },
      rules: {
        natureIdcardFront: [
          { required: true, message: '请上传证件照片（正面）', trigger: 'change' }
        ],
        natureIdcardBack: [
          { required: true, message: '请上传证件照片（反面）', trigger: 'change' }
        ],
        natureName: [
          { required: true, message: '请输入姓名', trigger: 'blur' }
        ],
        natureIdcardType: [
          { required: true, message: '请选择证件类型', trigger: 'change' }
        ],
        idCardNoMask: [
          { required: true, message: '请输入证件号码', trigger: 'blur' }
        ],
        contactPhoneMask: [
          { required: true, message: '请输入联系电话', trigger: 'blur' }
        ],
        // 工作单位（选填）：长度上限 100
        natureOrgName: [
          { max: 100, message: '工作单位不能超过100个字符', trigger: 'blur' }
        ],
        contactAddress: [
          { required: true, message: '请输入通信地址', trigger: 'blur' },
          { max: 300, message: '通信地址不能超过300个字符', trigger: 'blur' }
        ],
        contactZip: [
          { required: true, message: '请输入邮政编码', trigger: 'blur' }
        ],
        contactEmailMask: [
          { required: true, message: '请输入电子邮箱', trigger: 'blur' },
          { max: 100, message: '电子邮箱不能超过100个字符', trigger: 'blur' }
        ],
        // 传真（选填）：长度上限 100
        contactFax: [
          { max: 100, message: '传真号不能超过100个字符', trigger: 'blur' }
        ],
        // 所需信息内容描述：必填 + 业务建议上限 5000 字（DB TEXT 类型）
        applyContent: [
          { required: true, message: '请输入所需信息内容描述', trigger: 'blur' },
          { max: 1000, message: '所需信息内容描述不能超过1000个字符', trigger: 'blur' }
        ],
        applyUsage: [
          { required: true, message: '请选择所需信息的用途', trigger: 'change' }
        ],
        // 具体用途（选填）：长度上限 500（DB VARCHAR(500)）
        applyPurpose: [
          { max: 500, message: '具体用途不能超过500个字符', trigger: 'blur' }
        ],
        applyInfoFormat: [
          { required: true, message: '请选择获取信息的方式', trigger: 'change' }
        ]
      }
    }
  },
  watch: {
    // 证件正面照上传组件值变化时同步到form字段,触发el-form校验
    frontPhotoList: {
      handler(val) {
        this.form.natureIdcardFront = (val && val.length > 0) ? '1' : ''
        this.$nextTick(() => {
          if (this.$refs.form) {
            this.$refs.form.validateField('natureIdcardFront')
          }
        })
      },
      deep: true
    },
    // 证件反面照上传组件值变化时同步到form字段,触发el-form校验
    backPhotoList: {
      handler(val) {
        this.form.natureIdcardBack = (val && val.length > 0) ? '1' : ''
        this.$nextTick(() => {
          if (this.$refs.form) {
            this.$refs.form.validateField('natureIdcardBack')
          }
        })
      },
      deep: true
    }
  },
  created() {
    this.handleRefreshUser()
  },
  methods: {
    // 刷新用户信息：从XXGK_USER表获取脱敏字段回填（仅用于展示，不提交后端）
    handleRefreshUser() {
      this.refreshing = true
      getUserXxgkProfile().then(res => {
        const user = res.data
        if (user) {
          // 保存 authUserId 用于提交
          if (user.authUserId) this.form.authUserId = user.authUserId
          // 以下字段仅用于页面展示（取 _mask 脱敏字段），后端会从 XXGK_USER 表查询真实值
          if (user.natureName) this.form.natureName = user.natureName
          if (user.idCardType) this.form.natureIdcardType = user.idCardType
          if (user.idCardNumberMask) this.form.idCardNoMask = user.idCardNumberMask
          if (user.userWork) this.form.natureOrgName = user.userWork
          if (user.phoneMask) this.form.contactPhoneMask = user.phoneMask
          if (user.emailMask) this.form.contactEmailMask = user.emailMask
          if (user.address) this.form.contactAddress = user.address
          if (user.postalCode) this.form.contactZip = user.postalCode
        }
        this.$modal.msgSuccess('用户信息已刷新')
      }).catch(() => {
        this.$modal.msgError('刷新用户信息失败，请稍后重试')
      }).finally(() => {
        this.refreshing = false
      })
    },
    // 构建提交payload:包含申请字段和文件元数据
    // 文件通过 /xxgk/upload/temp 已上传到临时存储,提交时统一传文件元数据给后端
    // 后端在事务中创建申请→写XXGK_ATTACH→回填证件照attachId到申请单
    // ★ isSubmit：true=提交（触发状态机），false=保存草稿（insert 后结束）
    buildPayload(applyStatus, isSubmit) {
      return {
        isSubmit: !!isSubmit,
        applicantType: this.form.applicantType,
        applyStatus: applyStatus,
        authUserId: this.form.authUserId,
        contactFax: this.form.contactFax,
        contactZip: this.form.contactZip,
        natureOrgName: this.form.natureOrgName,
        contactAddress: this.form.contactAddress,
        // contactEmail: this.form.contactEmail,
        applyContent: this.form.applyContent,
        applyUsage: this.form.applyUsage,
        applyPurpose: this.form.applyPurpose,
        applyInfoFormat: this.form.applyInfoFormat,
        applySource: this.form.applySource,
        // 证件照 attachId（uploadTemp 已落库，此处直接塞 attachId 到父类字段）
        natureIdcardFront: (this.frontPhotoList && this.frontPhotoList.length > 0) ? this.frontPhotoList[0].attachId : '',
        natureIdcardBack: (this.backPhotoList && this.backPhotoList.length > 0) ? this.backPhotoList[0].attachId : '',
        // 申请材料附件 attachId 列表（uploadTemp 已落库，此处只传 attachId 供后端转正）
        attachmentFileIds: this.attachmentList ? this.attachmentList.map(f => f.attachId).filter(Boolean) : [],
        // 被删除的附件ID列表(暂存模式下删除的孤儿文件,后端统一软删除)
        deletedAttachIds: this.collectRemovedAttachIds()
      }
    },
    // 收集所有上传组件中被删除的attachId
    collectRemovedAttachIds() {
      const ids = []
      if (this.$refs.frontUpload) ids.push(...this.$refs.frontUpload.removedAttachIds)
      if (this.$refs.backUpload) ids.push(...this.$refs.backUpload.removedAttachIds)
      if (this.$refs.attachUpload) ids.push(...this.$refs.attachUpload.removedAttachIds)
      return ids
    },
    // 提交成功后清空被删除的attachId列表
    clearAllRemoved() {
      if (this.$refs.frontUpload) this.$refs.frontUpload.clearRemoved()
      if (this.$refs.backUpload) this.$refs.backUpload.clearRemoved()
      if (this.$refs.attachUpload) this.$refs.attachUpload.clearRemoved()
    },
    // 将上传组件返回的文件对象转为后端需要的文件元数据DTO
    // ★ 只传 attachId：存储字段 + 文件元信息已由后端 insertTemp 完整落库，
    //   转正时 UPDATE 只碰业务关联字段（applyNo/orderNo/attachType/attachSource），
    //   前端不再需要传 objectKey/objectId/storageType/localPath 等内部存储细节。
    toFileMeta(file) {
      return { attachId: file.attachId }
    },
    // 保存：不改变状态，保存为草稿
    handleSave() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          this.$message.warning('请完善表单必填项')
          return
        }
        this.saving = true
        addApply(this.buildPayload('DRAFT', false)).then(() => {
          this.clearAllRemoved()
          this.$modal.msgSuccess('草稿保存成功')
          this.$router.push('/xxgk/apply')
        }).catch(() => {
          this.$modal.msgError('保存失败，请稍后重试')
        }).finally(() => {
          this.saving = false
        })
      })
    },
    // 提交：状态变更为已提交
    handleSubmit() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          this.$message.warning('请完善表单必填项')
          return
        }
        // 提交前二次确认：提示确认内容，并告知审核前可撤销
        this.$modal.confirm('请确认申请内容无误后提交。提交后进入审核流程，审核之前您可以撤销申请。').then(() => {
          this.submitting = true
          addApply(this.buildPayload('DRAFT', true)).then(() => {
            this.clearAllRemoved()
            this.$modal.msgSuccess('申请提交成功')
            this.$router.push('/xxgk/apply')
          }).catch(() => {
            this.$modal.msgError('提交失败，请稍后重试')
          }).finally(() => {
            this.submitting = false
          })
        }).catch(() => {})
      })
    },
    /** 返回：离开前弹窗提示，避免填写内容丢失（不做脏状态检测，简化交互） */
    goBack() {
      this.$modal.confirm(
        '当前申请内容尚未保存，离开后所填内容将丢失。是否确认离开？',
        '提示',
        { confirmButtonText: '确认离开', cancelButtonText: '继续填写', type: 'warning' }
      ).then(() => {
        this.$router.back()
      }).catch(() => {})
    }
  }
}
</script>

<style scoped lang="scss">
.apply-nature-add-page {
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

/* 提交提示 */
.confirm-tip {
  text-align: center;
  font-size: 14px;
  color: #606266;
  padding: 16px 0 8px;
  border-top: 1px dashed #ebeef5;
}

/* 只读字段样式 */
::v-deep .el-input.is-disabled .el-input__inner,
::v-deep .el-input input[readonly] {
  background-color: #f5f7fa;
  color: #606266;
  cursor: not-allowed;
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
  .apply-nature-add-page { background: #fff; padding: 0; }
}
</style>
