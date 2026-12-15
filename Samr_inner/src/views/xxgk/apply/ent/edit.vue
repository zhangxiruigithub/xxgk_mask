<template>
  <div class="apply-ent-edit-page">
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
      <el-form ref="form" :model="form" :rules="rules" label-width="160px">
        <!-- 企业基本信息 -->
        <div class="panel-block">
          <div class="panel-title">
            <i class="el-icon-office-building" style="color:#409EFF;" /> 法人信息
          </div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="名称" prop="entName">
                <el-input v-model="form.entName" placeholder="请输入企业名称（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="组织机构代码" prop="entCreditCode">
                <el-input v-model="form.entCreditCode" placeholder="请输入统一社会信用代码（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <!-- 企业类型：绑定后端 entType 字段，使用正式字典 ent_type（C01~C04） -->
              <el-form-item label="企业类型" prop="entType">
                <el-select v-model="form.entType" placeholder="请选择企业类型" style="width:100%;">
                  <el-option
                    v-for="dict in dict.type.ent_type"
                    :key="dict.value"
                    :label="dict.label"
                    :value="dict.value"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="法人代表" prop="entLegalPerson">
                <el-input v-model="form.entLegalPerson" placeholder="请输入法人代表姓名（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系人姓名" prop="entContactName">
                <el-input v-model="form.entContactName" placeholder="请输入联系人姓名（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="联系电话" prop="contactPhone">
                <el-input v-model="form.contactPhone" placeholder="请输入联系电话（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="传真" prop="contactFax">
                <el-input v-model="form.contactFax" placeholder="请输入传真号码（最多100字符）" maxlength="100" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="营业执照扫描件" prop="entLicensePhoto">
                <xxgk-file-upload
                  ref="licenseUpload"
                  v-model="licensePhotoList"
                  :apply-no="form.applyNo"
                  :limit="1"
                  :file-size="10"
                  :file-type="['jpg', 'jpeg', 'png', 'pdf']"
                  attach-type="ENT_LICENSE"
                  :tip-text="'营业执照支持 JPG/PNG/PDF（单文件≤10MB、PDF≤10 页）；PDF 不做水印处理，建议上传 JPG/PNG 图片以获得水印。'"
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
      <el-button
        v-if="form.applyStatus === 'INPUT' "
        size="small" type="danger" plain
        icon="el-icon-delete"
        :loading="deleting"
        @click="handleDelete"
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
 * Samr-inner 法人申请修改页（管理员代录模式）
 *
 * 说明：本文件已简化为纯管理员代录模式，所有字段全可编辑。
 * 保持与后端 getApply 返回的字段名一致（entCreditCode/contactPhone/contactAddress 等）。
 * Samr_outer 的 ent/edit.vue 保留在线申请模式，作为外网用户使用入口。
 */
