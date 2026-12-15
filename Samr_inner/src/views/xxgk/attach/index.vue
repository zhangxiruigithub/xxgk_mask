<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="false" label-width="90px" class="search-form">
      <!-- 第一行搜索条件 -->
      <el-row :gutter="10" class="search-row">
        <el-col :span="6">
          <el-form-item label="关键字" prop="keyword">
            <el-input
              v-model="queryParams.keyword"
              placeholder="文件名/申请单号/对象ID"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="申请单号" prop="applyNo">
            <el-input
              v-model="queryParams.applyNo"
              placeholder="请输入申请单号"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="办理单号" prop="orderNo">
            <el-input
              v-model="queryParams.orderNo"
              placeholder="请输入办理单号"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="附件类型" prop="attachType">
            <el-select v-model="queryParams.attachType" placeholder="请选择附件类型" clearable style="width: 100%">
              <el-option v-for="dict in dict.type.attach_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <!-- 第二行搜索条件 -->
      <el-row :gutter="10" class="search-row">
        <el-col :span="6">
          <el-form-item label="附件来源" prop="attachSource">
            <el-select v-model="queryParams.attachSource" placeholder="请选择附件来源" clearable style="width: 100%">
              <el-option v-for="item in attachSourceOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="上传状态" prop="uploadStatus">
            <el-select v-model="queryParams.uploadStatus" placeholder="请选择上传状态" clearable style="width: 100%">
              <el-option v-for="item in uploadStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="显示标记" prop="displayFlg">
            <el-select v-model="queryParams.displayFlg" placeholder="请选择显示标记" clearable style="width: 100%">
              <el-option label="显示" :value="1" />
              <el-option label="隐藏" :value="0" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="创建时间">
            <el-date-picker
              v-model="dateRange"
              style="width: 100%"
              value-format="yyyy-MM-dd"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <!-- 第三行操作按钮 -->
      <el-row :gutter="10" class="search-row">
        <el-col :span="24" class="search-buttons">
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
        </el-col>
      </el-row>
    </el-form>

    <!-- 查询结果统计 -->
    <div class="result-bar">
      <div class="result-left">
        <span class="result-title">附件管理</span>
        <span class="result-count">找到 <b>{{ total }}</b> 条相关结果</span>
      </div>
      <div class="result-right">
        <el-button
          v-hasPermi="['xxgk:attach:remove']"
          type="danger"
          plain
          size="mini"
          icon="el-icon-delete"
          :disabled="multiple"
          @click="handleBatchDelete"
        >批量删除</el-button>
      </div>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="attachList" border stripe @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="45" align="center" />
      <el-table-column label="编号" type="index" width="70" align="center">
        <template slot-scope="scope">
          <span>{{ String((queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1).padStart(3, '0') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="附件类型" align="center" prop="attachType" width="130">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.attach_type" :value="scope.row.attachType" />
        </template>
      </el-table-column>
      <el-table-column label="文件名" align="left" prop="fileName" min-width="200" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <el-link type="primary" :underline="false" @click="handleDetail(scope.row)">
            <i :class="getFileIcon(scope.row.fileExt)" style="margin-right:4px;" />{{ scope.row.fileName }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column label="大小" align="center" prop="fileSizeText" width="100">
        <template slot-scope="scope">
          <span style="font-family: Consolas, monospace;font-size:12px;">{{ scope.row.fileSizeText }}</span>
        </template>
      </el-table-column>
      <el-table-column label="申请单号" align="center" prop="applyNo" width="170" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <span v-if="scope.row.applyNo">{{ scope.row.applyNo }}</span>
          <span v-else style="color:#c0c4cc;">-</span>
        </template>
      </el-table-column>
      <el-table-column label="办理单号" align="center" prop="orderNo" width="170" :show-overflow-tooltip="true">
        <template slot-scope="scope">{{ scope.row.orderNo || '-' }}</template>
      </el-table-column>
      <el-table-column label="来源" align="center" prop="attachSource" width="110">
        <template slot-scope="scope">{{ getAttachSourceLabel(scope.row.attachSource) }}</template>
      </el-table-column>
      <el-table-column label="上传状态" align="center" prop="uploadStatus" width="100">
        <template slot-scope="scope">
          <el-tag :type="getUploadStatusTag(scope.row.uploadStatus)" size="mini" effect="plain">
            <i v-if="scope.row.uploadStatus === 1" class="el-icon-circle-check" style="margin-right:2px;" />
            <i v-else-if="scope.row.uploadStatus === 2" class="el-icon-circle-close" style="margin-right:2px;" />
            <i v-else-if="scope.row.uploadStatus === 0" class="el-icon-time" style="margin-right:2px;" />
            {{ getUploadStatusLabel(scope.row.uploadStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="下载" align="center" prop="downloadCount" width="80">
        <template slot-scope="scope">
          <span style="font-family: Consolas, monospace;">{{ scope.row.downloadCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="显示" align="center" prop="displayFlg" width="80">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.displayFlg === 1" type="success" size="mini">显示</el-tag>
          <el-tag v-else type="info" size="mini">隐藏</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="170">
        <template slot-scope="scope">
          <i class="el-icon-time" style="color:#909399;margin-right:4px;" />{{ scope.row.createTime || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="170" fixed="right">
        <template slot-scope="scope">
          <el-button
            v-hasPermi="['xxgk:attach:query']"
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleDetail(scope.row)"
          >查看</el-button>
          <el-button
            v-hasPermi="['xxgk:attach:download']"
            size="mini"
            type="text"
            icon="el-icon-download"
            :disabled="scope.row.uploadStatus !== 1"
            @click="handleDownload(scope.row)"
          >下载</el-button>
          <el-button
            v-hasPermi="['xxgk:attach:remove']"
            size="mini"
            type="text"
            icon="el-icon-delete"
            style="color:#f56c6c;"
            @click="handleDelete(scope.row)"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script>
import { listAttach, delAttach, downloadAttach } from '@/api/xxgk/attach'

export default {
  name: 'XxgkAttach',
  dicts: ['attach_type'],
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      attachList: [],
      ids: [],
      single: true,
      multiple: true,
      dateRange: [],
      // 附件类型：接入数据字典 attach_type（生产枚举 AttachTypeEnum 一致）
      // 附件来源、上传状态：目前 SQL 字典中未收录，继续前端映射
      attachSourceOptions: [
        { label: '申请人上传', value: 'APPLICANT' },
        { label: '办件人上传', value: 'HANDLER' },
        { label: '系统生成', value: 'SYSTEM' }
      ],
      uploadStatusOptions: [
        { label: '待上传', value: 0 },
        { label: '已上传', value: 1 },
        { label: '上传失败', value: 2 }
      ],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        keyword: null,
        applyNo: null,
        orderNo: null,
        attachType: null,
        attachSource: null,
        uploadStatus: null,
        displayFlg: null
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    // 附件来源映射（对应 AttachSourceEnum：APPLICANT/HANDLER/SYSTEM）
    getAttachSourceLabel(v) {
      const m = { APPLICANT: '申请人上传', HANDLER: '办件人上传', SYSTEM: '系统生成' }
      return m[v] || v || '-'
    },
    // 上传状态映射（对应 XxgkAttach.uploadStatus：0待上传 / 1已上传 / 2上传失败）
    getUploadStatusLabel(v) {
      const m = { 0: '待上传', 1: '已上传', 2: '上传失败' }
      return m[v] != null ? m[v] : (v == null ? '-' : v)
    },
    getUploadStatusTag(v) {
      const m = { 0: 'warning', 1: 'success', 2: 'danger' }
      return m[v] || 'info'
    },
    getList() {
      this.loading = true
      const params = this.addDateRange(this.queryParams, this.dateRange, 'CreateTime')
      listAttach(params).then(res => {
        this.attachList = res.rows || []
        this.total = res.total || 0
      }).catch(() => {
        this.attachList = []
        this.total = 0
      }).finally(() => {
        this.loading = false
      })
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
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.dateRange = []
      this.resetForm('queryForm')
      this.queryParams.keyword = null
      this.queryParams.applyNo = null
      this.queryParams.orderNo = null
      this.queryParams.attachType = null
      this.queryParams.attachSource = null
      this.queryParams.uploadStatus = null
      this.queryParams.displayFlg = null
      this.queryParams.pageNum = 1
      this.getList()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleDetail(row) {
      this.$router.push({
        path: '/xxgk/attach/detail',
        query: { id: row.id, back: this.$route.fullPath }
      })
    },
    handleDownload(row) {
      downloadAttach(row.id).then(() => {
        this.$modal.msgSuccess('下载成功')
        this.getList()
      }).catch(() => {
        this.$modal.msgError('下载失败')
      })
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除该附件记录？删除后无法恢复。', '删除确认').then(() => {
        return delAttach(row.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()
      }).catch(() => {})
    },
    handleBatchDelete() {
      if (this.ids.length === 0) return
      this.$modal.confirm(`是否确认删除选中的 ${this.ids.length} 条附件记录？`, '批量删除确认').then(() => {
        return delAttach(this.ids.join(','))
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
/* ===== 搜索表单 ===== */
.search-form {
  background: #fff;
  padding: 14px 16px 6px;
  border-radius: 2px;
  margin-bottom: 9px;
  border: 1px solid #e8e8e8;
}
.search-row {
  margin-bottom: 8px;
}
.search-row:last-child {
  margin-bottom: 0;
}
.search-buttons {
  text-align: right;
}
.search-buttons .el-form-item__content {
  margin-left: 0 !important;
}
.search-form .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
  border-radius: 5px;
}
.search-form .el-button--default {
  background-color: #fff;
  border: 1px solid #026dc6;
  color: #026dc6;
  border-radius: 5px;
}

/* ===== 查询结果栏 ===== */
.result-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: #fff;
  border-radius: 2px;
  margin-bottom: 9px;
  font-size: 14px;
  font-weight: 700;
  color: #333;
  border: 1px solid #e8e8e8;
}
.result-left {
  display: flex;
  align-items: center;
}
.result-right {
  display: flex;
  align-items: center;
}
.result-title {
  padding-left: 8px;
  border-left: 3px solid #026dc6;
  line-height: 16px;
}
.result-count {
  margin-left: 12px;
  color: #606266;
  font-weight: 400;
}
.result-count b {
  color: #ff0000;
  font-weight: 700;
}

/* ===== 数据表格 ===== */
::v-deep .app-container .el-table {
  border-radius: 2px;
  border: 1px solid #e8e8e8;
}
::v-deep .app-container .el-table th {
  background-color: #f5f7fa;
  color: #333;
  font-weight: 700;
  font-size: 13px;
}
::v-deep .app-container .el-table--striped .el-table__body tr.el-table__row--striped td {
  background: #fafbfc;
}
::v-deep .app-container .el-table td {
  font-size: 13px;
  color: #606266;
}
</style>
