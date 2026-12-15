<template>
  <div class="stat-page">
    <!-- 顶部面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>统计分析</el-breadcrumb-item>
        <el-breadcrumb-item>申请单按月统计</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 筛选条件 -->
    <div class="filter-bar">
      <div class="filter-left">
        <span class="filter-title">申请单按月统计</span>
        <span class="filter-sub">答复状态堆积</span>
      </div>
      <div class="filter-right">
        <span class="filter-label">时间区间</span>
        <el-date-picker
          v-model="monthRange"
          type="monthrange"
          range-separator="至"
          start-placeholder="起始月份"
          end-placeholder="结束月份"
          value-format="yyyy-MM"
          style="width: 260px;"
          @change="loadData"
        />
        <el-button type="primary" icon="el-icon-search" size="small" @click="loadData">查询</el-button>
        <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
      </div>
    </div>

    <!-- KPI 概览 -->
    <div class="kpi-row">
      <div class="kpi-card">
        <div class="kpi-label">区间申请单总数</div>
        <div class="kpi-value">{{ yearTotal }}</div>
        <div class="kpi-foot">{{ monthRangeLabel }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">已答复</div>
        <div class="kpi-value" style="color:#27ae60;">{{ yearAnswered }}</div>
        <div class="kpi-foot">占比 {{ answeredRatio }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">未答复</div>
        <div class="kpi-value" style="color:#f5a623;">{{ yearTotal - yearAnswered }}</div>
        <div class="kpi-foot">占比 {{ unansweredRatio }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">月均申请单</div>
        <div class="kpi-value">{{ monthAvg }}</div>
        <div class="kpi-foot">按 {{ monthCount }} 个月平均</div>
      </div>
    </div>

    <div v-loading="loading">
      <!-- 趋势图：堆积柱状图（未答复在下，已答复在上）+ 总数折线 -->
      <div class="panel-block chart-block">
        <div class="panel-title">
          <i class="el-icon-data-analysis" style="color:#026dc6;" /> 申请单按月统计（答复状态堆积）
        </div>
        <div ref="comboChart" class="chart-canvas" />
      </div>
    </div>
  </div>
</template>

<script>
import * as echarts from 'echarts'
require('echarts/theme/macarons')
import { statMonthlyApply } from '@/api/xxgk/stat'

const COLOR_ANSWERED = '#27ae60'   // 绿色：已答复（在上）
const COLOR_UNANSWERED = '#f5a623' // 橙色：未答复（在下）

export default {
  name: 'XxgkStatMonthly',
  data() {
    // 默认最近 12 个月
    const now = new Date()
    const end = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
    const startDate = new Date(now.getFullYear(), now.getMonth() - 11, 1)
    const start = `${startDate.getFullYear()}-${String(startDate.getMonth() + 1).padStart(2, '0')}`
    return {
      loading: false,
      monthRange: [start, end],
      comboChart: null,
      data: { months: [], total: [], answered: [], unanswered: [], yearTotal: 0, yearAnswered: 0 }
    }
  },
  computed: {
    yearTotal() { return this.data.yearTotal || 0 },
    yearAnswered() { return this.data.yearAnswered || 0 },
    answeredRatio() {
      return this.yearTotal ? ((this.yearAnswered / this.yearTotal) * 100).toFixed(1) : '0.0'
    },
    unansweredRatio() {
      const ua = this.yearTotal - this.yearAnswered
      return this.yearTotal ? ((ua / this.yearTotal) * 100).toFixed(1) : '0.0'
    },
    monthAvg() {
      const arr = this.data.total || []
      return arr.length ? Math.round(arr.reduce((a, b) => a + b, 0) / arr.length) : 0
    },
    monthCount() {
      return (this.data.total || []).length || 1
    },
    monthRangeLabel() {
      if (this.monthRange && this.monthRange.length === 2) {
        return `${this.monthRange[0]} 至 ${this.monthRange[1]}`
      }
      return ''
    }
  },
  mounted() {
    this.$nextTick(() => {
      this.initCharts()
      this.loadData()
      window.addEventListener('resize', this.resizeCharts)
    })
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.resizeCharts)
    this.comboChart && this.comboChart.dispose()
    this.comboChart = null
  },
  methods: {
    initCharts() {
      this.comboChart = echarts.init(this.$refs.comboChart, 'macarons')
    },
    loadData() {
      if (!this.monthRange || this.monthRange.length !== 2) { this.resetQuery(); return }
      this.loading = true
      statMonthlyApply({ startMonth: this.monthRange[0], endMonth: this.monthRange[1] }).then(res => {
        this.data = res.data || {}
        this.renderCombo()
      }).finally(() => {
        this.loading = false
      })
    },
    renderCombo() {
      if (!this.comboChart) return
      this.comboChart.setOption({
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          formatter: function (params) {
            const month = params[0].axisValue
            const total = params.reduce((s, p) => s + (p.value || 0), 0)
            let html = month + '月<br/>'
            params.forEach(p => {
              html += `${p.marker} ${p.seriesName}：<b>${p.value}</b> 件<br/>`
            })
            html += `合计：<b>${total}</b> 件`
            return html
          }
        },
        legend: { data: ['未答复', '已答复', '申请总数'], bottom: 0 },
        grid: { top: 40, left: '3%', right: '4%', bottom: 40, containLabel: true },
        xAxis: [{
          type: 'category',
          data: this.data.months || [],
          axisTick: { alignWithLabel: true }
        }],
        yAxis: [{ type: 'value', name: '申请数（件）' }],
        series: [
          {
            name: '未答复',
            type: 'bar',
            stack: 'total',
            barWidth: '45%',
            itemStyle: { color: COLOR_UNANSWERED },
            data: this.data.unanswered || [],
            animationDuration: 1500
          },
          {
            name: '已答复',
            type: 'bar',
            stack: 'total',
            barWidth: '45%',
            itemStyle: { color: COLOR_ANSWERED, borderRadius: [4, 4, 0, 0] },
            data: this.data.answered || [],
            animationDuration: 1500
          },
          {
            name: '申请总数',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            itemStyle: { color: '#2c3e50' },
            lineStyle: { width: 0.8, color: '#074FA0' },
            data: this.data.total || []
          }
        ]
      }, true)
    },
    resizeCharts() {
      this.comboChart && this.comboChart.resize()
    },
    resetQuery() {
      const now = new Date()
      const end = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
      const startDate = new Date(now.getFullYear(), now.getMonth() - 11, 1)
      const start = `${startDate.getFullYear()}-${String(startDate.getMonth() + 1).padStart(2, '0')}`
      this.monthRange = [start, end]
      this.loadData()
    }
  }
}
</script>

<style scoped>
.stat-page {
  padding: 14px 16px 20px;
  background: #f1f2f2;
  min-height: calc(100vh - 50px);
}
.page-header {
  margin-bottom: 12px;
}

/* 筛选栏 */
.filter-bar {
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
.filter-left {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.filter-title {
  font-size: 16px;
  font-weight: 700;
  color: #303133;
  padding-left: 10px;
  border-left: 3px solid #026dc6;
  line-height: 16px;
}
.filter-sub {
  font-size: 12px;
  color: #909399;
}
.filter-right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.filter-label {
  font-size: 13px;
  color: #606266;
  margin-right: 2px;
}
.filter-right .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
  border-radius: 5px;
}
.filter-right .el-button--default {
  background-color: #fff;
  border: 1px solid #026dc6;
  color: #026dc6;
  border-radius: 5px;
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

/* 图表块 */
.panel-block {
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  padding: 16px 20px;
  margin-bottom: 12px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
}
.panel-block:last-child {
  margin-bottom: 0;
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
.chart-canvas {
  width: 100%;
  height: 360px;
}
</style>
