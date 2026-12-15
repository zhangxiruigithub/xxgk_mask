<template>
  <div class="apply-nature-edit-page">
    <!-- 页头面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/apply' }">公开申请</el-breadcrumb-item>
        <el-breadcrumb-item>修改申请（个人用户）</el-breadcrumb-item>
      </el-breadcrumb>
      <div class="page-header-right">
        <el-button icon="el-icon-back" @click="goBack">返 回</el-button>
      </div>
    </div>

    <!-- 驳回原因提示（仅 NEED_MODIFY 状态显示）-->
    <div v-if="form.applyStatus === 'NEED_MODIFY'" class="reject-banner">
      <i class="el-icon-warning-outline" style="color:#E6A23C;margin-right:6px;font-size:18px;" />
      <div class="reject-content">
        <div class="reject-title">该申请被驳回，请根据驳回原因修改后重新提交</div>
        <div v-if="form.formViewRemark" class="reject-reason">驳回原因：{{ form.formViewRemark }}</div>
      </div>
    </div>

    <!-- 主内容卡片 -->
    <div v-loading="loading" class="content-card">
      <el-form ref="form" :model="form" :rules="rules" label-width="140px">
        <!-- 申请人基本信息 -->
        <div class="panel-block">
          <div class="panel-title">
            <i class="el-icon-user-solid" style="color:#409EFF;" /> 个人信息
            <el-button
              type="primary"
              size="mini"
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
                <el-input v-model="form.natureOrgName" placeholder="请输入工作单位" />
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
                  :apply-no="form.applyNo"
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
                  :apply-no="form.applyNo"
                  :limit="1"
                  :file-size="10"
                  :file-type="['jpg', 'jpeg', 'png']"
                  attach-type="ID_CARD"
                />
              </el-form-item>
            </el-col>
            <el-col :span="16">
              <el-form-item label="通信地址" prop="contactAddress">
                <el-input v-model="form.contactAddress" placeholder="请输入通信地址" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="邮政编码" prop="contactZip">
                <el-input v-model="form.contactZip" placeholder="请输入邮政编码" maxlength="6" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系人电子邮箱" prop="emailMask">
                <el-input v-model="form.emailMask" placeholder="请输入电子邮箱" readonly />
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
              :apply-no="form.applyNo"
              :limit="5"
              :file-size="10"
              :file-type="['doc', 'docx', 'pdf', 'jpg', 'jpeg', 'png']"
              attach-type="APPLY_MAT"
            />
          </el-form-item>
        </div>

        <!-- 提示 -->
        <div class="confirm-tip">
          <i class="el-icon-info" style="color:#026dc6;margin-right:6px;" />
          修改完成后提交，状态将变更为"已提交"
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
import { getMyApplyDetail, updateApply, getApplyAttachs } from '@/api/xxgk/apply'
import { getUserXxgkProfile } from '@/api/xxgk/user'
import XxgkFileUpload from '@/components/XxgkFileUpload'

