﻿﻿﻿﻿﻿<template>
  <div class="apply-nature-edit-page">
    <!-- 页头：面包屑 + 返回按钮 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/index' }">工作台</el-breadcrumb-item>
        <el-breadcrumb-item>修改申请</el-breadcrumb-item>
      </el-breadcrumb>
      <el-button size="mini" icon="el-icon-back" plain @click="goBack">返回</el-button>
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
            <i class="el-icon-user-solid" style="color:#409EFF;" /> 自然人信息
          </div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="姓名" prop="natureName">
                <el-input v-model="form.natureName" placeholder="请输入姓名（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="工作单位" prop="natureOrgName">
                <el-input v-model="form.natureOrgName" placeholder="请输入工作单位（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="证件名称" prop="natureIdcardType">
                <el-select v-model="form.natureIdcardType" placeholder="请选择证件类型" style="width: 100%">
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
              <el-form-item label="证件号码" prop="natureIdcardNo">
                <el-input v-model="form.natureIdcardNo" placeholder="请输入证件号码（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系电话" prop="contactPhone">
                <el-input v-model="form.contactPhone" placeholder="请输入联系电话（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="传真" prop="contactFax">
                <el-input v-model="form.contactFax" placeholder="请输入传真号码（选填，最多100字符）" maxlength="100" />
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
                <el-input v-model="form.contactAddress" placeholder="请输入通信地址（最多300字符）" maxlength="300" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="邮政编码" prop="contactZip">
                <el-input v-model="form.contactZip" placeholder="请输入邮政编码" maxlength="6" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系人电子邮箱" prop="contactEmail">
                <el-input v-model="form.contactEmail" placeholder="请输入电子邮箱（最多100字符）" maxlength="100" />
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
                    v-for="dict in applyInfoFormatOptions"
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
              :file-type="['doc', 'docx', 'wps', 'xls', 'xlsx', 'et', 'ppt', 'pptx', 'dps', 'pdf', 'jpg', 'jpeg', 'png']"
              attach-type="APPLY_MAT"
            />
          </el-form-item>
        </div>

        <!-- 提示 -->
        <div class="confirm-tip">
          <i class="el-icon-info" style="color:#026dc6;margin-right:6px;" />
          请确认信息无误后提交，提交后进入受理流程
        </div>
      </el-form>
    </div>

    <!-- 底部操作栏：按钮全部靠右 -->
    <div class="footer-bar">
      <el-button size="small" icon="el-icon-back" @click="goBack">返 回</el-button>
      <!-- 仅未进入正式办理的状态允许删除（与后端校验条件一致） -->
      <el-button size="small" type="danger" plain icon="el-icon-delete" :loading="deleting"
        v-if="'INPUT' === this.form.applyStatus" @click="handleDelete"
      >删 除</el-button>
      <el-button size="small" icon="el-icon-document" :loading="saving" @click="handleSave">保 存</el-button>
      <el-button type="primary" size="small" icon="el-icon-check" :loading="submitting" @click="handleSubmit">提 交</el-button>
    </div>
  </div>
</template>

<script>
import { getApply, updateApply, getApplyAttachs, delApply } from '@/api/xxgk/apply'
import XxgkFileUpload from '@/components/XxgkFileUpload'

/**
 * Samr-inner 自然人申请修改页（管理员代录模式）
 *
 * 说明：本文件已从"在线申请 + 脱敏展示"简化为纯管理员代录模式。
 * 所有字段默认全可编辑，不使用 mask 字段。
 * Samr_outer 的 nature/edit.vue 保留在线申请模式，作为外网用户使用入口。
 */
