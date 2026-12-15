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
              placeholder="请输入操作摘要/申请单号/操作人/办理单号"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="审计类型" prop="auditType">
            <el-select v-model="queryParams.auditType" placeholder="请选择审计类型" clearable style="width: 100%">
              <el-option v-for="item in dict.type.status_event" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <!-- 第二行搜索条件 -->
      <el-row :gutter="10" class="search-row">
        <el-col :span="6">
          <el-form-item label="操作角色" prop="operatorRole">
            <el-select v-model="queryParams.operatorRole" placeholder="请选择操作角色" clearable style="width: 100%">
              <el-option label="超级管理员" value="超级管理员" />
              <el-option label="受理员" value="受理员" />
              <el-option label="审查员" value="审查员" />
              <el-option label="审批员" value="审批员" />
            </el-select>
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
        <span class="result-title">审计操作日志</span>
        <span class="result-count">找到 <b>{{ total }}</b> 条相关结果</span>
      </div>
      <div class="result-right">
        <el-button
          v-hasPermi="['xxgk:auditOper:remove']"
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
    <el-table v-loading="loading" :data="auditList" border stripe @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="45" align="center" />
      <el-table-column label="编号" type="index" width="70" align="center">
        <template slot-scope="scope">
          <span>{{ String((queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1).padStart(3, '0') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="审计类型" align="center" prop="auditType" width="140">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.status_event" :value="scope.row.auditType" />
        </template>
      </el-table-column>
      <el-table-column label="操作摘要" align="center" prop="operationSummary" min-width="240" :show-overflow-tooltip="true">
        <template slot-scope="scope">{{ scope.row.operationSummary || '-' }}</template>
      </el-table-column>
      <!-- 20261122 申请单号/办理单号合并为一列：优先申请单号，无则展示办理单号 -->
      <el-table-column label="申请/办理单号" align="center" prop="applyNo" width="200" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <el-link v-if="scope.row.applyNo" type="primary" :underline="false" @click="handleDetail(scope.row)">
            <i class="el-icon-document" style="margin-right:3px;" />{{ scope.row.applyNo }}
          </el-link>
          <span v-else-if="scope.row.orderNo">{{ scope.row.orderNo }}</span>
          <span v-else style="color:#c0c4cc;">-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作人" align="center" prop="operatorName" width="120" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <i class="el-icon-user" style="color:#909399;margin-right:3px;" />{{ scope.row.operatorName || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="角色" align="center" prop="operatorRole" width="110">
        <template slot-scope="scope">{{ scope.row.operatorRole || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作IP" align="center" prop="operateIp" width="130">
        <template slot-scope="scope">
          <span style="font-family: Consolas, monospace;font-size:12px;">{{ scope.row.operateIp || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作时间" align="center" prop="operateAt" width="170">
        <template slot-scope="scope">
          <i class="el-icon-time" style="color:#909399;margin-right:4px;" />{{ scope.row.operateAt || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="130" fixed="right">
        <template slot-scope="scope">
          <el-button
            v-hasPermi="['xxgk:auditOper:query']"
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleDetail(scope.row)"
          >查看</el-button>
          <el-button
            v-hasPermi="['xxgk:auditOper:remove']"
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
import { listAuditOper, delAuditOper } from '@/api/xxgk/auditOper'

export default {
  name: 'XxgkAuditOper',
  // 审计类型 = 后端 StatusEventEnum.code，统一用 status_event 字典渲染与筛选，不硬编码本地选项
  dicts: ['status_event'],
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      auditList: [],
      ids: [],
      single: true,
      multiple: true,
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        // 20261122 申请单号/办理单号/可见范围 独立筛选项已移除，合并进 keyword 模糊查询；操作人筛选项已移除
        keyword: null,
        auditType: null,
        operatorRole: null
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      const params = this.addDateRange(this.queryParams, this.dateRange, 'OperateAt')
      listAuditOper(params).then(res => {
        this.auditList = res.rows || []
        this.total = res.total || 0
      }).catch(() => {
        this.auditList = []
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
      // 20261122 申请单号/办理单号/可见范围 已并入 keyword，操作人筛选项已移除，resetQuery 同步收敛
      this.queryParams.keyword = null
      this.queryParams.auditType = null
      this.queryParams.operatorRole = null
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
        path: '/xxgk/auditOper/detail',
        query: { id: row.id, back: this.$route.fullPath }
      })
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除该审计日志记录？删除后无法恢复。', '删除确认').then(() => {
        return delAuditOper(row.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()
      }).catch(() => {})
    },
    handleBatchDelete() {
      if (this.ids.length === 0) return
      this.$modal.confirm(`是否确认删除选中的 ${this.ids.length} 条审计日志记录？`, '批量删除确认').then(() => {
        return delAuditOper(this.ids.join(','))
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
</style>
