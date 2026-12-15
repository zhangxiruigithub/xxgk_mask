<template>
  <div class="biz-oper-detail-page">
    <!-- 顶部面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/bizOper/index' }">操作日志</el-breadcrumb-item>
        <el-breadcrumb-item>日志详情</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 顶部状态卡 -->
    <div v-loading="loading" class="status-card">
      <div class="status-left">
        <!-- 20261122 操作类型改用 status_event 字典渲染，未命中由 showValue 兜底显示裸码 -->
        <dict-tag :options="dict.type.status_event" :value="detail.operType" />
        <span class="apply-no" style="margin-left:12px;">
          <i class="el-icon-document" style="margin-right:4px;color:#909399;" />
          {{ detail.applyNo || '-' }}
        </span>
        <el-tag v-if="detail.operCategoryLabel" size="small" type="info" plain style="margin-left:10px;">
          {{ detail.operCategoryLabel }}
        </el-tag>
      </div>
      <div class="status-right">
        <div class="oper-meta">
          <span class="meta-label">操作时间</span>
          <span class="meta-value">{{ detail.operAt || '-' }}</span>
        </div>
        <el-button size="mini" icon="el-icon-back" @click="goBack">返回</el-button>
      </div>
    </div>

    <div v-loading="loading">
      <!-- 状态变更信息 -->
      <div v-if="detail.beforeStatus || detail.afterStatus" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-sort" style="color:#026dc6;" /> 状态变更
        </div>
        <div class="status-flow">
          <div class="status-node">
            <div class="status-label">操作前状态</div>
            <!-- 20261122 状态变更改用 inner_status 字典渲染，与列表页对齐；未命中由 showValue 兜底显示裸码 -->
            <dict-tag :options="dict.type.inner_status" :value="detail.beforeStatus" />
          </div>
          <div class="status-arrow">
            <i class="el-icon-right" />
          </div>
          <div class="status-node">
            <div class="status-label">操作后状态</div>
            <dict-tag :options="dict.type.inner_status" :value="detail.afterStatus" />
          </div>
        </div>
      </div>

      <!-- 操作详情 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-document" style="color:#409EFF;" /> 操作详情
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="操作类型">
            <!-- 20261122 操作类型改用 status_event 字典渲染，未命中由 showValue 兜底显示裸码 -->
            <dict-tag :options="dict.type.status_event" :value="detail.operType" />
          </el-descriptions-item>
          <el-descriptions-item label="操作大类">
            {{ detail.operCategoryLabel || detail.operCategory || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="申请单号">
            <el-link type="primary" :underline="false" @click="goWorkbench">
              <i class="el-icon-document" style="margin-right:3px;" />{{ detail.applyNo || '-' }}
            </el-link>
          </el-descriptions-item>
          <el-descriptions-item label="办理单号">
            {{ detail.orderNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="操作人ID">
            <span style="font-family: Consolas, monospace;">{{ detail.operUserId || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="操作人姓名">
            <i class="el-icon-user" style="color:#909399;margin-right:4px;" />{{ detail.operUserName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="操作时间">
            <i class="el-icon-time" style="color:#909399;margin-right:4px;" />{{ detail.operAt || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="显示标记">
            <el-tag v-if="detail.displayFlg === 1" type="success" size="small">显示</el-tag>
            <el-tag v-else type="info" size="small">隐藏</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 文件信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-folder-opened" style="color:#67c23a;" /> 文件信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="是否需上传文件">
            <el-tag v-if="detail.fileRequired === 1" type="warning" size="small">需要上传</el-tag>
            <el-tag v-else type="info" size="small">无需上传</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="文件状态">
            <el-tag v-if="detail.fileStatus === 'UPLOADED'" type="success" size="small">
              <i class="el-icon-circle-check" /> 已上传
            </el-tag>
            <el-tag v-else-if="detail.fileStatus === 'NOT_UPLOADED'" type="danger" size="small">
              <i class="el-icon-circle-close" /> 未上传
            </el-tag>
            <el-tag v-else-if="detail.fileStatus === 'PENDING'" type="warning" size="small">
              <i class="el-icon-loading" /> 待审核
            </el-tag>
            <el-tag v-else type="info" size="small">无需上传</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 备注信息 -->
      <div v-if="detail.remark" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-chat-line-square" style="color:#e6a23c;" /> 操作备注
        </div>
        <div class="remark-box">{{ detail.remark }}</div>
      </div>

      <!-- 业务扩展字段 -->
      <div v-if="detail.bizColumn1 || detail.bizColumn2 || detail.bizColumn3" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-s-operation" style="color:#909399;" /> 业务扩展信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item v-if="detail.bizColumn1" label="业务字段1">
            {{ detail.bizColumn1 }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.bizColumn2" label="业务字段2">
            {{ detail.bizColumn2 }}
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.bizColumn3" label="业务字段3">
            {{ detail.bizColumn3 }}
          </el-descriptions-item>
        </el-descriptions>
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
          <el-descriptions-item label="更新时间">
            {{ detail.updateTime || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </div>

    <!-- 底部操作栏 -->
    <div class="footer-bar">
      <el-button size="medium" icon="el-icon-back" @click="goBack">返回列表</el-button>
      <div>
        <el-button
          v-hasPermi="['xxgk:bizOper:remove']"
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
import { getBizOper, delBizOper } from '@/api/xxgk/bizOper'

export default {
  name: 'XxgkBizOperDetail',
  // 20261122 操作类型用 status_event、状态变更用 inner_status（与列表页 index.vue 对齐）
  dicts: ['status_event', 'inner_status'],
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
      getBizOper(id).then(res => {
        this.detail = res.data || {}
      }).catch(() => {
        this.detail = this.mockDetail()
      }).finally(() => {
        this.loading = false
      })
    },
    mockDetail() {
      return {
        id: 1,
        applyNo: 'ZXSQ-20260618-JSUSH',
        orderNo: '公开办字〔2026〕1001号',
        // 20261122 operType 展示交给前端 status_event 字典，兜底数据删除 operTypeLabel 等装饰字段并对齐后端枚举值
        operType: 'TRANSFER_OA',
        operCategory: 'OA_BIND',
        operCategoryLabel: '关联OA信息',
        // 20261122 兜底状态值对齐后端现行枚举（初审已删，用 ACCEPTED→PROCESSING，均命中 inner_status 字典）
        beforeStatus: 'ACCEPTED',
        afterStatus: 'PROCESSING',
        operAt: '2026-06-19 14:05:17',
        operUserId: 'admin',
        operUserName: '系统管理员',
        remark: '关联OA信息：公开文书号 公开2026005，办件司局 反垄断局，OA工单号 OA-2026-00512',
        fileRequired: 0,
        fileStatus: 'NOT_REQUIRED',
        displayFlg: 1,
        bizColumn1: '{"PUBLIC_DOC_NO":"公开2026005","ASSIGN_DEPT":"反垄断局","OA_TASK_ID":"OA-2026-00512"}',
        bizColumn2: '反垄断局',
        bizColumn3: 'OA-2026-00512',
        deletedFlg: 0,
        createTime: '2026-06-19 14:05:17',
        updateTime: '2026-06-19 14:05:17'
      }
    },
    goWorkbench() {
      if (this.detail.applyNo) {
        this.$router.push({ path: '/xxgk/workbench/index', query: { applyNo: this.detail.applyNo }})
      }
    },
    handleDelete() {
      this.$modal.confirm('是否确认删除该操作日志记录？删除后无法恢复。', '删除确认').then(() => {
        return delBizOper(this.detail.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.goBack()
      }).catch(() => {})
    },
    goBack() {
      if (this.$route.query.back) {
        this.$router.push(this.$route.query.back)
      } else {
        this.$router.push('/xxgk/bizOper/index')
      }
    }
  }
}
</script>

<style scoped>
.biz-oper-detail-page {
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
.biz-oper-detail-page >>> .el-descriptions__label {
  width: 130px;
  background-color: #f5f7fa;
  color: #606266;
  font-weight: 500;
}
.biz-oper-detail-page >>> .el-descriptions__content {
  color: #303133;
}

/* 状态变更流程图 */
.status-flow {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 40px;
  padding: 20px 0;
}
.status-node {
  text-align: center;
}
.status-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 10px;
}
.status-arrow {
  font-size: 28px;
  color: #026dc6;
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
  padding: 10px 24px;
  background: #fff;
  border-top: 1px solid #e4e7ed;
  box-shadow: 0 -2px 8px rgba(0,0,0,0.05);
}
</style>
