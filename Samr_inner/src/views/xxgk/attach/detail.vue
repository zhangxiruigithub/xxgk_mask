<template>
  <div class="attach-detail-page">
    <!-- 顶部面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/attach' }">附件管理</el-breadcrumb-item>
        <el-breadcrumb-item>附件详情</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 顶部状态卡 -->
    <div v-loading="loading" class="status-card">
      <div class="status-left">
        <el-tag :type="detail.attachTypeTagType || 'info'" size="medium" effect="light">
          <i :class="detail.attachTypeIcon || 'el-icon-document'" style="margin-right:3px;" />
          {{ detail.attachTypeLabel || detail.attachType || '-' }}
        </el-tag>
        <span class="file-name">
          <i :class="getFileIcon(detail.fileExt)" style="margin-right:4px;color:#026dc6;" />
          {{ detail.fileName || '-' }}
        </span>
        <el-tag :type="detail.uploadStatusTagType || 'info'" size="small" effect="plain" style="margin-left:10px;">
          {{ detail.uploadStatusLabel || '未知' }}
        </el-tag>
      </div>
      <div class="status-right">
        <div class="oper-meta">
          <span class="meta-label">上传时间</span>
          <span class="meta-value">{{ detail.createTime || '-' }}</span>
        </div>
        <el-button size="mini" icon="el-icon-back" @click="goBack">返回</el-button>
      </div>
    </div>

    <div v-loading="loading">
      <!-- 文件预览 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-picture-outline" style="color:#409EFF;" /> 文件预览
        </div>
        <div class="preview-box">
          <div v-if="isImage(detail.fileExt) && detail.previewUrl" class="preview-img-wrap">
            <el-image
              :src="detail.previewUrl"
              fit="contain"
              style="max-width: 100%; max-height: 420px;"
              :preview-src-list="[detail.previewUrl]"
            >
              <div slot="error" class="image-error">
                <i class="el-icon-picture-outline" />
                <span>预览图加载失败</span>
              </div>
            </el-image>
          </div>
          <div v-else class="preview-placeholder">
            <i :class="getFileIcon(detail.fileExt)" />
            <div class="placeholder-name">{{ detail.fileName || '暂无文件' }}</div>
            <div class="placeholder-tip">
              {{ detail.fileExt ? ('.' + detail.fileExt + ' 文件') : '' }}
              <span v-if="detail.fileSizeText"> · {{ detail.fileSizeText }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 文件信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-document" style="color:#026dc6;" /> 文件信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="文件名">
            {{ detail.fileName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="文件大小">
            <span style="font-family: Consolas, monospace;">{{ detail.fileSizeText || '-' }}</span>
            <span v-if="detail.fileSize" style="color:#909399;font-size:12px;margin-left:6px;">
              ({{ detail.fileSize }} bytes)
            </span>
          </el-descriptions-item>
          <el-descriptions-item label="文件扩展名">
            <el-tag size="small" type="info" effect="plain">
              {{ detail.fileExt ? '.' + detail.fileExt : '-' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="内容类型">
            <span style="font-family: Consolas, monospace;font-size:12px;">{{ detail.contentType || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="页数">
            <span v-if="detail.pageCount" style="font-family: Consolas, monospace;">{{ detail.pageCount }} 页</span>
            <span v-else style="color:#c0c4cc;">无</span>
          </el-descriptions-item>
          <el-descriptions-item label="预览地址">
            <el-link v-if="detail.previewUrl" type="primary" :underline="false" :href="detail.previewUrl" target="_blank">
              <i class="el-icon-link" style="margin-right:3px;" />{{ detail.previewUrl }}
            </el-link>
            <span v-else style="color:#c0c4cc;">无</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 关联信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-connection" style="color:#409EFF;" /> 关联信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="附件类型">
            <el-tag :type="detail.attachTypeTagType || 'info'" size="small" effect="light">
              <i :class="detail.attachTypeIcon || 'el-icon-document'" style="margin-right:3px;" />
              {{ detail.attachTypeLabel || detail.attachType || '-' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="附件来源">
            {{ detail.attachSourceLabel || detail.attachSource || '-' }}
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
          <el-descriptions-item label="操作日志ID">
            <span v-if="detail.bizOperId" style="font-family: Consolas, monospace;">{{ detail.bizOperId }}</span>
            <span v-else style="color:#c0c4cc;">无</span>
          </el-descriptions-item>
          <el-descriptions-item label="对象ID">
            <span style="font-family: Consolas, monospace;">{{ detail.objectId || '-' }}</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 存储信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-box" style="color:#67c23a;" /> 存储信息
        </div>
        <el-descriptions :column="1" border size="medium">
          <el-descriptions-item label="存储桶ID">
            <span style="font-family: Consolas, monospace;">{{ detail.bucketId || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="对象键">
            <span style="font-family: Consolas, monospace;color:#026dc6;">{{ detail.objectKey || '-' }}</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 状态信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-s-operation" style="color:#e6a23c;" /> 状态信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="上传状态">
            <el-tag :type="detail.uploadStatusTagType || 'info'" size="small" effect="plain">
              <i v-if="detail.uploadStatus === 2" class="el-icon-circle-check" style="margin-right:2px;" />
              <i v-else-if="detail.uploadStatus === 3" class="el-icon-circle-close" style="margin-right:2px;" />
              <i v-else-if="detail.uploadStatus === 1" class="el-icon-loading" style="margin-right:2px;" />
              {{ detail.uploadStatusLabel || '未知' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="显示标记">
            <el-tag v-if="detail.displayFlg === 1" type="success" size="small">显示</el-tag>
            <el-tag v-else type="info" size="small">隐藏</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="下载次数">
            <span style="font-family: Consolas, monospace;font-weight:600;">{{ detail.downloadCount || 0 }}</span>
            <span style="color:#909399;font-size:12px;margin-left:4px;">次</span>
          </el-descriptions-item>
          <el-descriptions-item label="删除标记">
            <el-tag v-if="detail.deletedFlg === 0" type="success" size="small">正常</el-tag>
            <el-tag v-else type="danger" size="small">已删除</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 备注信息 -->
      <div v-if="detail.remark" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-chat-line-square" style="color:#e6a23c;" /> 备注
        </div>
        <div class="remark-box">{{ detail.remark }}</div>
      </div>

      <!-- 审计信息 -->
      <div class="panel-block">
        <div class="panel-title">
          <i class="el-icon-time" style="color:#909399;" /> 审计信息
        </div>
        <el-descriptions :column="2" border size="medium">
          <el-descriptions-item label="附件ID">
            <span style="font-family: Consolas, monospace;">{{ detail.id || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="创建人">
            <i class="el-icon-user" style="color:#909399;margin-right:4px;" />{{ detail.createBy || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">
            <i class="el-icon-time" style="color:#909399;margin-right:4px;" />{{ detail.createTime || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="更新人">
            <i class="el-icon-user" style="color:#909399;margin-right:4px;" />{{ detail.updateBy || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="更新时间">
            <i class="el-icon-time" style="color:#909399;margin-right:4px;" />{{ detail.updateTime || '-' }}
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
          v-hasPermi="['xxgk:attach:download']"
          type="primary"
          size="medium"
          icon="el-icon-download"
          :disabled="detail.uploadStatus !== 2"
          @click="handleDownload"
        >下载文件</el-button>
        <el-button
          v-hasPermi="['xxgk:attach:remove']"
          type="danger"
          size="medium"
          icon="el-icon-delete"
          @click="handleDelete"
        >删除附件</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { getAttach, delAttach, downloadAttach } from '@/api/xxgk/attach'

export default {
  name: 'XxgkAttachDetail',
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
        this.$modal.msgError('缺少附件ID参数')
        return
      }
      this.loading = true
      getAttach(id).then(res => {
        this.detail = res.data || {}
      }).catch(() => {
        this.detail = this.mockDetail()
      }).finally(() => {
        this.loading = false
      })
    },
    mockDetail() {
      return {
        id: 5,
        applyNo: 'ZXSQ-20260618-JSUSH',
        orderNo: '公开办字〔2026〕1001号',
        bizOperId: 7,
        bucketId: 'xxgk-attach-bucket',
        objectKey: '2026/07/05/delay_notice.docx',
        objectId: 'ATT20260705001',
        previewUrl: '',
        fileName: '延期通知书.docx',
        fileSize: 35840,
        fileSizeText: '35.0 KB',
        fileExt: 'docx',
        contentType: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        pageCount: 2,
        attachType: 'DELAY_DOC',
        attachTypeLabel: '延期文书',
        attachTypeTagType: 'warning',
        attachTypeIcon: 'el-icon-files',
        attachSource: 'ADMIN_UPLOAD',
        attachSourceLabel: '管理员上传',
        uploadStatus: 2,
        uploadStatusLabel: '上传成功',
        uploadStatusTagType: 'success',
        displayFlg: 1,
        downloadCount: 8,
        deletedFlg: 0,
        deletedAt: '',
        createBy: 'admin',
        createTime: '2026-07-05 10:15:00',
        updateBy: 'admin',
        updateTime: '2026-07-05 10:15:00',
        remark: '上传延期15天文书，生效日期 2026-07-05'
      }
    },
    isImage(ext) {
      return ['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes((ext || '').toLowerCase())
    },
    getFileIcon(ext) {
      const map = {
        pdf: 'el-icon-document',
        doc: 'el-icon-document',
        docx: 'el-icon-document',
        xls: 'el-icon-tickets',
        xlsx: 'el-icon-tickets',
        jpg: 'el-icon-picture',
        jpeg: 'el-icon-picture',
        png: 'el-icon-picture',
        gif: 'el-icon-picture',
        zip: 'el-icon-folder',
        rar: 'el-icon-folder',
        txt: 'el-icon-document-copy'
      }
      return map[(ext || '').toLowerCase()] || 'el-icon-document'
    },
    goWorkbench() {
      if (this.detail.applyNo) {
        this.$router.push({ path: '/xxgk/workbench', query: { applyNo: this.detail.applyNo }})
      }
    },
    handleDownload() {
      downloadAttach(this.detail.id).then(() => {
        this.$modal.msgSuccess('下载成功')
        this.loadDetail()
      }).catch(() => {
        this.$modal.msgError('下载失败')
      })
    },
    handleDelete() {
      this.$modal.confirm('是否确认删除该附件记录？删除后无法恢复。', '删除确认').then(() => {
        return delAttach(this.detail.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.goBack()
      }).catch(() => {})
    },
    goBack() {
      if (this.$route.query.back) {
        this.$router.push(this.$route.query.back)
      } else {
        this.$router.push('/xxgk/attach')
      }
    }
  }
}
</script>

<style scoped>
.attach-detail-page {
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
.file-name {
  font-size: 14px;
  font-weight: 600;
  color: #026dc6;
  margin-left: 12px;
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
.attach-detail-page >>> .el-descriptions__label {
  width: 130px;
  background-color: #f5f7fa;
  color: #606266;
  font-weight: 500;
}
.attach-detail-page >>> .el-descriptions__content {
  color: #303133;
}

/* 文件预览 */
.preview-box {
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 2px;
  padding: 20px;
  text-align: center;
}
.preview-img-wrap {
  display: flex;
  justify-content: center;
  align-items: center;
}
.image-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #c0c4cc;
  padding: 40px 0;
}
.image-error i {
  font-size: 48px;
  margin-bottom: 8px;
}
.preview-placeholder {
  padding: 50px 0;
  color: #909399;
}
.preview-placeholder i {
  font-size: 64px;
  color: #c0c4cc;
  margin-bottom: 14px;
}
.placeholder-name {
  font-size: 16px;
  font-weight: 600;
  color: #606266;
  margin-top: 8px;
}
.placeholder-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 6px;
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
.footer-bar .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
}
.footer-bar .el-button--danger {
  background-color: #f56c6c;
  border-color: #f56c6c;
}
</style>