export default {
  name: 'ApplyNatureEdit',
  components: { XxgkFileUpload },
  dicts: ['id_card_type', 'apply_usage', 'apply_info_format', 'apply_source', 'applicant_type'],
  data() {
    return {
      loading: false,
      submitting: false,
      saving: false,
      deleting: false,
      frontPhotoList: [],
      backPhotoList: [],
      attachmentList: [],
      form: {
        id: null,
        applyNo: '',
        applicantType: 'NATURAL',
        applyStatus: '',
        formViewRemark: '',
        natureName: '',
        natureOrgName: '',
        natureIdcardType: '111',
        natureIdcardNo: '',
        contactPhone: '',
        contactFax: '',
        natureIdcardFront: '',
        natureIdcardBack: '',
        contactAddress: '',
        contactZip: '',
        contactEmail: '',
        applyContent: '',
        applyUsage: 'PRODUCTION',
        applyPurpose: '',
        applyInfoFormat: 'MAIL',
        applySource: 'MAIL',
        applyAt: ''
      },
      rules: {
        natureIdcardFront: [
          { required: true, message: '请上传证件照片（正面）', trigger: 'change' }
        ],
        natureIdcardBack: [
          { required: true, message: '请上传证件照片（反面）', trigger: 'change' }
        ],
        natureName: [
          { required: true, message: '请输入姓名', trigger: 'blur' },
          { max: 100, message: '姓名不能超过100个字符', trigger: 'blur' }
        ],
        natureOrgName: [
          { required: true, message: '请输入工作单位', trigger: 'blur' },
          { max: 100, message: '工作单位不能超过100个字符', trigger: 'blur' }
        ],
        natureIdcardType: [
          { required: true, message: '请选择证件类型', trigger: 'change' }
        ],
        natureIdcardNo: [
          { required: true, message: '请输入证件号码', trigger: 'blur' },
          { max: 100, message: '证件号码不能超过100个字符', trigger: 'blur' }
        ],
        contactPhone: [
          { required: true, message: '请输入联系电话', trigger: 'blur' },
          { pattern: /^1[3-9]\d{9}$|^0\d{2,3}-?\d{7,8}$/, message: '请输入正确的联系电话', trigger: 'blur' },
          { max: 100, message: '联系电话不能超过100个字符', trigger: 'blur' }
        ],
        contactAddress: [
          { required: true, message: '请输入通信地址', trigger: 'blur' },
          { max: 300, message: '通信地址不能超过300个字符', trigger: 'blur' }
        ],
        contactZip: [
          { required: true, message: '请输入邮政编码', trigger: 'blur' }
        ],
        contactEmail: [
          { required: true, message: '请输入电子邮箱', trigger: 'blur' },
          { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' },
          { max: 100, message: '电子邮箱不能超过100个字符', trigger: 'blur' }
        ],
        contactFax: [
          { max: 100, message: '传真不能超过100个字符', trigger: 'blur' }
        ],
        applyContent: [
          { required: true, message: '请输入所需信息内容描述', trigger: 'blur' },
          { max: 1000, message: '所需信息内容描述不能超过1000个字符', trigger: 'blur' }
        ],
        applyPurpose: [
          { max: 500, message: '具体用途不能超过500个字符', trigger: 'blur' }
        ],
        applyUsage: [
          { required: true, message: '请选择所需信息的用途', trigger: 'change' }
        ],
        applyInfoFormat: [
          { required: true, message: '请选择获取信息的方式', trigger: 'change' }
        ]
      }
    }
  },
  computed: {
    // 后台代录不允许"在线系统答复"（那是 Samr-outer 自助用户专属）
    applyInfoFormatOptions() {
      return (this.dict.type.apply_info_format || []).filter(d => d.value !== 'ONLINE_REPLY')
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
    /**
     * 加载已有申请数据（走 V_XXGK_APPLY_USER 视图）
     */
    async loadDetail() {
      const id = (this.$route && (this.$route.params.id || this.$route.query.id))
      if (!id) {
        this.$modal.msgWarning('缺少申请ID参数')
        return
      }
      this.loading = true
      try {
        const res = await getApply(id)
        if (res && res.data) {
          this.form = Object.assign(this.form, res.data)
          // 状态校验：仅草稿/录入中/需修改状态可编辑
          if (!('INPUT' === this.form.applyStatus)) {
            this.$modal.msgWarning('当前状态不允许修改')
            this.$router.back()
            return
          }
          // 回填已上传的证件照片
          if (this.form.natureIdcardFront) {
            this.frontPhotoList = [{ attachId: this.form.natureIdcardFront, name: '证件正面照' }]
          }
          if (this.form.natureIdcardBack) {
            this.backPhotoList = [{ attachId: this.form.natureIdcardBack, name: '证件反面照' }]
          }
          // 拉取申请单附件列表
          if (this.form.applyNo) {
            try {
              const attachRes = await getApplyAttachs(this.form.applyNo)
              if (attachRes && attachRes.data && Array.isArray(attachRes.data)) {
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

    /**
     * 构建提交 payload（管理员代录，全部真实值）
     */
    buildPayload(applyStatus, isSubmit) {
      return {
        isSubmit: !!isSubmit,
        receiveFlag: 1,
        id: this.form.id,
        applyNo: this.form.applyNo,
        applicantType: this.form.applicantType,
        applyStatus: applyStatus,
        natureName: this.form.natureName,
        natureOrgName: this.form.natureOrgName,
        natureIdcardType: this.form.natureIdcardType,
        natureIdcardNo: this.form.natureIdcardNo,
        contactPhone: this.form.contactPhone,
        contactFax: this.form.contactFax,
        contactAddress: this.form.contactAddress,
        contactZip: this.form.contactZip,
        contactEmail: this.form.contactEmail,
        natureIdcardFront: this.frontPhotoList && this.frontPhotoList.length > 0 ? String(this.frontPhotoList[0].attachId || '') : '',
        natureIdcardBack: this.backPhotoList && this.backPhotoList.length > 0 ? String(this.backPhotoList[0].attachId || '') : '',
        applyContent: this.form.applyContent,
        applyUsage: this.form.applyUsage,
        applyPurpose: this.form.applyPurpose,
        applyInfoFormat: this.form.applyInfoFormat,
        applySource: this.form.applySource,
        applyAt: this.form.applyAt,
        attachmentFileIds: this.attachmentList ? this.attachmentList.map(f => f.attachId).filter(Boolean) : [],
        deletedAttachIds: this.collectRemovedAttachIds()
      }
    },

    // ========= 文件上传辅助 =========
    collectRemovedAttachIds() {
      const ids = []
      if (this.$refs.frontUpload && this.$refs.frontUpload.removedAttachIds) ids.push(...this.$refs.frontUpload.removedAttachIds)
      if (this.$refs.backUpload && this.$refs.backUpload.removedAttachIds) ids.push(...this.$refs.backUpload.removedAttachIds)
      if (this.$refs.attachUpload && this.$refs.attachUpload.removedAttachIds) ids.push(...this.$refs.attachUpload.removedAttachIds)
      return ids
    },
    clearAllRemoved() {
      if (this.$refs.frontUpload && this.$refs.frontUpload.clearRemoved) this.$refs.frontUpload.clearRemoved()
      if (this.$refs.backUpload && this.$refs.backUpload.clearRemoved) this.$refs.backUpload.clearRemoved()
      if (this.$refs.attachUpload && this.$refs.attachUpload.clearRemoved) this.$refs.attachUpload.clearRemoved()
    },

    // ========= 保存/提交 =========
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
          this.$router.push('/index')
        }).catch(() => {
          this.$modal.msgError('保存失败，请稍后重试')
        }).finally(() => {
          this.saving = false
        })
      })
    },
    handleSubmit() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          this.$message.warning('请完善表单必填项')
          return
        }
        this.submitting = true
        updateApply(this.buildPayload(this.form.applyStatus, true)).then(() => {
          this.clearAllRemoved()
          this.$modal.msgSuccess('修改已提交，进入受理流程')
          this.$router.push('/index')
        }).catch(() => {
          this.$modal.msgError('提交失败，请稍后重试')
        }).finally(() => {
          this.submitting = false
        })
      })
    },

    // ========= 导航 =========
    goBack() {
      if (window.history.length > 1) {
        this.$router.back()
      } else {
        this.$router.push('/index')
      }
    },
    /** 删除当前申请单（仅 INPUT状态，前后端双重校验） */
    handleDelete() {
      if (!this.form.id) {
        this.$modal.msgError('申请单ID缺失，无法删除')
        return
      }
      this.$modal.confirm(
        `确认删除申请单"${this.form.applyNo}"？删除后无法恢复`,
        '删除确认'
      ).then(() => {
        this.deleting = true
        return delApply(this.form.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.$router.push('/index')
      }).catch(() => {
      }).finally(() => {
        this.deleting = false
      })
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

/* 页头面包屑 + 返回按钮（flex 布局：面包屑左，按钮右） */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding: 10px 14px;
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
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

/* 底部操作栏：按钮全部靠右 */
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
  justify-content: flex-end;
  align-items: center;
  gap: 12px;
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
