<template>
  <div class="app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>工作台首页</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 统计卡片区域 -->
    <div class="stat-row">
      <div
        v-for="item in statCards"
        :key="item.key"
        class="stat-card"
        :class="item.className"
        @click="handleStatClick(item.key)"
      >
        <div class="stat-info">
          <div class="stat-value">{{ statCounts[item.key] || 0 }}<span class="stat-unit">件</span></div>
          <div class="stat-label">{{ item.label }}</div>
        </div>
      </div>
    </div>

    <!-- 搜索区域 -->
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="false" label-width="0" class="search-form">
      <el-row :gutter="10" class="search-row">
        <!-- 关键字：模糊查询 申请人/申请编号/个人编号/内容摘要 -->
        <el-col :span="8">
          <el-form-item prop="keyword">
            <el-input
              v-model="queryParams.keyword"
              placeholder="申请人/申请编号/个人编号/内容摘要"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <!-- 状态 -->
        <el-col :span="4">
          <el-form-item prop="innerStatus">
            <el-select v-model="queryParams.innerStatus" placeholder="状态" clearable style="width: 100%">
              <el-option
                v-for="dict in dict.type.inner_status"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <!-- 提交日期 -->
        <el-col :span="8">
          <el-form-item>
            <el-date-picker
              v-model="dateRange"
              style="width: 100%"
              value-format="yyyy-MM-dd"
              type="daterange"
              range-separator="至"
              start-placeholder="开始"
              end-placeholder="结束"
            />
          </el-form-item>
        </el-col>
        <!-- 按钮 -->
        <el-col :span="4">
          <el-form-item class="search-buttons">
            <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <!-- 查询结果统计 -->
    <div class="result-bar">
      <div class="result-left">
        <span class="result-title">查询结果</span>
        <span class="result-count">找到 {{ total }} 条相关结果</span>
      </div>
      <div class="result-right">
        <el-button
          v-hasPermi="['xxgk:workbench:add']"
          type="primary"
          icon="el-icon-plus"
          size="small"
          @click="handleAdd"
        >新增申请单</el-button>
      </div>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="workbenchList" border stripe>
      <el-table-column label="序号" type="index" width="60" align="center">
        <template slot-scope="scope">
          <span>{{ String((queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1).padStart(2, '0') }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="columns[0].visible" label="个人编号/申请编号" align="center" prop="applyNo" width="180">
        <template slot-scope="scope">
          <el-link type="primary" :underline="false" @click="handleDetail(scope.row)">
            <div class="apply-no-line">{{ scope.row.userApplyNo || '-' }}</div>
            <div class="apply-no-line">{{ scope.row.applyNo || '-' }}</div>
          </el-link>
        </template>
      </el-table-column>
      <el-table-column v-if="columns[1].visible" label="申请人" align="center" prop="applicantName" :show-overflow-tooltip="true" width="120" />
      <el-table-column v-if="columns[2].visible" label="内容摘要" align="center" prop="applyContent" min-width="200">
        <template slot-scope="scope">
          <el-tooltip
            v-if="scope.row.applyContent && scope.row.applyContent.length > 50"
            :content="scope.row.applyContent"
            placement="top"
            effect="dark"
          >
            <span>{{ scope.row.applyContent.substring(0, 50) }}...</span>
          </el-tooltip>
          <span v-else>{{ scope.row.applyContent || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="columns[3].visible" label="当前状态" align="center" prop="innerStatus" width="140">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.inner_status" :value="scope.row.innerStatus" />
        </template>
      </el-table-column>
      <el-table-column v-if="columns[4].visible" label="提交日期" align="center" prop="applyAt" width="120">
        <template slot-scope="scope">
          <span>{{ parseDate(scope.row.applyAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="columns[5].visible" label="优先级" align="center" prop="procPriorityAgg" width="100">
        <template slot-scope="scope">
          <dict-tag v-if="scope.row.procPriorityAgg" :options="dict.type.priority" :value="scope.row.procPriorityAgg" />
          <span v-else style="color:#909399;">-</span>
        </template>
      </el-table-column>
      <el-table-column v-if="columns[6].visible" label="剩余时限" align="center" prop="remainDays" width="100">
        <template slot-scope="scope">
          <!-- null 或 非数值 显示 -- -->
          <span v-if="scope.row.remainDays == null || scope.row.remainDays === ''">--</span>
          <span v-else-if="!scope.row.applyStatus || scope.row.applyStatus === 'SUBMITTED'
                      || ['ANSWERED', 'FINISHED', 'REVOKED'].includes(scope.row.innerStatus)">-</span>
          <span v-else :class="{ 'text-danger': scope.row.remainDays <= 3 }">
            {{ scope.row.remainDays + '天' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column v-if="columns[7].visible" label="办结日期" align="center" width="120">
        <template slot-scope="scope">
          <span>{{ parseDate(scope.row.closeAt || scope.row.latestAnswerAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="150" fixed="right">
        <template slot-scope="scope">
          <el-button
            v-hasPermi="['xxgk:workbench:query']"
            size="mini"
            type="text"
            icon="el-icon-s-operation"
            @click="handleDetail(scope.row)"
          >处理</el-button>
          <!-- 仅录入中/草稿/需修改状态显示删除按钮（未进入正式办理的申请可删） -->
          <el-button
            v-if="['INPUT', 'DRAFT', 'NEED_MODIFY'].includes(scope.row.applyStatus)"
            v-hasPermi="['xxgk:apply:remove']"
            size="mini"
            type="text"
            icon="el-icon-delete"
            style="color: #f56c6c"
            @click="handleDelete(scope.row)"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

  </div>
</template>

<script>
import { listWorkbench, statWorkbench } from '@/api/xxgk/workbench'
import { delApply } from '@/api/xxgk/apply'

export default {
  name: 'Workbench',
  dicts: ['inner_status', 'priority', 'applicant_type', 'ent_type', 'apply_source', 'apply_info_format', 'answer_category', 'id_card_type', 'consult_status', 'supp_status'],
  data() {
    return {
      loading: true,
      ids: [],
      showSearch: true,
      total: 0,
      workbenchList: [],
      dateRange: [],
      // 统计卡片配置（6 张：待形式审查、办理中、即将超期、已超期、录入中、待补正）
      statCards: [
        { key: 'SUBMITTED',   label: '待形式审查', className: 'card-blue' },
        { key: 'PROCESSING',  label: '办理中',     className: 'card-blue' },
        { key: 'ABOUT_EXPIRE',label: '即将超期',   className: 'card-orange' },
        { key: 'EXPIRED',     label: '已超期',     className: 'card-red' },
        { key: 'INPUT',       label: '录入中',     className: 'card-blue' },
        { key: 'SUPPLEMENT',  label: '待补正',     className: 'card-blue' }
      ],
      // 统计卡片数量（6 张）
      statCounts: {
        SUBMITTED: 0,
        PROCESSING: 0,
        ABOUT_EXPIRE: 0,
        EXPIRED: 0,
        INPUT: 0,
        SUPPLEMENT: 0
      },
      // 列显隐配置（顺序：个人编号/申请编号→申请人→内容摘要→当前状态→提交日期→优先级(隐藏)→剩余时限→办结日期）
      columns: [
        { key: 'applyNo', label: '个人编号/申请编号', visible: true },
        { key: 'applicantName', label: '申请人', visible: true },
        { key: 'applyContent', label: '内容摘要', visible: true },
        { key: 'innerStatus', label: '当前状态', visible: true },
        { key: 'applyAt', label: '提交日期', visible: true },
        { key: 'procPriorityAgg', label: '优先级', visible: false },
        { key: 'remainDays', label: '剩余时限', visible: true },
        { key: 'answerAt', label: '办结日期', visible: true }
      ],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        keyword: null,
        innerStatus: null,
        applyStatus: null,
        procPriorityAgg: null,
        consultStatus: null,
        suppStatus: null
      }
    }
  },
  created() {
    // 首次加载：created + activated 都会触发，这里用 _ready 标记防双调
    this._ready = true
    this.getList()
  },
  // 系统框架 Layout 用 keep-alive 缓存页面，从 edit/delete 等操作返回时 created 不会再触发
  // activated 在每次组件被激活时都会执行，保证列表数据是最新的
  activated() {
    if (!this._ready) {
      this.getList()
    } else {
      this._ready = false
    }
  },
  computed: {},
  methods: {
    /** 查询台账列表 + 全量统计（并行，共享筛选条件） */
    getList() {
      this.loading = true
      const query = this.addDateRange(this.queryParams, this.dateRange, 'AcceptAt')
      Promise.all([
        listWorkbench(query),
        statWorkbench(query).catch(() => null)   // stat 接口挂了不影响列表
      ]).then(([listResp, statResp]) => {
        this.workbenchList = listResp.rows || []
        this.total = listResp.total || 0
        // 后端 stat 返回 AjaxResult 结构：{ code, msg, data: { INPUT:2, SUBMITTED:5, ABOUT_EXPIRE:3, EXPIRED:1, ... } }
        const raw = (statResp && statResp.data) ? statResp.data : {}
        this.statCounts = Object.assign({}, this._emptyStatCounts(), raw)
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    /** stat 接口失败时的兜底全 0（仅当前展示的 6 张卡片） */
    _emptyStatCounts() {
      return {
        SUBMITTED: 0, PROCESSING: 0, ABOUT_EXPIRE: 0,
        EXPIRED: 0, INPUT: 0, SUPPLEMENT: 0
      }
    },
    /** 统计卡片点击：6 张卡片 → 对应筛选条件 */
    handleStatClick(key) {
      this.resetQuery(false)
      if (key === 'SUPPLEMENT') {
        // 待补正：按 supp_status=PENDING 筛选
        this.queryParams.suppStatus = 'PENDING'
      } else {
        // 其余 5 张（SUBMITTED/PROCESSING/ABOUT_EXPIRE/EXPIRED/INPUT）：统一按 innerStatus 筛选
        this.queryParams.innerStatus = key
      }
      this.getList()
    },
    parseDate(time) {
      if (!time) return '-'
      return String(time).substring(0, 10)
    },
    /** 搜索 */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** 重置 */
    resetQuery(reload = true) {
      this.dateRange = []
      this.resetForm('queryForm')
      this.queryParams.innerStatus = null
      this.queryParams.applyStatus = null
      this.queryParams.procPriorityAgg = null
      this.queryParams.consultStatus = null
      this.queryParams.suppStatus = null
      if (reload !== false) {
        this.handleQuery()
      }
    },
    /** 新增申请单（跳转到新增选择页）*/
    handleAdd() {
      this.$router.push({
        path: '/xxgk/workbench/add',
        query: { back: this.$route.fullPath }
      })
    },
    /** 处理/详情：INPUT 状态走 edit 页继续录入，其他状态走 detail 页办理 */
    handleDetail(row) {
      if (row.applyStatus === 'INPUT') {
        // 录入中：内勤代录未提交，跳 edit 页继续编辑
        const path = row.applicantType === 'CORP' || row.applicantType === '企业'
          ? '/xxgk/apply/ent/edit'
          : '/xxgk/apply/nature/edit'
        this.$router.push({ path, query: { id: row.id, back: this.$route.fullPath } })
      } else {
        // 其他状态：走工作台详情（形式审查/分拨/人工处理等）
        this.$router.push({ path: '/xxgk/workbench/detail', query: { id: row.id, back: this.$route.fullPath } })
      }
    },
    /** 删除：仅 INPUT/DRAFT/NEED_MODIFY 状态可删（操作列已用 v-if 限制） */
    handleDelete(row) {
      this.$modal.confirm(
        `确认删除申请单"${row.applyNo}"（当前状态：${row.applyStatus}）？删除后无法恢复`,
        '删除确认'
      ).then(() => {
        return delApply(row.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()   // 刷新列表
      }).catch(() => {})
    },
    /** 导出 */
    handleExport() {
      this.download('xxgk/workbench/export', {
        ...this.queryParams
      }, `workbench_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>

<style scoped>
/* ===== 设计稿主题变量（对齐 01管理员工作台/index.html）===== */
.app-container {
  background-color: #f1f2f2;
  padding: 12px;
  border-radius: 2px;
}

/* 页面标题（面包屑） */
.page-header {
  margin-bottom: 12px;
  padding: 10px 12px;
  background: #fff;
  border-radius: 2px;
  border-bottom: 1px solid #e8e8e8;
  display:none;
}

/* ===== 统计卡片区域（flex 布局，9张卡片等宽排列）===== */
.stat-row {
  display: flex;
  gap: 9px;
  margin-bottom: 9px;
}
.stat-card {
  flex: 1;
  min-width: 0;
  padding: 14px 12px;
  border-radius: 2px;
  cursor: pointer;
  transition: all 0.25s;
  background: #fff;
  border: 1px solid #e8e8e8;
  box-shadow: 0 1px 4px rgba(7, 79, 160, 0.06);
  text-align: center;
}
.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 3px 10px rgba(7, 79, 160, 0.15);
  border-color: #026dc6;
}
.stat-info {
  width: 100%;
}
.stat-value {
  font-size: 24px;
  font-weight: 700;
  font-family: 'SourceHanSansSC-Bold', 'Microsoft YaHei', sans-serif;
  color: #3185ee;
  line-height: 1.2;
}
.stat-unit {
  font-size: 13px;
  font-weight: 400;
  color: #909399;
  margin-left: 3px;
}
.stat-label {
  font-size: 13px;
  font-weight: 700;
  font-family: 'SourceHanSansSC-Bold', 'Microsoft YaHei', sans-serif;
  color: #333;
  margin-top: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 超期/紧急卡片数字用红色（对齐设计稿 text_21/text_33） */
.card-red .stat-value {
  color: #ff0000;
}

/* 即将超期卡片数字用橙色 */
.card-orange .stat-value {
  color: #e6a23c;
}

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
/* 查询按钮：蓝底白字 圆角5px（对齐设计稿 text-wrapper_12） */
.search-form .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
  border-radius: 5px;
}
/* 重置按钮：白底蓝边蓝字 圆角5px（对齐设计稿 text-wrapper_13） */
.search-form .el-button--default {
  background-color: #fff;
  border: 1px solid #026dc6;
  color: #026dc6;
  border-radius: 5px;
}

/* ===== 查询结果栏（左侧蓝竖条，对齐设计稿 block_4 + text_55）===== */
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
.result-right .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
  border-radius: 4px;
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
.app-container >>> .el-table .el-link--primary,
.app-container /deep/ .el-table .el-link--primary {
  color: #026dc6;
}

/* 编号列双行显示（个人编号 / 申请编号） */
.apply-no-line {
  line-height: 1.5;
  font-size: 13px;
}

/* 剩余时限/超期文本颜色 */
.text-danger {
  color: #ff0000;
  font-weight: 700;
}

/* ===== 详情弹窗 ===== */
.app-container >>> .el-descriptions__label,
.app-container /deep/ .el-descriptions__label {
  background-color: #f5f7fa;
  color: #606266;
}
</style>
