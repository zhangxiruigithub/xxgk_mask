<template>
  <div class="calendar-page">
    <!-- 顶部面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>信息公开</el-breadcrumb-item>
        <el-breadcrumb-item>工作日历</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <span class="toolbar-title">工作日历</span>
        <span class="toolbar-sub">{{ currentYear }} 年 {{ currentMonth }} 月</span>
      </div>
      <div class="toolbar-right">
        <!-- 年月选择 + 翻页 -->
        <el-button-group class="nav-group">
          <el-button icon="el-icon-d-arrow-left" size="small" title="上一年" @click="changeYear(-1)" />
          <el-button icon="el-icon-arrow-left" size="small" title="上一月" @click="changeMonth(-1)" />
        </el-button-group>
        <el-date-picker
          v-model="pickerValue"
          type="month"
          placeholder="选择年月"
          style="width: 140px;"
          :clearable="false"
          value-format="yyyy-MM"
          @change="onPickerChange"
        />
        <el-button-group class="nav-group">
          <el-button icon="el-icon-arrow-right" size="small" title="下一月" @click="changeMonth(1)" />
          <el-button icon="el-icon-d-arrow-right" size="small" title="下一年" @click="changeYear(1)" />
        </el-button-group>
        <el-button size="small" icon="el-icon-refresh" @click="loadData">刷新</el-button>
        <el-button type="primary" size="small" icon="el-icon-back" class="today-btn" @click="goToday">今天</el-button>
        <el-divider direction="vertical" />
        <el-button
          v-hasPermi="['xxgk:workCalendar:import']"
          type="success"
          size="small"
          icon="el-icon-upload2"
          @click="handleImport"
        >导入</el-button>
        <el-button
          v-hasPermi="['xxgk:workCalendar:export']"
          type="warning"
          size="small"
          icon="el-icon-download"
          @click="handleExport"
        >导出</el-button>
      </div>
    </div>

    <!-- KPI 概览 -->
    <div class="kpi-row">
      <div class="kpi-card">
        <div class="kpi-label">本月总天数</div>
        <div class="kpi-value">{{ monthStats.total }}</div>
        <div class="kpi-foot">{{ currentYear }} 年 {{ currentMonth }} 月</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">工作日</div>
        <div class="kpi-value" style="color:#67c23a;">{{ monthStats.workdays }}</div>
        <div class="kpi-foot">占比 {{ ratio(monthStats.workdays) }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">休息日（含周末）</div>
        <div class="kpi-value" style="color:#909399;">{{ monthStats.weekends }}</div>
        <div class="kpi-foot">占比 {{ ratio(monthStats.weekends) }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">法定节假日</div>
        <div class="kpi-value" style="color:#f56c6c;">{{ monthStats.holidays }}</div>
        <div class="kpi-foot">占比 {{ ratio(monthStats.holidays) }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">调休工作日</div>
        <div class="kpi-value" style="color:#e6a23c;">{{ monthStats.adjusted }}</div>
        <div class="kpi-foot">占比 {{ ratio(monthStats.adjusted) }}%</div>
      </div>
    </div>

    <!-- 日历主体 -->
    <div v-loading="loading" class="panel-block calendar-panel">
      <!-- 图例 -->
      <div class="legend-row">
        <span class="legend-title">图例：</span>
        <span class="legend-item">
          <i class="dot workday" />工作日
        </span>
        <span class="legend-item">
          <i class="dot weekend" />周末
        </span>
        <span class="legend-item">
          <i class="dot holiday" />法定节假日
        </span>
        <span class="legend-item">
          <i class="dot adjusted" />调休工作日
        </span>
        <span class="legend-tip">点击日期单元格可编辑</span>
      </div>

      <!-- 星期表头 -->
      <div class="calendar-grid week-header">
        <div v-for="w in weekHeaders" :key="w.value" class="week-cell">{{ w.label }}</div>
      </div>

      <!-- 日期网格 -->
      <div class="calendar-grid days-grid">
        <div
          v-for="(cell, idx) in calendarCells"
          :key="idx"
          class="day-cell"
          :class="[
            cell.dateType,
            { 'other-month': !cell.inMonth, 'today': cell.isToday }
          ]"
          @click="onCellClick(cell)"
        >
          <div class="day-num">
            <span class="num">{{ cell.day }}</span>
            <span v-if="cell.isToday" class="today-tag">今天</span>
          </div>
          <div v-if="cell.inMonth" class="day-content">
            <!-- 20261121 日期类型标签改走 work_date_type 字典（dict-tag 按 LIST_CLASS 自动配色），替代读行上 dateTypeLabel 的 mock 专有字段 -->
            <dict-tag
              v-if="cell.dateType"
              :options="dict.type.work_date_type"
              :value="cell.dateType"
              class="type-tag"
            />
            <div v-if="cell.holidayName" class="holiday-name">{{ cell.holidayName }}</div>
            <div v-if="cell.remark" class="day-remark">{{ cell.remark }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 编辑弹窗 -->
    <edit-dialog
      :visible.sync="editVisible"
      :date="editDate"
      @saved="onSaved"
    />

    <!-- 导入弹窗 -->
    <el-dialog title="导入工作日历" :visible.sync="importVisible" width="520px" append-to-body>
      <div class="import-tips">
        <i class="el-icon-info" style="color:#026dc6;" />
        请上传 Excel 文件（.xlsx），首次导入建议先下载模板填写。
      </div>
      <el-upload
        ref="importUpload"
        class="import-upload"
        drag
        action="#"
        :auto-upload="false"
        :on-change="onFileChange"
        :on-remove="onFileRemove"
        :limit="1"
        :file-list="importFileList"
        accept=".xlsx,.xls"
      >
        <i class="el-icon-upload" />
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
        <div slot="tip" class="el-upload__tip">仅支持 .xlsx / .xls 格式，单文件不超过 10MB</div>
      </el-upload>
      <div v-if="importResult" class="import-result">
        <div class="result-summary">
          <span>成功：<b style="color:#67c23a;">{{ importResult.successRows }}</b></span>
          <span>失败：<b style="color:#f56c6c;">{{ importResult.failRows }}</b></span>
          <span>总计：<b>{{ importResult.totalRows }}</b></span>
        </div>
        <div v-if="importResult.failMessages && importResult.failMessages.length" class="result-errors">
          <div class="errors-title">失败明细：</div>
          <ul>
            <li v-for="(msg, i) in importResult.failMessages" :key="i">{{ msg }}</li>
          </ul>
        </div>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button size="medium" @click="importVisible = false">关闭</el-button>
        <el-button type="primary" plain size="medium" icon="el-icon-download" @click="downloadTemplate">下载模板</el-button>
        <el-button
          type="primary"
          size="medium"
          icon="el-icon-upload2"
          :loading="importLoading"
          :disabled="!importFile"
          @click="submitImport"
        >确定导入</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { listWorkCalendar, importWorkCalendar, downloadTemplate } from '@/api/xxgk/workCalendar'
import EditDialog from './edit'

const WEEK_HEADERS = [
  { label: '周一', value: 1 },
  { label: '周二', value: 2 },
  { label: '周三', value: 3 },
  { label: '周四', value: 4 },
  { label: '周五', value: 5 },
  { label: '周六', value: 6 },
  { label: '周日', value: 7 }
]

function pad(n) { return n < 10 ? '0' + n : '' + n }
function fmtDate(y, m, d) { return y + '-' + pad(m) + '-' + pad(d) }

export default {
  name: 'XxgkWorkCalendar',
  components: { EditDialog },
  // 20261121 日期类型展示走字典（工作日/周末/法定节假日/调休工作日），替代前端硬编码映射
  dicts: ['work_date_type'],
  data() {
    return {
      loading: false,
      weekHeaders: WEEK_HEADERS,
      currentYear: 2026,
      currentMonth: 8,
      pickerValue: '2026-08',
      rows: [],
      editVisible: false,
      editDate: '',
      importVisible: false,
      importFile: null,
      importFileList: [],
      importLoading: false,
      importResult: null
    }
  },
  computed: {
    monthStats() {
      const inMonth = this.rows.filter(r => r.calendarYear === this.currentYear && r.calendarMonth === this.currentMonth)
      return {
        total: inMonth.length,
        workdays: inMonth.filter(r => r.dateType === 'WORKDAY').length,
        weekends: inMonth.filter(r => r.dateType === 'WEEKEND').length,
        holidays: inMonth.filter(r => r.dateType === 'HOLIDAY').length,
        adjusted: inMonth.filter(r => r.dateType === 'ADJUSTED_WORKDAY').length
      }
    },
    calendarCells() {
      const y = this.currentYear
      const m = this.currentMonth
      const firstDay = new Date(y, m - 1, 1)
      const lastDay = new Date(y, m, 0)
      // 周一为一周第一天
      let firstWeekday = firstDay.getDay()
      firstWeekday = firstWeekday === 0 ? 7 : firstWeekday
      const daysInMonth = lastDay.getDate()
      const today = fmtDate(new Date().getFullYear(), new Date().getMonth() + 1, new Date().getDate())

      const cells = []
      // 前置补位（上月末尾）
      const prevMonthLastDay = new Date(y, m - 1, 0).getDate()
      for (let i = firstWeekday - 1; i > 0; i--) {
        const day = prevMonthLastDay - i + 1
        const prevY = m === 1 ? y - 1 : y
        const prevM = m === 1 ? 12 : m - 1
        cells.push(this.buildCell(prevY, prevM, day, false, today))
      }
      // 当月
      for (let d = 1; d <= daysInMonth; d++) {
        cells.push(this.buildCell(y, m, d, true, today))
      }
      // 后置补位
      while (cells.length % 7 !== 0) {
        const last = cells[cells.length - 1]
        const nextIdx = last.inMonth
          ? 1
          : (last.day + 1)
        const nextY = m === 12 ? y + 1 : y
        const nextM = m === 12 ? 1 : m + 1
        cells.push(this.buildCell(nextY, nextM, nextIdx, false, today))
      }
      return cells
    }
  },
  created() {
    // 从 query 初始化年月
    if (this.$route.query.year && this.$route.query.month) {
      this.currentYear = parseInt(this.$route.query.year)
      this.currentMonth = parseInt(this.$route.query.month)
    }
    this.syncPicker()
    this.loadData()
  },
  methods: {
    buildCell(y, m, day, inMonth, todayStr) {
      const dateStr = fmtDate(y, m, day)
      const row = inMonth ? this.rows.find(r => r.calendarDate === dateStr) : null
      return {
        day,
        date: dateStr,
        inMonth,
        isToday: dateStr === todayStr,
        dateType: row ? row.dateType : '',
        holidayName: row ? row.holidayName : '',
        remark: row ? row.remark : ''
      }
    },
    syncPicker() {
      this.pickerValue = this.currentYear + '-' + pad(this.currentMonth)
    },
    loadData() {
      this.loading = true
      // 参数名与后端 XxgkWorkCalendar 绑定字段一致（calendarYear/calendarMonth），20261121 修正 year/month 绑不上导致整月数据查不回、格子无标记
      listWorkCalendar({ calendarYear: this.currentYear, calendarMonth: this.currentMonth }).then(res => {
        this.rows = res.rows || []
      }).catch(() => {
        this.rows = []
      }).finally(() => {
        this.loading = false
      })
    },
    ratio(num) {
      const total = this.monthStats.total || 1
      return ((num / total) * 100).toFixed(1)
    },
    changeMonth(step) {
      let m = this.currentMonth + step
      let y = this.currentYear
      if (m < 1) { m = 12; y-- }
      if (m > 12) { m = 1; y++ }
      this.currentYear = y
      this.currentMonth = m
      this.syncPicker()
      this.loadData()
    },
    changeYear(step) {
      this.currentYear += step
      this.syncPicker()
      this.loadData()
    },
    onPickerChange(val) {
      if (!val) return
      const [y, m] = val.split('-').map(n => parseInt(n))
      this.currentYear = y
      this.currentMonth = m
      this.loadData()
    },
    goToday() {
      const now = new Date()
      this.currentYear = now.getFullYear()
      this.currentMonth = now.getMonth() + 1
      this.syncPicker()
      this.loadData()
    },
    onCellClick(cell) {
      if (!cell.inMonth) return
      this.editDate = cell.date
      this.editVisible = true
    },
    onSaved() {
      this.editVisible = false
      this.loadData()
    },
    handleImport() {
      this.importVisible = true
      this.importFile = null
      this.importFileList = []
      this.importResult = null
    },
    onFileChange(file) {
      this.importFile = file.raw
      this.importFileList = [{ name: file.name, url: '' }]
    },
    onFileRemove() {
      this.importFile = null
      this.importFileList = []
    },
    submitImport() {
      if (!this.importFile) {
        this.$modal.msgError('请先选择要导入的文件')
        return
      }
      this.importLoading = true
      importWorkCalendar(this.importFile).then(res => {
        this.importResult = res.data || res
        this.$modal.msgSuccess('导入完成')
        this.loadData()
      }).catch(() => {
        this.$modal.msgError('导入失败')
      }).finally(() => {
        this.importLoading = false
      })
    },
    downloadTemplate() {
      downloadTemplate().then(() => {
        // 模拟下载一个本地模板文件
        const headers = ['日历日期', '是否工作日(1是0否)', '日期类型', '节假日名称', '日历年份', '日历月份', '星期(1-7)', '备注说明']
        const csv = headers.join(',') + '\n' +
          '2026-01-01,0,HOLIDAY,元旦,2026,1,4,元旦放假\n' +
          '2026-01-02,1,WORKDAY,,2026,1,5,工作日\n' +
          '2026-02-07,1,ADJUSTED_WORKDAY,,2026,2,6,春节前补班'
        const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' })
        const link = document.createElement('a')
        link.href = URL.createObjectURL(blob)
        link.download = '工作日历导入模板.csv'
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
        this.$modal.msgSuccess('模板已下载')
      })
    },
    handleExport() {
      const inMonth = this.rows.filter(r => r.calendarYear === this.currentYear && r.calendarMonth === this.currentMonth)
      const headers = ['日历日期', '是否工作日', '日期类型', '节假日名称', '日历年份', '日历月份', '星期', '备注说明']
      const lines = [headers.join(',')]
      inMonth.forEach(r => {
        lines.push([
          r.calendarDate,
          r.isWorkday,
          r.dateType,
          r.holidayName || '',
          r.calendarYear,
          r.calendarMonth,
          r.weekday,
          (r.remark || '').replace(/,/g, '，')
        ].join(','))
      })
      const blob = new Blob(['\ufeff' + lines.join('\n')], { type: 'text/csv;charset=utf-8;' })
      const link = document.createElement('a')
      link.href = URL.createObjectURL(blob)
      link.download = `工作日历_${this.currentYear}${pad(this.currentMonth)}.csv`
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      this.$modal.msgSuccess('导出成功')
    }
  }
}
</script>

<style scoped>
.calendar-page {
  padding: 14px 16px 20px;
  background: #f1f2f2;
  min-height: calc(100vh - 50px);
}
.page-header {
  margin-bottom: 12px;
}

/* 工具栏 */
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  padding: 12px 16px;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  margin-bottom: 12px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
}
.toolbar-left {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.toolbar-title {
  font-size: 16px;
  font-weight: 700;
  color: #303133;
  padding-left: 10px;
  border-left: 3px solid #026dc6;
  line-height: 16px;
}
.toolbar-sub {
  font-size: 13px;
  color: #026dc6;
  font-weight: 600;
}
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.nav-group .el-button {
  border-color: #dcdfe6;
}
.toolbar-right .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
  border-radius: 5px;
}
.toolbar-right .el-button--success {
  background-color: #67c23a;
  border-color: #67c23a;
  border-radius: 5px;
}
.toolbar-right .el-button--warning {
  background-color: #e6a23c;
  border-color: #e6a23c;
  border-radius: 5px;
}
.today-btn {
  border-radius: 5px !important;
}

/* KPI 概览 */
.kpi-row {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
}
.kpi-card {
  flex: 1;
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  padding: 14px 18px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.kpi-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 6px;
}
.kpi-value {
  font-size: 26px;
  font-weight: 700;
  color: #303133;
  font-family: 'DIN Alternate', Consolas, monospace;
  line-height: 1.1;
}
.kpi-foot {
  font-size: 12px;
  color: #909399;
  margin-top: 6px;
}

/* 面块 */
.panel-block {
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  padding: 16px 20px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
}

/* 图例 */
.legend-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  padding: 0 0 14px;
  border-bottom: 1px dashed #ebeef5;
  margin-bottom: 14px;
}
.legend-title {
  font-size: 13px;
  color: #909399;
  font-weight: 600;
}
.legend-item {
  display: flex;
  align-items: center;
  font-size: 13px;
  color: #606266;
}
.legend-item .dot {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  margin-right: 6px;
}
.dot.workday { background: #67c23a; }
.dot.weekend { background: #909399; }
.dot.holiday { background: #f56c6c; }
.dot.adjusted { background: #e6a23c; }
.legend-tip {
  margin-left: auto;
  font-size: 12px;
  color: #c0c4cc;
}

/* 日历网格 */
.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 6px;
}
.week-header {
  margin-bottom: 6px;
}
.week-cell {
  text-align: center;
  font-size: 13px;
  font-weight: 700;
  color: #606266;
  padding: 8px 0;
  background: #f5f7fa;
  border-radius: 2px;
}
.week-cell:nth-child(6),
.week-cell:nth-child(7) {
  color: #f56c6c;
}

.days-grid {
  gap: 6px;
}
.day-cell {
  min-height: 96px;
  border: 1px solid #ebeef5;
  border-radius: 2px;
  padding: 6px 8px;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;
  background: #fff;
}
.day-cell:hover {
  border-color: #026dc6;
  box-shadow: 0 2px 6px rgba(2, 109, 198, 0.15);
  transform: translateY(-1px);
}
.day-cell.other-month {
  background: #fafafa;
  color: #c0c4cc;
}
.day-cell.other-month .num {
  color: #c0c4cc;
}
.day-cell.today {
  border: 2px solid #026dc6;
  background: #f0f7ff;
}
.day-cell.WORKDAY {
  border-left: 3px solid #67c23a;
}
.day-cell.WEEKEND {
  border-left: 3px solid #909399;
  background: #fcfcfd;
}
.day-cell.HOLIDAY {
  border-left: 3px solid #f56c6c;
  background: #fef0f0;
}
.day-cell.ADJUSTED_WORKDAY {
  border-left: 3px solid #e6a23c;
  background: #fdf6ec;
}
.day-num {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}
.day-num .num {
  font-size: 16px;
  font-weight: 700;
  color: #303133;
  font-family: 'DIN Alternate', Consolas, monospace;
}
.today-tag {
  font-size: 11px;
  color: #fff;
  background: #026dc6;
  padding: 1px 6px;
  border-radius: 8px;
  font-weight: 400;
}
.day-content {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.type-tag {
  align-self: flex-start;
}
/* dict-tag 内部 el-tag 默认尺寸偏大，日历格子里压回 mini 观感 */
.type-tag /deep/ .el-tag {
  height: 20px;
  line-height: 18px;
  padding: 0 5px;
  font-size: 11px;
  border-radius: 2px;
}
.holiday-name {
  font-size: 12px;
  color: #f56c6c;
  font-weight: 600;
}
.day-remark {
  font-size: 11px;
  color: #909399;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 导入弹窗 */
.import-tips {
  background: #ecf5ff;
  border: 1px solid #d9ecff;
  border-radius: 2px;
  padding: 10px 14px;
  font-size: 13px;
  color: #026dc6;
  margin-bottom: 14px;
}
.import-upload {
  margin-bottom: 10px;
}
.import-result {
  margin-top: 14px;
  padding: 12px 14px;
  background: #f5f7fa;
  border-radius: 2px;
  border: 1px solid #ebeef5;
}
.result-summary {
  display: flex;
  gap: 20px;
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
}
.result-summary b {
  font-size: 15px;
}
.errors-title {
  font-size: 13px;
  color: #f56c6c;
  font-weight: 600;
  margin-bottom: 6px;
}
.result-errors ul {
  margin: 0;
  padding-left: 20px;
  font-size: 12px;
  color: #606266;
  line-height: 1.8;
}
</style>
