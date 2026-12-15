<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="false" label-width="80px" class="search-form">
      <el-row :gutter="10" class="search-row">
        <el-col :span="6">
          <el-form-item label="关键字" prop="keyword">
            <el-input
              v-model="queryParams.keyword"
              placeholder="请输入关键字"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="受理编号" prop="applyNo">
            <el-input
              v-model="queryParams.applyNo"
              placeholder="请输入受理编号"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 100%">
              <el-option
                v-for="dict in dict.type.apply_status"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="提交日期">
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
        <el-col :span="24" class="search-buttons-col">
          <el-form-item label-width="0" class="search-buttons">
            <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">查询</el-button>
            <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['xxgk:apply:add']"
          type="primary"
          plain
          icon="el-icon-user"
          size="mini"
          @click="handleAddNature"
        >个人申请</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['xxgk:apply:add']"
          type="primary"
          plain
          icon="el-icon-office-building"
          size="mini"
          @click="handleAddEnt"
        >企业申请</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['xxgk:apply:remove']"
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['xxgk:apply:export']"
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
        >导出</el-button>
      </el-col>
      <right-toolbar :show-search.sync="showSearch" @queryTable="getList" />
    </el-row>

    <!-- 查询结果标题 -->
    <div class="result-header">
      <div class="result-title">
        <i class="el-icon-s-data" style="color:#409EFF;margin-right:4px;" />
        查询结果
        <el-link v-if="total > 0" type="primary" style="margin-left:10px;cursor:pointer;" @click="showSearch = !showSearch">
          <i class="el-icon-close" /> 找到 <b style="color:#f56c6c;">{{ total }}</b> 条相关结果
        </el-link>
      </div>
    </div>

    <!-- 卡片式列表 -->
    <div v-loading="loading" class="card-list">
      <div
        v-for="(item, index) in applyList"
        :key="item.id"
        class="apply-card"
        :style="{ animationDelay: index * 30 + 'ms' }"
        @click="handleDetail(item)"
      >
        <div class="card-head">
          <div class="apply-no" @click.stop="handleDetail(item)">
            <i class="el-icon-document" style="margin-right:4px;" />{{ item.applyNo }}
          </div>
          <el-tag
            :type="getStatusTagType(dict.type.apply_status, item.status)"
            size="small"
            effect="light"
            class="status-tag"
          >
            {{ getDictLabel(dict.type.apply_status, item.status) }}
          </el-tag>
        </div>
        <div class="card-body">
          <div class="card-meta">
            <span class="meta-item">
              <i class="el-icon-time" style="color:#909399" />
              受理时间：{{ parseTime(item.applyAt, '{y}-{m}-{d}') }}
            </span>
            <span class="meta-item" style="margin-left: 20px;">
              <i class="el-icon-user" style="color:#909399" />
              申请人：{{ getApplicantName(item) }}
            </span>
            <span class="meta-item" style="margin-left: 20px;">
              <i class="el-icon-s-custom" style="color:#909399" />
              类型：{{ applicantTypeText(item.applicantType) }}
            </span>
            <span v-if="item.applySource" class="meta-item" style="margin-left: 20px;">
              <i class="el-icon-connection" style="color:#909399" />
              渠道：{{ applySourceText(item.applySource) }}
            </span>
          </div>
          <div class="card-content">
            <div class="content-label">申请内容摘要</div>
            <div class="content-value">
              {{ item.applyContent || '暂无内容' }}
            </div>
          </div>
          <div v-if="item.applyUsage" class="card-content">
            <div class="content-label">申请内容需要</div>
            <div class="content-value" style="color:#606266;">
              {{ item.applyUsage }}
            </div>
          </div>
        </div>
        <div class="card-footer">
          <el-button
            v-hasPermi="['xxgk:apply:edit']"
            :disabled="!canEdit(item)"
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click.stop="handleUpdate(item)"
          >修改</el-button>
          <el-button
            v-show="canRevoke(item)"
            v-hasPermi="['xxgk:apply:revoke']"
            size="mini"
            type="text"
            icon="el-icon-close"
            style="color:#e6a23c"
            @click.stop="handleRevoke(item)"
          >撤销</el-button>
          <el-button
            v-hasPermi="['xxgk:apply:remove']"
            :disabled="!canDelete(item)"
            size="mini"
            type="text"
            icon="el-icon-delete"
            style="color:#f56c6c"
            @click.stop="handleDelete(item)"
          >删除</el-button>
        </div>
      </div>

      <div v-if="applyList.length === 0 && !loading" class="empty-wrap">
        <el-empty description="暂无申请数据" />
      </div>
    </div>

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
import { listApply, delApply, revokeApply, countDraft } from '@/api/xxgk/apply'

