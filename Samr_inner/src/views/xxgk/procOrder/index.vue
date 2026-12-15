<template>
  <div class="app-container">
    <!-- 搜索区域（20261122 查询区改造：单关键字框 keywords 模糊搜申请单号/办理单号/办理司局，label 依次为关键字/办理单状态/分配时间） -->
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="100px">
      <el-form-item label="关键字" prop="keywords">
        <el-input
          v-model="queryParams.keywords"
          placeholder="请输入申请单号/办理单号/办理司局"
          clearable
          style="width: 240px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="办理单状态" prop="procStatus">
        <el-select v-model="queryParams.procStatus" placeholder="请选择办理单状态" clearable style="width: 140px">
          <el-option
            v-for="dict in dict.type.proc_order_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="分配时间">
        <el-date-picker
          v-model="dateRange"
          style="width: 240px"
          value-format="yyyy-MM-dd"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">查询</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮（增改删已通过后台权限配置对 role_id=101 隐藏） -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['xxgk:procOrder:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['xxgk:procOrder:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['xxgk:procOrder:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" :columns="columns"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="procOrderList" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" width="60" align="center">
        <template slot-scope="scope">
          <span>{{ (queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1 }}</span>
        </template>
      </el-table-column>
      <!-- OA 公开办件号，原来的受理编号位置；Entity 有 getOaDocNo() 自动计算 -->
      <el-table-column label="OA公开办件号" align="center" prop="oaDocNo" :show-overflow-tooltip="true" width="200">
        <template slot-scope="scope">
          <!-- 20261121 链接改纯文本：去掉悬停变色/下划线效果（原 el-link 点击详情链路已废弃） -->
          <span>{{ scope.row.oaDocNo || '-' }}</span>
        </template>
      </el-table-column>
      <!-- 申请人；如果后端子查询没查到（关联申请单已删等异常），显示 OA 办件号兜底 -->
      <el-table-column label="申请人" align="center" prop="applicant" :show-overflow-tooltip="true" width="120">
        <template slot-scope="scope">
          <span>{{ scope.row.applicant || scope.row.oaDocNo || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="承办司局" align="center" prop="assignDept" :show-overflow-tooltip="true" width="110" />
      <el-table-column label="分配时间" align="center" prop="assignAt" width="120">
        <template slot-scope="scope">
          <span>{{ parseDate(scope.row.assignAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="办理状态" align="center" prop="procStatus" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.proc_order_status" :value="scope.row.procStatus" />
        </template>
      </el-table-column>
      <el-table-column label="补正" align="center" prop="suppStatus" width="100">
        <template slot-scope="scope">
          <span v-if="scope.row.suppStatus">
            <dict-tag :options="dict.type.supp_status" :value="scope.row.suppStatus" />
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="征询" align="center" prop="consultStatus" width="100">
        <template slot-scope="scope">
          <span v-if="scope.row.consultStatus">
            <dict-tag :options="dict.type.consult_status" :value="scope.row.consultStatus" />
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="延期" align="center" prop="extendStatus" width="100">
        <template slot-scope="scope">
          <span v-if="scope.row.extendStatus">
            <dict-tag :options="dict.type.extend_status" :value="scope.row.extendStatus" />
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <!-- updated by zhangxl on 20261030 答复分类/子分类改为字典翻译，并补出答复子分类列 -->
      <el-table-column label="答复分类" align="center" prop="answerCategory" :show-overflow-tooltip="true" width="110">
        <template slot-scope="scope">
          <dict-tag v-if="scope.row.answerCategory" :options="dict.type.answer_category" :value="scope.row.answerCategory" />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="答复子分类" align="center" prop="answerSubCategory" :show-overflow-tooltip="true" width="180">
        <template slot-scope="scope">
          <dict-tag v-if="scope.row.answerSubCategory" :options="dict.type.answer_sub_category" :value="scope.row.answerSubCategory" />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <!-- 20261121 改为直接展示预计办结日期（不再前端换算剩余天数） -->
      <el-table-column label="预计办结日期" align="center" prop="deadlineAt" width="120">
        <template slot-scope="scope">
          <span>{{ parseDate(scope.row.deadlineAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="办结日期" align="center" prop="finishedAt" width="100">
        <template slot-scope="scope">
          <span>{{ parseDate(scope.row.finishedAt) }}</span>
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
import { listProcOrder, delProcOrder } from "@/api/xxgk/procOrder";

export default {
  name: "ProcOrder",
  dicts: ['proc_order_status', 'supp_status', 'consult_status', 'extend_status', 'answer_category', 'answer_sub_category'],
  data() {
    return {
      loading: true,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      procOrderList: [],
      dateRange: [],
      columns: [
        { key: 'oaDocNo', label: 'OA公开办件号', visible: true },
        { key: 'applicant', label: '申请人', visible: true },
        { key: 'procStatus', label: '当前状态', visible: true },
        { key: 'assignDept', label: '承办司局', visible: true }
      ],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        // 20261122 查询区合并为单关键字框：模糊匹配申请单号/办理单号/办理司局
        keywords: null,
        procStatus: null
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    /** 查询列表 */
    getList() {
      this.loading = true;
      listProcOrder(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.procOrderList = response.rows || [];
        this.total = response.total || 0;
        this.loading = false;
      });
    },
    parseDate(time) {
      if (!time) return '-';
      return time.substring(0, 10);
    },
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    resetQuery() {
      this.dateRange = [];
      this.resetForm("queryForm");
      this.getList();
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id);
      this.single = selection.length !== 1;
      this.multiple = !selection.length;
    },
    handleAdd() {
      this.reset();
      this.$modal.show(this, "新增政府信息公开办理单", "/xxgk/procOrder/add");
    },
    handleDelete(row) {
      const ids = row.id || this.ids;
      this.$modal.confirm('是否确认删除选中的政府信息公开办理单数据项？').then(function() {
        return delProcOrder(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    reset() {
      this.form = {
        id: null,
        applyNo: null,
        orderNo: null,
        procPriority: null,
        assignDept: null,
        procStatus: null,
        startOaAt: null,
        deadlineAt: null,
        finishedAt: null,
        answerInfo: null
      };
      this.resetForm("form");
    },
    handleExport() {
      // 勾选行时只导出勾选范围；未勾选则按当前筛选条件（含提交日期范围）导出全量
      const params = this.ids.length > 0
        ? { ids: this.ids }
        : { ...this.addDateRange(this.queryParams, this.dateRange) };
      this.download('xxgk/procOrder/export', params, `proc_order_${new Date().getTime()}.xlsx`);
    }
  }
};
</script>

<style scoped>

</style>
