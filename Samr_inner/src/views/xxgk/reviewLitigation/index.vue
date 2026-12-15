<template>
  <div class="app-container">
    <!-- 搜索区域 -->
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="false" label-width="80px" class="search-form">
      <el-row :gutter="10" class="search-row">
        <el-col :span="6">
          <el-form-item label="统计年度" prop="statYear">
            <el-date-picker
              v-model="queryParams.statYear"
              type="year"
              placeholder="请选择年度"
              value-format="yyyy"
              style="width: 100%"
              @change="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="周期类型" prop="statPeriodType">
            <el-select v-model="queryParams.statPeriodType" placeholder="请选择周期类型" clearable style="width: 100%">
              <el-option v-for="item in periodTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="周期编码" prop="statPeriodCode">
            <el-input
              v-model="queryParams.statPeriodCode"
              placeholder="如 2026-Q1 / 2026-H1"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="录入人" prop="inputUserName">
            <el-input
              v-model="queryParams.inputUserName"
              placeholder="请输入录入人姓名"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="10" class="search-row">
        <el-col :span="24" class="search-buttons">
          <el-checkbox v-model="queryParams.showDeleted" :true-label="'1'" :false-label="null" style="margin-right:12px;" @change="handleQuery">显示已删除</el-checkbox>
          <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
        </el-col>
      </el-row>
    </el-form>

    <!-- 查询结果统计 -->
    <div class="result-bar">
      <div class="result-left">
        <span class="result-title">行政复议诉讼汇总</span>
        <span class="result-count">找到 <b>{{ total }}</b> 条记录 · 合计复议 <b style="color:#e6a23c;">{{ sumReview }}</b> 件 / 诉讼 <b style="color:#f56c6c;">{{ sumLitigation }}</b> 件</span>
      </div>
      <div class="result-right">
        <el-button
          v-hasPermi="['xxgk:reviewLitigationStat:add']"
          type="primary"
          icon="el-icon-plus"
          size="small"
          @click="handleAdd"
        >新增</el-button>
        <el-button
          v-hasPermi="['xxgk:reviewLitigationStat:remove']"
          type="danger"
          plain
          icon="el-icon-delete"
          size="small"
          :disabled="multiple"
          @click="handleBatchDelete"
        >批量删除</el-button>
      </div>
    </div>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="dataList" border stripe @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="45" align="center" />
      <el-table-column label="编号" type="index" width="70" align="center">
        <template slot-scope="scope">
          <span>{{ String((queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1).padStart(3, '0') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="统计年度" align="center" prop="statYear" width="100">
        <template slot-scope="scope">
          <span style="font-family: Consolas, monospace;font-weight:600;">{{ scope.row.statYear }}</span>
        </template>
      </el-table-column>
      <el-table-column label="周期类型" align="center" prop="statPeriodType" width="110">
        <template slot-scope="scope">
          <el-tag :type="scope.row.periodTypeTagType" size="small" effect="light">
            <i :class="scope.row.periodTypeIcon" style="margin-right:3px;" />{{ scope.row.periodTypeLabel }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="周期编码" align="center" prop="statPeriodCode" width="130">
        <template slot-scope="scope">
          <span style="font-family: Consolas, monospace;color:#026dc6;">{{ scope.row.statPeriodCode || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="行政复议案件数量" align="center" prop="reviewCount" width="150">
        <template slot-scope="scope">
          <span style="color:#e6a23c;font-weight:700;font-family: Consolas, monospace;">{{ scope.row.reviewCount || 0 }}</span>
          <span style="color:#909399;font-size:12px;margin-left:2px;">件</span>
        </template>
      </el-table-column>
      <el-table-column label="行政诉讼案件数量" align="center" prop="litigationCount" width="150">
        <template slot-scope="scope">
          <span style="color:#f56c6c;font-weight:700;font-family: Consolas, monospace;">{{ scope.row.litigationCount || 0 }}</span>
          <span style="color:#909399;font-size:12px;margin-left:2px;">件</span>
        </template>
      </el-table-column>
      <el-table-column label="合计" align="center" prop="totalCount" width="90">
        <template slot-scope="scope">
          <span style="font-weight:700;font-family: Consolas, monospace;">{{ scope.row.totalCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="录入人" align="center" prop="inputUserName" width="130">
        <template slot-scope="scope">
          <i class="el-icon-user" style="color:#909399;margin-right:4px;" />{{ scope.row.inputUserName || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="录入时间" align="center" prop="inputAt" width="170">
        <template slot-scope="scope">
          <i class="el-icon-time" style="color:#909399;margin-right:4px;" />{{ scope.row.inputAt || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="备注说明" align="left" prop="remark" min-width="200" :show-overflow-tooltip="true">
        <template slot-scope="scope">{{ scope.row.remark || '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="deletedFlg" width="90">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.deletedFlg === 0" type="success" size="mini">正常</el-tag>
          <el-tag v-else type="danger" size="mini">已删除</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="160" fixed="right">
        <template slot-scope="scope">
          <el-button
            v-hasPermi="['xxgk:reviewLitigationStat:edit']"
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleEdit(scope.row)"
          >修改</el-button>
          <el-button
            v-hasPermi="['xxgk:reviewLitigationStat:remove']"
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      :title="dialogTitle"
      :visible.sync="dialogVisible"
      width="640px"
      append-to-body
      :close-on-click-modal="false"
      @close="resetForm"
    >
      <div v-loading="dialogLoading" class="form-wrap">
        <!-- 预览卡 -->
        <div class="preview-card">
          <div class="preview-left">
            <i class="el-icon-data-analysis preview-icon" />
            <div class="preview-info">
              <div class="preview-title">{{ form.statYear || '----' }} 年 · {{ form.periodTypeLabel || '请选择周期类型' }}</div>
              <div class="preview-sub">{{ form.statPeriodCode || '周期编码将自动生成' }}</div>
            </div>
          </div>
          <div class="preview-right">
            <div class="preview-stat">
              <div class="stat-item">
                <div class="stat-label">复议</div>
                <div class="stat-value" style="color:#e6a23c;">{{ form.reviewCount || 0 }}</div>
              </div>
              <div class="stat-divider">+</div>
              <div class="stat-item">
                <div class="stat-label">诉讼</div>
                <div class="stat-value" style="color:#f56c6c;">{{ form.litigationCount || 0 }}</div>
              </div>
              <div class="stat-divider">=</div>
              <div class="stat-item">
                <div class="stat-label">合计</div>
                <div class="stat-value" style="color:#026dc6;">{{ (form.reviewCount || 0) + (form.litigationCount || 0) }}</div>
              </div>
            </div>
          </div>
        </div>

        <el-form ref="form" :model="form" :rules="rules" label-width="120px" size="small">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="统计年度" prop="statYear">
                <el-date-picker
                  v-model="form.statYear"
                  type="year"
                  placeholder="请选择年度"
                  value-format="yyyy"
                  style="width: 100%"
                  @change="autoPeriodCode"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="周期类型" prop="statPeriodType">
                <el-select v-model="form.statPeriodType" placeholder="请选择周期类型" style="width: 100%" @change="onPeriodTypeChange">
                  <el-option v-for="item in periodTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="周期编码" prop="statPeriodCode">
                <el-input
                  v-model="form.statPeriodCode"
                  placeholder="如 2026、2026-H1、2026-Q1、2026-06（最多30字符）"
                  maxlength="30"
                  clearable
                >
                  <el-button slot="append" icon="el-icon-magic-stick" @click="autoPeriodCode">生成</el-button>
                </el-input>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="录入时间">
                <el-input :value="form.inputAt || '保存时自动记录'" disabled />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="行政复议案件" prop="reviewCount">
                <el-input-number
                  v-model="form.reviewCount"
                  :min="0"
                  :max="999999"
                  controls-position="right"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="行政诉讼案件" prop="litigationCount">
                <el-input-number
                  v-model="form.litigationCount"
                  :min="0"
                  :max="999999"
                  controls-position="right"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="录入人UID">
                <el-input v-model="form.inputUserId" placeholder="保存时自动填充" disabled />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="录入人姓名">
                <el-input v-model="form.inputUserName" placeholder="保存时自动填充" disabled />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="备注说明" prop="remark">
            <el-input
              v-model="form.remark"
              type="textarea"
              :rows="3"
              placeholder="请输入备注说明（最多500字）"
              :maxlength="500"
              show-word-limit
            />
          </el-form-item>
        </el-form>
      </div>

      <span slot="footer" class="dialog-footer">
        <el-button size="medium" icon="el-icon-close" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" size="medium" icon="el-icon-check" :loading="saving" @click="submitForm">确定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import {
  listReviewLitigation,
  getReviewLitigation,
  addReviewLitigation,
  updateReviewLitigation,
  delReviewLitigation
} from '@/api/xxgk/reviewLitigation'

const PERIOD_TYPE_OPTIONS = [
  { value: 'YEAR', label: '年度', tagType: 'primary', icon: 'el-icon-date' },
  { value: 'HALF_YEAR', label: '半年度', tagType: 'success', icon: 'el-icon-files' },
  { value: 'QUARTER', label: '季度', tagType: 'warning', icon: 'el-icon-document' },
  { value: 'MONTH', label: '月度', tagType: 'info', icon: 'el-icon-time' }
]

function pad(n) { return n < 10 ? '0' + n : '' + n }

export default {
  name: 'XxgkReviewLitigation',
  data() {
    return {
      loading: false,
      showSearch: true,
      total: 0,
      dataList: [],
      ids: [],
      single: true,
      multiple: true,
      periodTypeOptions: PERIOD_TYPE_OPTIONS,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        statYear: null,
        statPeriodType: null,
        statPeriodCode: null,
        inputUserName: null,
        showDeleted: null
      },
      // 弹窗
      dialogVisible: false,
      dialogLoading: false,
      saving: false,
      isEdit: false,
      form: this.initForm(),
      rules: {
        statYear: [{ required: true, message: '请选择统计年度', trigger: 'change' }],
        statPeriodType: [{ required: true, message: '请选择周期类型', trigger: 'change' }],
        statPeriodCode: [
          { required: true, message: '请输入或生成周期编码', trigger: 'blur' },
          { max: 30, message: '周期编码不能超过30个字符', trigger: 'blur' }
        ],
        reviewCount: [{ required: true, message: '请输入行政复议案件数量', trigger: 'blur' }],
        litigationCount: [{ required: true, message: '请输入行政诉讼案件数量', trigger: 'blur' }],
        remark: [{ max: 500, message: '备注说明不能超过500个字符', trigger: 'blur' }]
      }
    }
  },
  computed: {
    dialogTitle() {
      return this.isEdit ? '修改行政复议诉讼统计' : '新增行政复议诉讼统计'
    },
    sumReview() {
      return this.dataList.reduce((a, b) => a + (b.reviewCount || 0), 0)
    },
    sumLitigation() {
      return this.dataList.reduce((a, b) => a + (b.litigationCount || 0), 0)
    }
  },
  created() {
    this.getList()
  },
  methods: {
    initForm() {
      return {
        id: null,
        statYear: String(new Date().getFullYear()),
        statPeriodType: 'YEAR',
        statPeriodCode: '',
        reviewCount: 0,
        litigationCount: 0,
        inputUserId: '',
        inputUserName: '',
        inputAt: '',
        remark: '',
        periodTypeLabel: '年度'
      }
    },
    getList() {
      this.loading = true
      listReviewLitigation(this.queryParams).then(res => {
        this.dataList = res.rows || []
        this.total = res.total || 0
      }).catch(() => {
        this.dataList = []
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
      this.resetForm('queryForm')
      this.queryParams.statYear = null
      this.queryParams.statPeriodType = null
      this.queryParams.statPeriodCode = null
      this.queryParams.inputUserName = null
      this.queryParams.showDeleted = null
      this.queryParams.pageNum = 1
      this.getList()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.isEdit = false
      this.form = this.initForm()
      this.autoPeriodCode()
      this.dialogVisible = true
    },
    handleEdit(row) {
      this.isEdit = true
      this.dialogVisible = true
      this.dialogLoading = true
      getReviewLitigation(row.id).then(res => {
        const d = res.data || {}
        this.form = {
          ...this.initForm(),
          ...d,
          statYear: d.statYear ? String(d.statYear) : ''
        }
      }).finally(() => {
        this.dialogLoading = false
      })
    },
    onPeriodTypeChange(val) {
      const opt = PERIOD_TYPE_OPTIONS.find(o => o.value === val)
      this.form.periodTypeLabel = opt ? opt.label : ''
      this.autoPeriodCode()
    },
    autoPeriodCode() {
      const y = this.form.statYear
      if (!y || !this.form.statPeriodType) return
      const now = new Date()
      switch (this.form.statPeriodType) {
        case 'YEAR':
          this.form.statPeriodCode = y
          break
        case 'HALF_YEAR': {
          const h = now.getMonth() < 6 ? 'H1' : 'H2'
          this.form.statPeriodCode = y + '-' + h
          break
        }
        case 'QUARTER': {
          const q = Math.floor(now.getMonth() / 3) + 1
          this.form.statPeriodCode = y + '-Q' + q
          break
        }
        case 'MONTH':
          this.form.statPeriodCode = y + '-' + pad(now.getMonth() + 1)
          break
        default:
          break
      }
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.saving = true
        const payload = {
          ...this.form,
          statYear: parseInt(this.form.statYear)
        }
        const action = this.isEdit ? updateReviewLitigation(payload) : addReviewLitigation(payload)
        action.then(() => {
          this.$modal.msgSuccess(this.isEdit ? '修改成功' : '新增成功')
          this.dialogVisible = false
          this.getList()
        }).finally(() => {
          this.saving = false
        })
      })
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除该条统计记录？删除后无法恢复。', '删除确认').then(() => {
        return delReviewLitigation(row.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()
      }).catch(() => {})
    },
    handleBatchDelete() {
      if (this.ids.length === 0) return
      this.$modal.confirm(`是否确认删除选中的 ${this.ids.length} 条统计记录？`, '批量删除确认').then(() => {
        return delReviewLitigation(this.ids.join(','))
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()
      }).catch(() => {})
    },
    resetForm() {
      if (this.$refs.form) this.$refs.form.resetFields()
      this.form = this.initForm()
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
  gap: 8px;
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
  font-size: 13px;
}
.result-count b {
  font-weight: 700;
}
.result-right .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
  border-radius: 5px;
}
.result-right .el-button--danger.is-plain {
  border-radius: 5px;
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

/* ===== 弹窗 ===== */
.form-wrap {
  padding: 0 4px;
}
.preview-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #f0f7ff 0%, #e8f3ff 100%);
  border: 1px solid #d9ecff;
  border-radius: 2px;
  padding: 14px 18px;
  margin-bottom: 18px;
}
.preview-left {
  display: flex;
  align-items: center;
  gap: 14px;
}
.preview-icon {
  font-size: 36px;
  color: #026dc6;
}
.preview-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.preview-title {
  font-size: 15px;
  font-weight: 700;
  color: #303133;
}
.preview-sub {
  font-size: 12px;
  color: #909399;
  font-family: Consolas, monospace;
}
.preview-right {
  display: flex;
  align-items: center;
}
.preview-stat {
  display: flex;
  align-items: center;
  gap: 10px;
}
.stat-item {
  text-align: center;
}
.stat-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 2px;
}
.stat-value {
  font-size: 22px;
  font-weight: 700;
  font-family: 'DIN Alternate', Consolas, monospace;
  line-height: 1;
}
.stat-divider {
  font-size: 18px;
  color: #c0c4cc;
  font-weight: 700;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
}
.dialog-footer .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
}
</style>
