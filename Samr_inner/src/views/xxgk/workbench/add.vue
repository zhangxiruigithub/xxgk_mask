<template>
  <div class="workbench-add-page">
    <!-- 页头面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/workbench' }">工作台</el-breadcrumb-item>
        <el-breadcrumb-item>新增申请单</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 主内容卡片 -->
    <div class="content-card">
      <el-form ref="form" :model="form" :rules="rules" label-width="140px">
        <!-- 基础信息 -->
        <div class="panel-block">
          <div class="panel-title">
            <i class="el-icon-document-add" style="color:#409EFF;" /> 录入申请单
          </div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="申请来源" prop="applySource">
                <el-radio-group v-model="form.applySource" style="width:100%">
                  <el-radio
                    v-for="dict in dict.type.apply_source"
                    :key="dict.value"
                    :label="dict.value"
                  >{{ dict.label }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="申请人类别" prop="applicantType">
                <el-radio-group v-model="form.applicantType" style="width:100%" @change="handleApplicantTypeChange">
                  <el-radio v-for="dict in dict.type.applicant_type" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="提交时间" prop="applyAt">
                <el-date-picker
                  v-model="form.applyAt"
                  type="datetime"
                  placeholder="请选择提交时间"
                  value-format="yyyy-MM-dd HH:mm:ss"
                  style="width:100%"
                />
                <div class="apply-at-tip">邮寄以邮戳日为准，窗口登记以登记日为准</div>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 提示信息 -->
        <div class="guide-tip">
          <i class="el-icon-info" style="color:#026dc6;margin-right:6px;" />
          <span v-if="form.applicantType === 'NATURAL'">
            选择"自然人"后，点击下一步将进入自然人信息录入页面
          </span>
          <span v-else-if="form.applicantType === 'CORP'">
            选择"法人"后，点击下一步将进入法人信息录入页面
          </span>
          <span v-else>
            请先选择申请来源与申请人类别
          </span>
        </div>
      </el-form>
    </div>

    <!-- 底部操作栏 -->
    <div class="footer-bar">
      <el-button size="medium" icon="el-icon-back" @click="goBack">返&nbsp;回</el-button>
      <el-button
        type="primary"
        size="medium"
        icon="el-icon-right"
        :disabled="!canNext"
        @click="handleNext"
      >下一步</el-button>
    </div>
  </div>
</template>

<script>
export default {
  name: 'WorkbenchAdd',
  dicts: ['applicant_type', 'apply_source'],
  data() {
    return {
      form: {
        applySource: '', // WEBSITE=网站申请 MAIL=邮寄申请 WINDOW=窗口申请 OTHER=其他
        applicantType: '', // NATURAL=自然人 CORP=法人
        applyAt: this._formatNow() // 提交时间,默认当前时间
      },
      rules: {
        applySource: [
          { required: true, message: '请选择申请来源', trigger: 'change' }
        ],
        applicantType: [
          { required: true, message: '请选择申请人类别', trigger: 'change' }
        ],
        applyAt: [
          { required: true, message: '请选择提交时间', trigger: 'change' }
        ]
      }
    }
  },
  computed: {
    canNext() {
      if (!this.form.applySource || !this.form.applicantType) return false
      return true
    }
  },
  methods: {
    // 格式化当前时间为 yyyy-MM-dd HH:mm:ss 字符串,作为提交时间默认值
    _formatNow() {
      const now = new Date()
      const pad = (n) => (n < 10 ? '0' + n : '' + n)
      return now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate())
        + ' ' + pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds())
    },
    handleApplicantTypeChange() {
    },
    handleNext() {
      const query = Object.assign({}, this.$route.query, {
        applySource: this.form.applySource,
        applicantType: this.form.applicantType,
        applyAt: this.form.applyAt
      })
      // 校验
      this.$refs.form.validate(valid => {
        if (!valid) {
          this.$message.warning('请完善必填项')
          return
        }
        // 直接跳统一录入页（通过 mode=WORKBENCH 区分工作台代录模式）
        const targetQuery = Object.assign({}, query, { mode: 'WORKBENCH' })
        if (this.form.applicantType === 'NATURAL') {
          this.$router.push({ path: '/xxgk/apply/nature/add', query: targetQuery })
        } else {
          this.$router.push({ path: '/xxgk/apply/ent/add', query: targetQuery })
        }
      })
    },
    goBack() {
      if (this.$route && this.$route.query && this.$route.query.back) {
        this.$router.push(this.$route.query.back)
      } else if (window.history.length > 1) {
        this.$router.back()
      } else {
        this.$router.push('/xxgk/workbench')
      }
    }
  }
}
</script>

<style scoped lang="scss">
.workbench-add-page {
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

/* 提示信息 */
.guide-tip {
  padding: 14px 20px;
  background: linear-gradient(90deg, #ecf5ff 0%, #f6faff 100%);
  border: 1px solid #d9ecff;
  border-left: 4px solid #026dc6;
  border-radius: 2px;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
}

/* 提交时间提示 */
.apply-at-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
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
  .workbench-add-page { background: #fff; padding: 0; }
}
</style>