export default {
  name: 'Apply',
  dicts: ['apply_status', 'applicant_type', 'apply_source', 'apply_info_format', 'answer_category'],
  data() {
    return {
      loading: true,
      ids: [],
      multiple: true,
      showSearch: true,
      total: 0,
      applyList: [],
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        keyword: null,
        applyNo: null,
        status: null,
        applicantType: null
      }
    }
  },
  created() {
    console.log('getList')

    this.getList()
  },
  methods: {
    getList() {
      this.loading = true
      listApply(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.applyList = response.rows || []
        this.total = response.total || 0
        this.loading = false
      })
    },
    // 根据字典获取标签样式
    getStatusTagType(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item && item.raw && item.raw.listClass ? item.raw.listClass : 'info'
    },
    // 根据字典获取标签文本
    getDictLabel(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item ? item.label : value
    },
    // === 按钮可点击状态（依据 /doc/输入-操作与状态变更.md 外网状态部分）===
    // 修改：草稿/需修改时可修改（草稿→提交；需修改→修改后再次提交）
    canEdit(item) {
      return ['DRAFT', 'NEED_MODIFY'].includes(item.status)
    },
    // 撤销：已提交状态下可撤销
    canRevoke(item) {
      return item.status === 'SUBMITTED'
    },
    // 删除：草稿/已撤销/需修改 状态可删除（外网用户可删除未进入办理的申请）
    canDelete(item) {
      return ['DRAFT', 'REVOKED', 'NEED_MODIFY'].includes(item.status)
    },
    applicantTypeText(type) {
      return this.getDictLabel(this.dict.type.applicant_type, type)
    },
    applySourceText(source) {
      return this.getDictLabel(this.dict.type.apply_source, source)
    },
    getApplicantName(item) {
      if (item.applicantType === 'NATURAL') return item.natureName || '-'
      return item.entName || '-'
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.dateRange = []
      this.resetForm('queryForm')
      this.getList()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.multiple = !selection.length
    },
    // 检查草稿数量上限（最多10条），超过则拦截
    checkDraftLimit() {
      return countDraft().then(res => {
        const count = (res.data && res.data.count) || 0
        if (count >= 10) {
          this.$modal.msgWarning('最多只能有 10 条草稿，请先处理已有草稿后再新增。当前草稿数：' + count)
          return false
        }
        return true
      }).catch(() => true)
    },
    async handleAddNature() {
      const ok = await this.checkDraftLimit()
      if (!ok) return
      this.$router.push({ path: '/xxgk/apply/nature/add' })
    },
    async handleAddEnt() {
      const ok = await this.checkDraftLimit()
      if (!ok) return
      this.$router.push({ path: '/xxgk/apply/ent/add' })
    },
    handleUpdate(row) {
      // 根据申请人类别跳转到对应修改页面（草稿/需修改状态）
      const editPath = row.applicantType === 'NATURAL'
        ? '/xxgk/apply/nature/edit'
        : '/xxgk/apply/ent/edit'
      this.$router.push({
        path: editPath,
        query: { id: row.id, back: this.$route.fullPath }
      })
    },
    handleRevoke(row) {
      this.$modal.confirm(
        `是否确认撤销申请编号为 "${row.applyNo}" 的申请？撤销后将变更为已撤销状态，如有需要请重新发起。`,
        '撤销确认'
      ).then(() => {
        return revokeApply(row.id, { reason: '用户主动撤销' })
      }).then(() => {
        this.$modal.msgSuccess('撤销成功')
        this.getList()
      }).catch(() => {})
    },
    handleDetail(row) {
      this.$router.push({
        path: '/xxgk/apply/detail',
        query: { id: row.id, back: this.$route.fullPath }
      })
    },
    handleDelete(row) {
      const ids = row.id || this.ids
      this.$modal.confirm('是否确认删除选中的申请数据项？').then(() => {
        return delApply(ids)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    },
    handleExport() {
      this.download('xxgk/apply/export', {
        ...this.queryParams
      }, `apply_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>

<style scoped>
.mb8 { margin-bottom: 8px; }

/* 搜索栏（与 workbench/index 等列表页保持一致） */
.search-form {
  background: #fff;
  padding: 12px 12px 0 12px;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  margin-bottom: 12px;
}
.search-row {
  margin-bottom: 0;
}
.search-buttons-col {
  text-align: right;
  padding-right: 0 !important;
}
.search-buttons {
  margin-bottom: 12px;
}
.search-buttons .el-form-item__content {
  margin-left: 0 !important;
  margin-right: 0 !important;
}

.result-header {
  margin: 12px 0 12px 0;
  padding: 0 2px;
}
.result-title {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
  padding-left: 8px;
  border-left: 3px solid #409EFF;
}

.card-list {
  background: transparent;
}
.apply-card {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  margin-bottom: 12px;
  transition: all 0.25s ease;
  cursor: pointer;
  animation: fadeInUp 0.4s ease both;
}
.apply-card:hover {
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.12);
  border-color: #c6e2ff;
  transform: translateY(-1px);
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(10px); }
  to   { opacity: 1; transform: translateY(0); }
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 20px;
  border-bottom: 1px solid #f0f2f5;
  background: #fafbfc;
  border-radius: 4px 4px 0 0;
}
.apply-no {
  font-size: 16px;
  font-weight: 600;
  color: #1e3a8a;
  letter-spacing: 0.5px;
}
.status-tag {
  font-weight: 500;
  border-radius: 3px;
  padding: 0 10px;
  height: 24px;
  line-height: 22px;
}
.card-body {
  padding: 16px 20px;
}
.card-meta {
  font-size: 12px;
  color: #606266;
  margin-bottom: 14px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}
.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.card-content {
  margin-bottom: 10px;
  display: flex;
  line-height: 1.7;
  font-size: 13px;
}
.content-label {
  flex-shrink: 0;
  color: #909399;
  width: 100px;
  padding-right: 8px;
}
.content-value {
  flex: 1;
  color: #303133;
  word-break: break-all;
}
.card-footer {
  padding: 8px 16px;
  border-top: 1px dashed #ebeef5;
  text-align: right;
  background: #fafbfc;
  border-radius: 0 0 4px 4px;
}
.empty-wrap {
  background: #fff;
  padding: 60px 0;
  border-radius: 4px;
  border: 1px dashed #dcdfe6;
}
</style>
