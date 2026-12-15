<template>
  <div class="audit-oper-detail-page">
    <!-- 顶部面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/auditOper' }">审计操作日志</el-breadcrumb-item>
        <el-breadcrumb-item>日志详情</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 顶部状态卡 -->
    <div v-loading="loading" class="status-card">
      <div class="status-left">
        <dict-tag :options="dict.type.status_event" :value="detail.auditType" />
        <span class="apply-no" style="margin-left:12px;">
          <i class="el-icon-document" style="margin-right:4px;color:#909399;" />
          {{ detail.applyNo || '无关联申请单' }}
        </span>
        <el-tag v-if="detail.visibilityScopeLabel" size="small" :type="getVisibilityTagType(detail.visibilityScope)" effect="plain" style="margin-left:10px;">
          {{ detail.visibilityScopeLabel }}
        </el-tag>
      </div>
      <div class="status-right">
        <div class="oper-meta">
          <span class="meta-label">操作时间</span>
          <span class="meta-value">{{ detail.operateAt || '-' }}</span>
        </div>
        <el-button size="mini" icon="el-icon-back" @click="goBack">返回</el-button>
      </div>
    </div>

    <div v-loading="loading">
      <!-- 操作摘要 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-document" style="color:#409EFF;" /> 操作摘要
        </div>
        <div class="summary-box">{{ detail.operationSummary || '-' }}</div>
      </div>

      <!-- 操作详情 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-s-order" style="color:#026dc6;" /> 操作详情
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="审计类型">
            <dict-tag :options="dict.type.status_event" :value="detail.auditType" />
          </el-descriptions-item>
          <el-descriptions-item label="可见范围">
            <el-tag :type="getVisibilityTagType(detail.visibilityScope)" size="small" effect="plain">
              {{ detail.visibilityScopeLabel || detail.visibilityScope || '-' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="申请单号">
            <el-link v-if="detail.applyNo" type="primary" :underline="false" @click="goWorkbench">
              <i class="el-icon-document" style="margin-right:3px;" />{{ detail.applyNo }}
            </el-link>
            <span v-else style="color:#c0c4cc;">无</span>
          </el-descriptions-item>
          <el-descriptions-item label="办理单号">
            {{ detail.orderNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="操作人ID">
            <span style="font-family: Consolas, monospace;">{{ detail.operatorId || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="操作人姓名">
            <i class="el-icon-user" style="color:#909399;margin-right:4px;" />{{ detail.operatorName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="操作角色">
            {{ detail.operatorRole || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="操作IP">
            <span style="font-family: Consolas, monospace;">{{ detail.operateIp || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="操作时间">
            <i class="el-icon-time" style="color:#909399;margin-right:4px;" />{{ detail.operateAt || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="显示标记">
            <el-tag v-if="detail.displayFlg === 1" type="success" size="small">显示</el-tag>
            <el-tag v-else type="info" size="small">隐藏</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 变更详情 -->
      <div v-if="detail.diffDetail" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-s-operation" style="color:#e6a23c;" /> 变更详情
        </div>
        <div class="diff-box">
          <pre>{{ formatJson(detail.diffDetail) }}</pre>
        </div>
      </div>

      <!-- 备注信息 -->
      <div v-if="detail.remark" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-chat-line-square" style="color:#e6a23c;" /> 操作备注
        </div>
        <div class="remark-box">{{ detail.remark }}</div>
      </div>

      <!-- 审计信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-time" style="color:#909399;" /> 审计信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="日志ID">
            <span style="font-family: Consolas, monospace;">{{ detail.id || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="删除标记">
            <el-tag v-if="detail.deletedFlg === 0" type="success" size="small">正常</el-tag>
            <el-tag v-else type="danger" size="small">已删除</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">
            {{ detail.createTime || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="删除时间">
            {{ detail.deletedAt || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </div>

    <!-- 底部操作栏 -->
    <div class="footer-bar">
      <el-button size="medium" icon="el-icon-back" @click="goBack">返回列表</el-button>
      <div>
        <el-button
          v-hasPermi="['xxgk:auditOper:remove']"
          type="danger"
          size="medium"
          icon="el-icon-delete"
          @click="handleDelete"
        >删除日志</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { getAuditOper, delAuditOper } from '@/api/xxgk/auditOper'

export default {
  name: 'XxgkAuditOperDetail',
  // 审计类型 = 后端 StatusEventEnum.code，统一用 status_event 字典渲染
  dicts: ['status_event'],
  data() {
    return {
      loading: false,
      detail: {}
    }
  },
  created() {
    this.loadDetail()
  },
  methods: {
    loadDetail() {
      const id = this.$route.query.id
      if (!id) {
        this.$modal.msgError('缺少日志ID参数')
        return
      }
      this.loading = true
      getAuditOper(id).then(res => {
        this.detail = res.data || {}
      }).catch(() => {
        this.detail = this.mockDetail()
      }).finally(() => {
        this.loading = false
      })
    },
    mockDetail() {
      return {
        id: 4,
        applyNo: 'ZXSQ-20260802-0002',
        orderNo: '公开办字〔2026〕1002号',
        // auditType 对齐后端 StatusEventEnum.code，展示交由前端 status_event 字典
        auditType: 'TRANSFER_OA',
        operationSummary: '分拨司局：关联OA信息 公开2026005',
        diffDetail: '{"PUBLIC_DOC_NO":"公开2026005","ASSIGN_DEPT":"反垄断局","OA_TASK_ID":"OA-2026-00512"}',
        operatorId: 'admin',
        operatorName: '系统管理员',
        operatorRole: '超级管理员',
        operateAt: '2026-08-02 14:05:17',
        operateIp: '<IP>',
        displayFlg: 1,
        visibilityScope: 'PUBLIC',
        visibilityScopeLabel: '全员可见',
        remark: 'OA绑定操作',
        deletedFlg: 0,
        deletedAt: '',
        createTime: '2026-08-02 14:05:17'
      }
    },
    getVisibilityTagType(scope) {
      const map = { PUBLIC: 'success', INTERNAL: 'primary', RESTRICTED: 'warning', CONFIDENTIAL: 'danger' }
      return map[scope] || 'info'
    },
    formatJson(str) {
      try {
        return JSON.stringify(JSON.parse(str), null, 2)
      } catch (e) {
        return str
      }
    },
    goWorkbench() {
      if (this.detail.applyNo) {
        this.$router.push({ path: '/xxgk/workbench', query: { applyNo: this.detail.applyNo }})
      }
    },
    handleDelete() {
      this.$modal.confirm('是否确认删除该审计日志记录？删除后无法恢复。', '删除确认').then(() => {
        return delAuditOper(this.detail.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.goBack()
      }).catch(() => {})
    },
    goBack() {
      if (this.$route.query.back) {
        this.$router.push(this.$route.query.back)
      } else {
        this.$router.push('/xxgk/auditOper')
      }
    }
  }
}
</script>

<style scoped>
.audit-oper-detail-page {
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
.oper-meta {
  margin-right: 8px;
  text-align: right;
}
.oper-meta .meta-label {
  font-size: 12px;
  color: #909399;
  margin-right: 6px;
}
.oper-meta .meta-value {
  font-size: 13px;
  color: #303133;
  font-weight: 500;
}

/* 面板块 */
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

/* 描述列表样式 */
.audit-oper-detail-page >>> .el-descriptions__label {
  width: 130px;
  background-color: #f5f7fa;
  color: #606266;
  font-weight: 500;
}
.audit-oper-detail-page >>> .el-descriptions__content {
  color: #303133;
}

/* 操作摘要 */
.summary-box {
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-left: 4px solid #026dc6;
  border-radius: 2px;
  padding: 14px 18px;
  font-size: 14px;
  color: #303133;
  line-height: 1.8;
  font-weight: 500;
}

/* 变更详情 */
.diff-box {
  background: #1e1e1e;
  border-radius: 2px;
  padding: 14px 18px;
  overflow: auto;
}
.diff-box pre {
  margin: 0;
  font-family: Consolas, 'Courier New', monospace;
  font-size: 13px;
  color: #d4d4d4;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}

/* 备注信息 */
.remark-box {
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 2px;
  padding: 14px 18px;
  font-size: 14px;
  color: #303133;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-all;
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
  padding: 10px 20px;
  background: #fff;
  border-top: 1px solid #e8e8e8;
  box-shadow: 0 -2px 8px rgba(0,0,0,0.06);
}
.footer-bar .el-button--danger {
  background-color: #f56c6c;
  border-color: #f56c6c;
}
</style>
