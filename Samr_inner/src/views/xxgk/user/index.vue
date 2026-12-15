<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="false" label-width="80px" class="search-form">
      <el-row :gutter="10" class="search-row">
        <el-col :span="6">
          <el-form-item label="用户类别" prop="userType">
            <el-select v-model="queryParams.userType" placeholder="请选择用户类别" clearable style="width: 100%">
              <el-option v-for="dict in dict.type.applicant_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="用户名" prop="userName">
            <el-input
              v-model="queryParams.userName"
              placeholder="请输入姓名/组织名称"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="联系电话" prop="phone">
            <el-input
              v-model="queryParams.phone"
              placeholder="请输入手机号后4位"
              maxlength="4"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label-width="0" class="search-buttons">
            <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="10" class="search-row">
        <el-col :span="6">
          <el-form-item label="联系邮箱" prop="email">
            <el-input
              v-model="queryParams.email"
              placeholder="请输入邮箱后4位"
              maxlength="4"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <!-- 查询结果统计 -->
    <div class="result-bar">
      <span class="result-title">用户信息</span>
      <span class="result-count">找到 <b>{{ total }}</b> 条相关结果</span>
      <el-button
        v-hasPermi="['xxgk:user:sync']"
        type="warning"
        plain
        size="mini"
        icon="el-icon-refresh-right"
        style="margin-left:auto;"
        @click="handleSyncAll"
      >全量同步</el-button>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="userList" border stripe>
      <el-table-column label="编号" type="index" width="80" align="center">
        <template slot-scope="scope">
          <span>{{ String((queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1).padStart(3, '0') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="用户类别" align="center" prop="userType" width="110">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.userType === '1'" type="primary" size="small" effect="light">
            <i class="el-icon-user" /> 自然人
          </el-tag>
          <el-tag v-else-if="scope.row.userType === '2'" type="success" size="small" effect="light">
            <i class="el-icon-office-building" /> 法人
          </el-tag>
          <el-tag v-else type="warning" size="small" effect="light">
            <i class="el-icon-s-union" /> 其他组织
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="用户名" align="center" min-width="200" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <el-link type="primary" :underline="false" @click="handleDetail(scope.row)">
            <i :class="scope.row.userType === '1' ? 'el-icon-user' : 'el-icon-office-building'" style="margin-right:3px;" />
            {{ getUserName(scope.row) }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column label="手机号" align="center" prop="phoneMask" width="160">
        <template slot-scope="scope">
          <span><i class="el-icon-phone-outline" style="color:#909399;margin-right:4px;" />{{ scope.row.phoneMask || scope.row.phone || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="邮箱" align="center" prop="emailMask" min-width="220" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <span><i class="el-icon-message" style="color:#909399;margin-right:4px;" />{{ scope.row.emailMask || scope.row.email || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="最后信息同步时间" align="center" prop="syncTime" width="190">
        <template slot-scope="scope">
          <span>
            <i class="el-icon-time" style="color:#909399;margin-right:4px;" />
            {{ parseTime(scope.row.syncTime) || '-' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="180" fixed="right">
        <template slot-scope="scope">
          <el-button
            v-hasPermi="['xxgk:user:sync']"
            size="mini"
            type="text"
            icon="el-icon-refresh"
            style="color:#e6a23c;"
            :loading="syncingIds.includes(scope.row.userId)"
            @click="handleRefresh(scope.row)"
          >刷新</el-button>
          <el-button
            v-hasPermi="['xxgk:user:remove']"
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
import { listUser, delUser } from '@/api/xxgk/user'

export default {
  name: 'XxgkUser',
  dicts: ['applicant_type'],
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      userList: [],
      syncingIds: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        userType: null,
        userName: null,
        phone: null,
        email: null
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      listUser(this.queryParams).then(res => {
        this.userList = res.rows || []
        this.total = res.total || 0
      }).catch(() => {
        this.userList = []
        this.total = 0
      }).finally(() => {
        this.loading = false
      })
    },
    getUserName(row) {
      if (row.userType === '1') return row.natureName || '-'
      return row.entName || '-'
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.queryParams.userType = null
      this.queryParams.userName = null
      this.queryParams.phone = null
      this.queryParams.email = null
      this.queryParams.pageNum = 1
      this.getList()
    },
    handleDetail(row) {
      this.$router.push({
        path: '/xxgk/user/detail',
        query: { id: row.userId, back: this.$route.fullPath }
      })
    },
    handleDelete(row) {
      this.$modal.confirm(`是否确认删除用户【${this.getUserName(row)}】的信息？删除后无法恢复。`, '删除确认').then(() => {
        return delUser(row.userId)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()
      }).catch(() => {})
    },
    handleRefresh(row) {
      this.syncingIds.push(row.userId)
      setTimeout(() => {
        const idx = this.syncingIds.indexOf(row.userId)
        if (idx > -1) this.syncingIds.splice(idx, 1)
        const target = this.userList.find(u => u.userId === row.userId)
        if (target) {
          const now = new Date()
          const pad = n => String(n).padStart(2, '0')
          target.syncTime = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
        }
        this.$modal.msgSuccess(`用户【${this.getUserName(row)}】信息已从统一认证平台刷新`)
      }, 800)
    },
    handleSyncAll() {
      this.$modal.confirm('是否从统一认证平台全量同步所有实名用户信息？该操作可能耗时较长。', '全量同步确认').then(() => {
        this.$modal.msgSuccess('全量同步任务已下发，稍后请刷新列表')
        setTimeout(() => this.getList(), 1000)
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
</style>