export default {
  name: 'ApplyNatureEdit',
  components: { XxgkFileUpload },
  dicts: ['id_card_type', 'apply_usage', 'apply_info_format', 'apply_source', 'applicant_type'],
  data() {
    return {
      loading: false,
      submitting: false,
      saving: false,
      refreshing: false,
      frontPhotoList: [],
      backPhotoList: [],
      attachmentList: [],
      form: {
        id: null,
        applicantType: 'NATURAL',
        applyStatus: '',
        authUserId: '',
        formViewRemark: '',
        natureName: '',
        natureOrgName: '',
        natureIdcardType: '111',
        idCardNoMask: '',
        contactPhoneMask: '',
        contactFax: '',
        natureIdcardFront: '',
        natureIdcardBack: '',
        contactAddress: '',
        emailMask: '',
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
        // 传真（选填）：长度上限 100
        contactFax: [
          { max: 100, message: '传真号不能超过100个字符', trigger: 'blur' }
        ],
        contactAddress: [
          { required: true, message: '请输入通信地址', trigger: 'blur' }
        ],
        contactZip: [
          { required: true, message: '请输入邮政编码', trigger: 'blur' }
        ],
        contactEmailMask: [
          { required: true, message: '请输入电子邮箱', trigger: 'blur' }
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
    this.loadDetail()
  },
  methods: {
    // 加载已有申请数据（走 V_XXGK_APPLY_USER 视图，限UID）
    async loadDetail() {
      const id = (this.$route && (this.$route.params.id || this.$route.query.id))
      if (!id) {
        this.$modal.msgWarning('缺少申请ID参数')
        return
      }
      this.loading = true
      try {
        const res = await getMyApplyDetail(id)
        if (res && res.data) {
          this.form = Object.assign(this.form, res.data)
          // 状态校验：仅草稿/需修改状态可编辑
          if (!['DRAFT', 'NEED_MODIFY'].includes(this.form.applyStatus)) {
            this.$modal.msgWarning('当前状态不允许修改')
            this.$router.back()
            return
          }
          // 回填已上传的证件照片(natureIdcardFront存的是attachId)
          if (this.form.natureIdcardFront) {
            this.frontPhotoList = [{ attachId: this.form.natureIdcardFront, name: '证件正面照' }]
          }
          if (this.form.natureIdcardBack) {
            this.backPhotoList = [{ attachId: this.form.natureIdcardBack, name: '证件反面照' }]
          }
          // 拉取申请单附件列表（getMyApplyDetail 走视图不返回 attachments，需单独接口）
          // 注：getApplyAttachs 已过滤 CONSULT_DOC / ANSWER_DOC，仅返回申请人上传的文件
          if (this.form.applyNo) {
            try {
              const attachRes = await getApplyAttachs(this.form.applyNo)
              if (attachRes && attachRes.data && Array.isArray(attachRes.data)) {
                // 仅展示申请材料(APPLY_MAT)，证件照/补正材料由独立字段和组件管理
                this.attachmentList = attachRes.data
                  .filter(a => a.attachType === 'APPLY_MAT')
                  .map(f => ({ attachId: f.id, name: f.fileName || f.name, fileName: f.fileName, fileSize: f.fileSize }))
              }
            } catch (e) {
              console.error('[loadDetail] 加载附件列表失败：', e)
            }
          }
        }
      } catch (e) {
        this.$modal.msgError('加载申请数据失败')
      } finally {
        this.loading = false
      }
    },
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
    // 构建提交payload:证件照字段存最新attachId,删除后传空字符串清空字段
    buildPayload(applyStatus, isSubmit) {
      return {
        isSubmit: !!isSubmit,
        id: this.form.id,
        applyNo: this.form.applyNo,
        applicantType: this.form.applicantType,
        applyStatus: applyStatus,
        authUserId: this.form.authUserId,
        natureOrgName: this.form.natureOrgName,
        // 证件照:有文件传attachId,删除后传空字符串(MyBatis if test="!= null" 会写入空值)
        natureIdcardFront: this.frontPhotoList && this.frontPhotoList.length > 0 ? String(this.frontPhotoList[0].attachId || '') : '',
        natureIdcardBack: this.backPhotoList && this.backPhotoList.length > 0 ? String(this.backPhotoList[0].attachId || '') : '',
        contactFax: this.form.contactFax,
        contactZip: this.form.contactZip,
        contactAddress: this.form.contactAddress,
        applyContent: this.form.applyContent,
        applyUsage: this.form.applyUsage,
        applyPurpose: this.form.applyPurpose,
        applyInfoFormat: this.form.applyInfoFormat,
        applySource: this.form.applySource,
        // 被删除的附件ID列表(编辑时移除的旧证件照/旧附件,后端统一软删除)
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
    // 保存：不改变状态（草稿→草稿，需修改→需修改）
    handleSave() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          this.$message.warning('请完善表单必填项')
          return
        }
        this.saving = true
        updateApply(this.buildPayload(this.form.applyStatus, false)).then(() => {
          this.clearAllRemoved()
          this.$modal.msgSuccess('保存成功')
          this.$router.push('/xxgk/apply')
        }).catch(() => {
          this.$modal.msgError('保存失败，请稍后重试')
        }).finally(() => {
          this.saving = false
        })
      })
    },
    // 提交：状态变更为已提交（草稿→已提交；需修改→已提交）
    handleSubmit() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          this.$message.warning('请完善表单必填项')
          return
        }
        this.submitting = true
        updateApply(this.buildPayload(this.form.applyStatus, true)).then(() => {
          this.clearAllRemoved()
          this.$modal.msgSuccess('修改已提交，状态变更为"已提交"')
          this.$router.push('/xxgk/apply')
        }).catch(() => {
          this.$modal.msgError('提交失败，请稍后重试')
        }).finally(() => {
          this.submitting = false
        })
      })
    },
    /** 执行实际返回跳转：优先回到 back 参数指定路由，其次浏览器历史，最后兜底列表 */
    navigateBack() {
      if (this.$route && this.$route.query && this.$route.query.back) {
        this.$router.push(this.$route.query.back)
      } else if (window.history.length > 1) {
        this.$router.back()
      } else {
        this.$router.push('/xxgk/apply')
      }
    },
    /** 返回：离开前弹窗提示，避免修改内容丢失（不做脏状态检测，简化交互） */
    goBack() {
      this.$modal.confirm(
        '当前申请内容尚未保存，离开后所填内容将丢失。是否确认离开？',
        '提示',
        { confirmButtonText: '确认离开', cancelButtonText: '继续填写', type: 'warning' }
      ).then(() => {
        this.navigateBack()
      }).catch(() => {})
    }
  }
}
</script>

<style scoped lang="scss">
.apply-nature-edit-page {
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

/* 驳回原因提示条 */
.reject-banner {
  display: flex;
  align-items: center;
  padding: 12px 20px;
  background: linear-gradient(90deg, #fff8e6 0%, #fffbf2 100%);
  border: 1px solid #f5dab1;
  border-left: 4px solid #E6A23C;
  border-radius: 2px;
  margin-bottom: 12px;
}
.reject-content {
  flex: 1;
}
.reject-title {
  font-size: 14px;
  font-weight: 600;
  color: #b88230;
}
.reject-reason {
  font-size: 13px;
  color: #606266;
  margin-top: 4px;
  line-height: 1.6;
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
  .apply-nature-edit-page { background: #fff; padding: 0; }
}
</style>
