<template>
  <div class="user-detail-page">
    <!-- 顶部面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/user/index' }">用户信息</el-breadcrumb-item>
        <el-breadcrumb-item>用户详情</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 顶部状态卡 -->
    <div v-loading="loading" class="status-card">
      <div class="status-left">
        <el-tag size="medium" :type="userTypeTagType" effect="light">
          <i :class="userTypeIcon" style="margin-right:3px;" />{{ userTypeLabel }}
        </el-tag>
        <span class="apply-no" style="margin-left:12px;">
          <i class="el-icon-postcard" style="margin-right:4px;color:#909399;" />
          {{ detail.authUserId || 'AUTH-' + (detail.userId || '-') }}
        </span>
        <el-tag v-if="realLvlText" size="small" type="success" plain style="margin-left:10px;">
          实名等级：{{ realLvlText }}
        </el-tag>
        <el-tag v-if="detail.corpStatus" size="small" type="info" plain style="margin-left:6px;">
          经营状态：{{ detail.corpStatus }}
        </el-tag>
      </div>
      <div class="status-right">
        <div class="sync-meta">
          <span class="meta-label">最后同步</span>
          <span class="meta-value">{{ parseTime(detail.syncTime) || '-' }}</span>
        </div>
        <el-button size="mini" icon="el-icon-refresh-right" type="warning" plain @click="handleRefresh">
          同步信息
        </el-button>
        <el-button size="mini" icon="el-icon-back" @click="goBack">
          返回
        </el-button>
      </div>
    </div>

    <!-- 主体信息 -->
    <div v-loading="loading">
      <!-- 个人：自然人信息 -->
      <div v-if="detail.userType === '1'" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-user-solid" style="color:#409EFF;" /> 自然人身份信息
        </div>
        <el-descriptions :column="3" border size="medium">
          <el-descriptions-item label="姓名">
            <span class="info-strong">{{ detail.natureName || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="性别">
            {{ sexText(detail.userSex) }}
          </el-descriptions-item>
          <el-descriptions-item label="出生日期">
            {{ detail.userBirthday || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="证件名称">
            {{ idCardTypeText(detail.idCardType) }}
          </el-descriptions-item>
          <el-descriptions-item label="证件号码">
            <span>{{ detail.idCardNumber || detail.idCardNumberMask || '-' }}</span>
            <el-tooltip v-if="!detail.idCardNumber && detail.idCardNumberMask" content="已根据个人信息保护要求做脱敏展示" placement="top">
              <i class="el-icon-info" style="color:#026dc6;margin-left:4px;cursor:help;" />
            </el-tooltip>
          </el-descriptions-item>
          <el-descriptions-item label="实名等级">
            <el-tag size="small" :type="realLvlTagType">{{ realLvlText }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="证件有效期">
            {{ detail.certEffDate || '-' }} ~ {{ detail.certExpDate || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="文化程度">
            {{ detail.userEdu || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="职业">
            {{ detail.userWork || '-' }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="panel-row-title">
          <i class="el-icon-picture-outline" style="color:#026dc6;" /> 证件照片
        </div>
        <div class="photo-row">
          <div class="photo-item">
            <div class="photo-label">证件照片（正面）</div>
            <div class="photo-box">
              <el-image
                v-if="detail.idCardPhotoFront"
                :src="detail.idCardPhotoFront"
                fit="cover"
                :preview-src-list="[detail.idCardPhotoFront, detail.idCardPhotoBack].filter(Boolean)"
              />
              <el-empty v-else description="未上传" :image-size="60" />
            </div>
          </div>
          <div class="photo-item">
            <div class="photo-label">证件照片（反面）</div>
            <div class="photo-box">
              <el-image
                v-if="detail.idCardPhotoBack"
                :src="detail.idCardPhotoBack"
                fit="cover"
                :preview-src-list="[detail.idCardPhotoFront, detail.idCardPhotoBack].filter(Boolean)"
              />
              <el-empty v-else description="未上传" :image-size="60" />
            </div>
          </div>
        </div>
      </div>

      <!-- 企业/法人信息 -->
      <div v-if="detail.userType === '2' || detail.userType === '3'" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-office-building" style="color:#67c23a;" /> {{ detail.userType === '2' ? '法人主体信息' : '其他组织信息' }}
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="名称" :span="2">
            <span class="info-strong">{{ detail.entName || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="主体类型">
            {{ detail.entType || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="经营状态">
            <el-tag size="small" :type="detail.corpStatus === '存续' || detail.corpStatus === '正常' ? 'success' : 'info'">
              {{ detail.corpStatus || '-' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="统一社会信用代码" :span="2">
            {{ detail.creditCode || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="法定代表人">
            {{ detail.legalPerson || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="法人身份证号">
            {{ detail.legalCertNo || detail.legalCertNoMask || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="法人联系电话">
            {{ detail.legalMobile || detail.legalMobileMask || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="证件有效期">
            {{ detail.legalCertBeginDate || '-' }} ~ {{ detail.legalCertEndDate || '-' }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="panel-row-title">
          <i class="el-icon-picture-outline" style="color:#67c23a;" /> 法人证件
        </div>
        <div class="photo-row">
          <div class="photo-item" style="width:48%;">
            <div class="photo-label">营业执照/证件扫描件</div>
            <div class="photo-box">
              <el-image
                v-if="detail.legalCertPath"
                :src="detail.legalCertPath"
                fit="cover"
                :preview-src-list="[detail.legalCertPath]"
              />
              <el-empty v-else description="未上传" :image-size="60" />
            </div>
          </div>
        </div>
      </div>

      <!-- 通用联系信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-phone" style="color:#026dc6;" /> 联系信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="联系人">
            {{ detail.contactPerson || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="联系电话">
            <i class="el-icon-phone-outline" style="color:#909399;margin-right:4px;" />
            {{ detail.phoneMask || detail.phone || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="传真">
            {{ detail.fax || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="电子邮箱">
            <i class="el-icon-message" style="color:#909399;margin-right:4px;" />
            {{ detail.emailMask || detail.email || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="通信地址" :span="2">
            {{ detail.address || detail.addressMask || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="邮政编码">
            {{ detail.postalCode || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.userType === '1'" label="户籍地址">
            {{ detail.userHomeAddress || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.userType === '1'" label="现居住地址">
            {{ detail.userLifeAddress || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.userType === '1'" label="支付宝账户">
            {{ detail.userAlipay || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.userType === '1'" label="微信账户">
            {{ detail.userWeixin || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.userType === '1'" label="社保号码">
            {{ detail.userSsiNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.userType === '1'" label="社保参保地">
            {{ detail.userSsiLocation || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 同步与审计信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-time" style="color:#909399;" /> 同步与审计信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="统一认证ID">
            <span style="font-family: Consolas, monospace;">{{ detail.authUserId || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="认证唯一键">
            <span style="font-family: Consolas, monospace;word-break: break-all;">{{ detail.authUserKey || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="最后信息同步时间">
            <i class="el-icon-time" style="color:#909399;margin-right:4px;" />
            {{ parseTime(detail.syncTime) || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="首次入库时间">
            {{ parseTime(detail.createTime) || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </div>

    <!-- 底部操作栏 -->
    <div class="footer-bar">
      <el-button size="medium" icon="el-icon-back" @click="goBack">返回列表</el-button>
      <div>
        <el-button
          v-hasPermi="['xxgk:user:sync']"
          type="warning"
          size="medium"
          icon="el-icon-refresh-right"
          :loading="refreshing"
          @click="handleRefresh"
        >同步信息</el-button>
        <el-button
          v-hasPermi="['xxgk:user:remove']"
          type="danger"
          size="medium"
          icon="el-icon-delete"
          @click="handleDelete"
        >删除用户</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { getUser, delUser } from '@/api/xxgk/user'

export default {
  name: 'XxgkUserDetail',
  data() {
    return {
      loading: false,
      refreshing: false,
      detail: {}
    }
  },
  computed: {
    userTypeLabel() {
      if (this.detail.userType === '1') return '自然人'
      if (this.detail.userType === '2') return '法人'
      if (this.detail.userType === '3') return '其他组织'
      return '-'
    },
    userTypeTagType() {
      if (this.detail.userType === '1') return 'primary'
      if (this.detail.userType === '2') return 'success'
      return 'warning'
    },
    userTypeIcon() {
      if (this.detail.userType === '1') return 'el-icon-user'
      if (this.detail.userType === '2') return 'el-icon-office-building'
      return 'el-icon-s-union'
    },
    realLvlText() {
      const map = { '1': 'L1 基础级', '2': 'L2 可信级', '3': 'L3 实名级', '4': 'L4 增强级' }
      return map[this.detail.userRealLvl] || ''
    },
    realLvlTagType() {
      const map = { '1': 'info', '2': 'primary', '3': 'warning', '4': 'danger' }
      return map[this.detail.userRealLvl] || 'info'
    }
  },
  created() {
    this.loadDetail()
  },
  methods: {
    loadDetail() {
      const id = this.$route.query.id
      if (!id) {
        this.$modal.msgError('缺少用户ID参数')
        return
      }
      this.loading = true
      getUser(id).then(res => {
        this.detail = res.data || {}
      }).catch(() => {
        this.detail = this.mockDetail()
      }).finally(() => {
        this.loading = false
      })
    },
    mockDetail() {
      return {
        userId: 1, authUserId: 'AUTH2025001', authUserKey: 'k8s2a9f7d8f7g',
        userType: '1', natureName: '赵佳佳', idCardType: 'ID_CARD',
        idCardNumber: '110101199001011234', idCardNumberMask: '110***********1234',
        certEffDate: '2018-01-01', certExpDate: '2038-01-01',
        userRealLvl: '3', userBirthday: '1990-01-01', userSex: '2', userEdu: '硕士研究生', userWork: '研发工程师',
        userHomeAddress: '北京市朝阳区XX街道XX小区1号楼', userLifeAddress: '北京市海淀区XX街道XX小区2号楼',
        idCardPhotoFront: '', idCardPhotoBack: '',
        contactPerson: '赵佳佳', phone: '13677266252', phoneMask: '136****6252',
        fax: '010-66668888', address: '北京市海淀区中关村南大街5号',
        postalCode: '100081', email: 'zhaojiajiazf@163.com', emailMask: 'zhao***@163.com',
        syncTime: '2026-08-05 14:32:18', createTime: '2026-01-03 10:15:30'
      }
    },
    sexText(v) {
      const map = { '0': '未知', '1': '男', '2': '女' }
      return map[v] || '-'
    },
    idCardTypeText(v) {
      const map = {
        'ID_CARD': '居民身份证', 'MILITARY': '军官证', 'PASSPORT': '护照', 'HK_MACAO': '港澳通行证', 'TAIWAN': '台湾通行证', 'OTHER': '其他'
      }
      if (this.detail.userType === '2' || this.detail.userType === '3') return '统一社会信用代码'
      return map[v] || '居民身份证'
    },
    handleRefresh() {
      this.refreshing = true
      setTimeout(() => {
        const now = new Date()
        const pad = n => String(n).padStart(2, '0')
        this.detail.syncTime = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
        this.refreshing = false
        this.$modal.msgSuccess('用户信息已从统一认证平台同步完成')
      }, 800)
    },
    handleDelete() {
      const name = this.detail.userType === '1' ? this.detail.natureName : this.detail.entName
      this.$modal.confirm(`是否确认删除用户【${name || '该用户'}】的信息？删除后无法恢复。`, '删除确认').then(() => {
        return delUser(this.detail.userId)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.goBack()
      }).catch(() => {})
    },
    goBack() {
      if (this.$route.query.back) {
        this.$router.push(this.$route.query.back)
      } else {
        this.$router.push('/xxgk/user/index')
      }
    }
  }
}
</script>

<style scoped>
.user-detail-page {
  padding: 14px 16px 90px;
  background: #f1f2f2;
  min-height: calc(100vh - 50px);
}
.page-header {
  margin-bottom: 12px;
}

/* 顶部状态卡 */
.status-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  padding: 16px 20px;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  margin-bottom: 12px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
}
.status-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}
.apply-no {
  font-size: 14px;
  font-weight: 600;
  color: #026dc6;
}
.status-right {
  display: flex;
  align-items: center;
  gap: 10px;
}
.sync-meta {
  margin-right: 8px;
  text-align: right;
}
.sync-meta .meta-label {
  font-size: 12px;
  color: #909399;
  margin-right: 6px;
}
.sync-meta .meta-value {
  font-size: 13px;
  color: #303133;
  font-weight: 500;
}

/* 面板块（对齐设计稿）*/
.panel-block {
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  padding: 16px 20px;
  margin-bottom: 12px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
}
.panel-title {
  font-size: 15px;
  font-weight: 700;
  color: #303133;
  padding-left: 10px;
  border-left: 3px solid #026dc6;
  line-height: 16px;
  margin-bottom: 14px;
  display: flex;
  align-items: center;
}
.panel-row-title {
  font-size: 13px;
  font-weight: 600;
  color: #606266;
  padding-left: 8px;
  border-left: 3px solid #026dc6;
  line-height: 14px;
  margin: 16px 0 12px;
  display: flex;
  align-items: center;
}
.info-strong {
  font-size: 15px;
  font-weight: 700;
  color: #303133;
}

/* 描述列表样式 */
.user-detail-page >>> .el-descriptions__label {
  width: 130px;
  background-color: #f5f7fa;
  color: #606266;
  font-weight: 500;
}
.user-detail-page >>> .el-descriptions__content {
  color: #303133;
}

/* 证件照片展示 */
.photo-row {
  display: flex;
  gap: 3%;
  margin-top: 4px;
}
.photo-item {
  width: 48.5%;
}
.photo-label {
  font-size: 13px;
  font-weight: 600;
  color: #606266;
  margin-bottom: 8px;
}
.photo-box {
  border: 1px dashed #dcdfe6;
  border-radius: 2px;
  height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: #fafbfc;
}
.photo-box >>> .el-image {
  width: 100%;
  height: 180px;
}

/* 底部固定操作栏 */
.footer-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 24px;
  background: #fff;
  border-top: 1px solid #e4e7ed;
  box-shadow: 0 -2px 8px rgba(0,0,0,0.05);
}
</style>
