<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="false" label-width="100px" class="search-form">
      <!-- 搜索条件（20261122 条件筛选调整：申请单号/办理单号合并为一个查询框，去掉文件状态、操作大类筛选） -->
      <el-row :gutter="10" class="search-row">
        <el-col :span="6">
          <el-form-item label="申请/办理单号" prop="applyNoOrOrderNo">
            <el-input
              v-model="queryParams.applyNoOrOrderNo"
              placeholder="请输入申请单号或办理单号"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="操作类型" prop="operType">
            <el-select v-model="queryParams.operType" placeholder="请选择操作类型" clearable style="width: 100%">
              <!-- 20261122 操作类型筛选项从 status_event 字典取，与后端 operType 值域对齐 -->
              <el-option v-for="dict in dict.type.status_event" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="操作人" prop="operUserName">
            <el-input
              v-model="queryParams.operUserName"
              placeholder="请输入操作人姓名"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="操作时间">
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
      <el-row :gutter="10" class="search-row">
        <el-col :span="24">
          <el-form-item label-width="0" class="search-buttons">
            <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <!-- 查询结果统计 -->
    <div class="result-bar">
      <span class="result-title">操作日志</span>
      <span class="result-count">找到 <b>{{ total }}</b> 条相关结果</span>
      <el-button
        v-hasPermi="['xxgk:bizOper:remove']"
        type="danger"
        plain
        size="mini"
        icon="el-icon-delete"
        :disabled="multiple"
        style="margin-left:auto;"
        @click="handleBatchDelete"
      >批量删除</el-button>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="operList" border stripe @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="45" align="center" />
      <el-table-column label="编号" type="index" width="70" align="center">
        <template slot-scope="scope">
          <span>{{ String((queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1).padStart(3, '0') }}</span>
        </template>
      </el-table-column>
      <!-- 20261122 操作类型改用 status_event 字典渲染：后端 operType 写入源即 StatusEventEnum.code，未命中由 showValue 兜底显示裸码 -->
      <el-table-column label="操作类型" align="center" prop="operType" width="130">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.status_event" :value="scope.row.operType" />
        </template>
      </el-table-column>
      <el-table-column label="申请单号|办理单号" align="center" prop="applyNo" width="180" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <el-link type="primary" :underline="false" @click="handleDetail(scope.row)">
            <i class="el-icon-document" style="margin-right:3px;" />{{ scope.row.applyNo || '-' }} <br> {{ scope.row.orderNo || '-' }}
          </el-link>
        </template>
      </el-table-column>
      <!-- 20261122 状态变更改用 inner_status 字典渲染：dict-tag 未命中字典项时 showValue 默认显示裸码，与原本地 map 兜底行为一致 -->
      <el-table-column label="状态变更" align="center" width="300">
        <template slot-scope="scope">
          <div v-if="scope.row.beforeStatus || scope.row.afterStatus" class="status-change">
            <dict-tag :options="dict.type.inner_status" :value="scope.row.beforeStatus" />
            <i class="el-icon-right" style="color:#909399;margin:0 4px;" />
            <dict-tag :options="dict.type.inner_status" :value="scope.row.afterStatus" />
          </div>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作人" align="center" prop="operUserName" width="120" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <i class="el-icon-user" style="color:#909399;margin-right:3px;" />{{ scope.row.operUserName || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作时间" align="center" prop="operAt" width="170">
        <template slot-scope="scope">
          <i class="el-icon-time" style="color:#909399;margin-right:4px;" />{{ scope.row.operAt || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="文件状态" align="center" prop="fileStatus" width="110">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.fileStatus === 'UPLOADED'" type="success" size="mini">已上传</el-tag>
          <el-tag v-else-if="scope.row.fileStatus === 'NOT_UPLOADED'" type="danger" size="mini">未上传</el-tag>
          <el-tag v-else-if="scope.row.fileStatus === 'PENDING'" type="warning" size="mini">待审核</el-tag>
          <el-tag v-else size="mini" type="info">无需上传</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" align="center" prop="remark" min-width="200" :show-overflow-tooltip="true">
        <template slot-scope="scope">{{ scope.row.remark || '-' }}</template>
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
import { listBizOper, delBizOper } from '@/api/xxgk/bizOper'

export default {
  name: 'XxgkBizOper',
  // 20261122 状态变更列用 inner_status；操作类型列/筛选用 status_event（对应 StatusEventEnum，即后端 operType 写入源）
  dicts: ['inner_status', 'status_event'],
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      operList: [],
      ids: [],
      single: true,
      multiple: true,
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        // 20261122 申请单号/办理单号合并查询框入参（后端 APPLY_NO/ORDER_NO 任一模糊命中）
        applyNoOrOrderNo: null,
        operType: null,
        operUserName: null
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      const params = this.addDateRange(this.queryParams, this.dateRange, 'OperAt')
      listBizOper(params).then(res => {
        this.operList = res.rows || []
        this.total = res.total || 0
      }).catch(() => {
        this.operList = []
        this.total = 0
      }).finally(() => {
        this.loading = false
      })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.dateRange = []
      this.resetForm('queryForm')
      this.queryParams.applyNoOrOrderNo = null
      this.queryParams.operType = null
      this.queryParams.operUserName = null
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
        path: '/xxgk/bizOper/detail',
        query: { id: row.id, back: this.$route.fullPath }
      })
    },
    handleDelete(row) {
      this.$modal.confirm(`是否确认删除该操作日志记录？删除后无法恢复。`, '删除确认').then(() => {
        return delBizOper(row.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()
      }).catch(() => {})
    },
    handleBatchDelete() {
      if (this.ids.length === 0) return
      this.$modal.confirm(`是否确认删除选中的 ${this.ids.length} 条操作日志记录？`, '批量删除确认').then(() => {
        return delBizOper(this.ids.join(','))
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
  padding: 8px 12px;
  background: #fff;
  border-radius: 2px;
  margin-bottom: 9px;
  font-size: 14px;
  font-weight: 700;
  color: #333;
  border: 1px solid #e8e8e8;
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
.app-container >>> .el-table,
.app-container /deep/ .el-table {
  border-radius: 2px;
  border: 1px solid #e8e8e8;
}
.app-container >>> .el-table th,
.app-container /deep/ .el-table th {
  background-color: #f5f7fa;
  color: #333;
  font-weight: 700;
  font-size: 13px;
}
.app-container >>> .el-table--striped .el-table__body tr.el-table__row--striped td,
.app-container /deep/ .el-table--striped .el-table__body tr.el-table__row--striped td {
  background: #fafbfc;
}
.app-container >>> .el-table td,
.app-container /deep/ .el-table td {
  font-size: 13px;
  color: #606266;
}

/* 状态变更展示 */
.status-change {
  display: flex;
  align-items: center;
  justify-content: center;
}
/* 20261122 状态变更改用 dict-tag 渲染，压回 mini 尺寸与原页面保持一致 */
.status-change /deep/ .el-tag {
  font-size: 12px;
  line-height: 18px;
  padding: 0 5px;
  height: 20px;
}
</style>