export default {
  name: 'ApplyEntEdit',
  components: { XxgkFileUpload },
  dicts: ['apply_usage', 'apply_info_format', 'ent_type'],
  data() {
    return {
      loading: false,
      submitting: false,
      saving: false,
      deleting: false,
      licensePhotoList: [],
      attachmentList: [],
      form: {
        id: null,
        applyNo: '',
        applicantType: 'CORP',
        applyStatus: 'INPUT',
        formViewRemark: '',
        entName: '',
        entCreditCode: '',
        entType: '',
        entLegalPerson: '',
        entContactName: '',
        contactPhone: '',
        contactFax: '',
        entLicensePhoto: '',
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
        entName: [
          { required: true, message: '请输入企业名称', trigger: 'blur' }
        ],
        entCreditCode: [
          { required: true, message: '请输入统一社会信用代码', trigger: 'blur' }
        ],
        entType: [
          { required: true, message: '请选择企业类型', trigger: 'change' }
        ],
        entLegalPerson: [
          { required: true, message: '请输入法人代表', trigger: 'blur' }
        ],
        entContactName: [
          { required: true, message: '请输入联系人姓名', trigger: 'blur' }
        ],
        contactPhone: [
          { required: true, message: '请输入联系电话', trigger: 'blur' },
          { pattern: /^1[3-9]\d{9}$|^0\d{2,3}-?\d{7,8}$/, message: '请输入正确的联系电话', trigger: 'blur' }
        ],
        contactAddress: [
          { required: true, message: '请输入通信地址', trigger: 'blur' }
        ],
        contactEmail: [
          { required: true, message: '请输入电子邮箱', trigger: 'blur' },
          { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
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
    licensePhotoList: {
      handler(val) {
        this.form.entLicensePhoto = (val && val.length > 0) ? String(val[0].attachId || '') : ''
        this.$nextTick(() => {
          if (this.$refs.form) this.$refs.form.validateField('entLicensePhoto')
        })
      }
    }
  },
  created() {
    this.loadDetail()
  },
  methods: {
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
          if (!('INPUT' === this.form.applyStatus)) {
            this.$modal.msgWarning('当前状态不允许修改')
            this.$router.back()
            return
          }
          if (this.form.applyNo) {
            try {
              const attachRes = await getApplyAttachs(this.form.applyNo)
              if (attachRes && attachRes.data && Array.isArray(attachRes.data)) {
                const licenseAttach = attachRes.data.find(a => a.attachType === 'ENT_LICENSE')
                if (licenseAttach) {
                  this.licensePhotoList = [{
                    attachId: licenseAttach.id,
                    name: licenseAttach.fileName || licenseAttach.name || '营业执照',
                    fileName: licenseAttach.fileName,
                    fileSize: licenseAttach.fileSize
                  }]
                }
                this.attachmentList = attachRes.data
                  .filter(a => a.attachType === 'APPLY_MAT')
                  .map(f => ({
                    attachId: f.id,
                    name: f.fileName || f.name,
                    fileName: f.fileName,
                    fileSize: f.fileSize
                  }))
              }
            } catch (e) {
              console.warn('[loadDetail] 加载附件列表失败：', e)
            }
          }
        }
      } catch (e) {
        this.$modal.msgError('加载申请数据失败')
      } finally {
        this.loading = false
      }
    },
    collectRemovedAttachIds() {
      const ids = []
      if (this.$refs.licenseUpload && this.$refs.licenseUpload.removedAttachIds) ids.push(...this.$refs.licenseUpload.removedAttachIds)
      if (this.$refs.attachUpload && this.$refs.attachUpload.removedAttachIds) ids.push(...this.$refs.attachUpload.removedAttachIds)
      return ids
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
        entName: this.form.entName,
        entCreditCode: this.form.entCreditCode,
        entType: this.form.entType,
        entLegalPerson: this.form.entLegalPerson,
        entContactName: this.form.entContactName,
        contactPhone: this.form.contactPhone,
        contactFax: this.form.contactFax,
        entLicensePhoto: this.licensePhotoList && this.licensePhotoList.length > 0
          ? String(this.licensePhotoList[0].attachId || '') : '',
        contactAddress: this.form.contactAddress,
        contactZip: this.form.contactZip,
        contactEmail: this.form.contactEmail,
        applyContent: this.form.applyContent,
        applyUsage: this.form.applyUsage,
        applyPurpose: this.form.applyPurpose,
        applyInfoFormat: this.form.applyInfoFormat,
        applySource: this.form.applySource,
        applyAt: this.form.applyAt,
        deletedAttachIds: this.collectRemovedAttachIds()
      }
    },
    handleSave() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          this.$message.warning('请完善表单必填项')
          return
        }
        this.saving = true
        updateApply(this.buildPayload('INPUT', false)).then(() => {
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
        updateApply(this.buildPayload('INPUT', true)).then(() => {
          this.$modal.msgSuccess('修改已提交，进入受理流程')
          this.$router.push('/index')
        }).catch(() => {
          this.$modal.msgError('提交失败，请稍后重试')
        }).finally(() => {
          this.submitting = false
        })
      })
    },
    goBack() {
      if (window.history.length > 1) {
        this.$router.back()
      } else {
        this.$router.push('/index')
      }
    },
    /** 删除当前申请单（仅 INPUT/ 状态，前后端双重校验） */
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
.apply-ent-edit-page {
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
.reject-content { flex: 1; }
.reject-title { font-size: 14px; font-weight: 600; color: #b88230; }
.reject-reason { font-size: 13px; color: #606266; margin-top: 4px; line-height: 1.6; }
.content-card {
  background: #fff;
  border-radius: 2px;
  padding: 24px 28px 8px;
  border: 1px solid #e8e8e8;
  box-shadow: 0 1px 4px rgba(7, 79, 160, 0.06);
}
.panel-block { margin-bottom: 24px; }
.panel-title {
  font-size: 15px; font-weight: 700; color: #1f2d3d;
  padding-left: 10px; border-left: 3px solid #026dc6;
  margin-bottom: 14px; display: flex; align-items: center; line-height: 16px;
}
.panel-title i { margin-right: 6px; }
.confirm-tip {
  text-align: center; font-size: 14px; color: #606266;
  padding: 16px 0 8px; border-top: 1px dashed #ebeef5;
}
/* 底部操作栏：按钮全部靠右 */
.footer-bar {
  position: fixed; left: 0; right: 0; bottom: 0; z-index: 100;
  background: #fff; border-top: 1px solid #ebeef5;
  padding: 12px 32px; display: flex; justify-content: flex-end;
  align-items: center; gap: 12px; box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.06);
}
.footer-bar .el-button--primary {
  background-color: #026dc6; border-color: #026dc6; border-radius: 5px;
}
.footer-bar .el-button--default {
  border: 1px solid #026dc6; color: #026dc6; border-radius: 5px;
}
@media print {
  .footer-bar { display: none !important; }
  .apply-ent-edit-page { background: #fff; padding: 0; }
}
</style>
