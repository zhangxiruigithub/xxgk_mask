<template>
  <div class="stat-page">
    <!-- 顶部面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>统计分析</el-breadcrumb-item>
        <el-breadcrumb-item>获取信息方式统计</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 筛选条件 -->
    <div class="filter-bar">
      <div class="filter-left">
        <span class="filter-title">获取信息方式统计</span>
      </div>
      <div class="filter-right">
        <span class="filter-label">统计区间</span>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="yyyy-MM-dd"
          style="width: 240px;"
        />
        <el-button type="primary" icon="el-icon-search" size="small" @click="loadData">查询</el-button>
        <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
      </div>
    </div>

    <!-- KPI 概览 -->
    <div class="kpi-row">
      <div class="kpi-card">
        <div class="kpi-label">区间申请总数</div>
        <div class="kpi-value">{{ yearTotal }}</div>
        <div class="kpi-foot">{{ dateRangeLabel }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">邮寄</div>
        <div class="kpi-value" :style="{ color: COLORS[3] }">{{ mailTotal }}</div>
        <div class="kpi-foot">占比 {{ mailRatio }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">在线平台</div>
        <div class="kpi-value" :style="{ color: COLORS[2] }">{{ onlineTotal }}</div>
        <div class="kpi-foot">占比 {{ onlineRatio }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">当面领取</div>
        <div class="kpi-value" :style="{ color: COLORS[1] }">{{ selfPickupTotal }}</div>
        <div class="kpi-foot">占比 {{ selfPickupRatio }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">电子邮件</div>
        <div class="kpi-value" :style="{ color: COLORS[0] }">{{ emailTotal }}</div>
        <div class="kpi-foot">占比 {{ emailRatio }}%</div>
      </div>
    </div>

    <div v-loading="loading" class="panel-block">
      <div class="panel-title">
        <i class="el-icon-data-line" style="color:#026dc6;" /> 获取信息方式按月统计
      </div>
      <div ref="formatChart" class="chart-canvas" />
    </div>
  </div>
</template>

<script>
import * as echarts from 'echarts'
require('echarts/theme/macarons')
import { statMonthlyInfoFormat } from '@/api/xxgk/stat'

/**
 * 颜色顺序 = service FORMAT_ORDER（底→顶）
 *   COLORS[0] 最底 → 电子邮件
 *   COLORS[1]      → 当面领取
 *   COLORS[2]      → 在线平台
 *   COLORS[3] 最顶 → 邮寄
 */
const COLORS = ['#5b6b8d', '#9ad64b', '#2f80ed', '#f0a050']

/** legend 展示顺序（从上到下：邮寄 → 在线 → 当面 → 电子邮件） */
const LEGEND_TOP_DOWN = ['邮寄', '在线平台', '当面领取', '电子邮件']

/** 默认区间：当年 1/1 ~ 今天 */
function getDefaultDateRange() {
  const now = new Date()
  const y = now.getFullYear()
  const m = String(now.getMonth() + 1).padStart(2, '0')
  const d = String(now.getDate()).padStart(2, '0')
  return [`${y}-01-01`, `${y}-${m}-${d}`]
}

export default {
  name: 'XxgkStatInfoFormat',
  data() {
    return {
      loading: false,
      dateRange: getDefaultDateRange(),
      formatChart: null,
      data: { months: [], legend: [], series: [], yearTotal: 0 },
      // 颜色表（模板里 :style 直接用 COLORS[3] 访问）
      COLORS: COLORS,
      LEGEND_TOP_DOWN: LEGEND_TOP_DOWN
    }
  },
  computed: {
    yearTotal() { return this.data.yearTotal || 0 },
    mailTotal() { return this.getSeriesTotal('邮寄') },
    onlineTotal() { return this.getSeriesTotal('在线平台') },
    selfPickupTotal() { return this.getSeriesTotal('当面领取') },
    emailTotal() { return this.getSeriesTotal('电子邮件') },
    mailRatio() { return this.yearTotal ? ((this.mailTotal / this.yearTotal) * 100).toFixed(1) : '0.0' },
    onlineRatio() { return this.yearTotal ? ((this.onlineTotal / this.yearTotal) * 100).toFixed(1) : '0.0' },
    selfPickupRatio() { return this.yearTotal ? ((this.selfPickupTotal / this.yearTotal) * 100).toFixed(1) : '0.0' },
    emailRatio() { return this.yearTotal ? ((this.emailTotal / this.yearTotal) * 100).toFixed(1) : '0.0' },
    dateRangeLabel() {
      if (this.dateRange && this.dateRange.length === 2) {
        return `${this.dateRange[0]} ~ ${this.dateRange[1]}`
      }
      return ''
    }
  },
  mounted() {
    this.$nextTick(() => {
      this.initChart()
      this.loadData()
      window.addEventListener('resize', this.resizeChart)
    })
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.resizeChart)
    this.formatChart && this.formatChart.dispose()
    this.formatChart = null
  },
  methods: {
    getSeriesTotal(name) {
      const s = (this.data.series || []).find(o => o.name === name)
      return s ? (s.data || []).reduce((a, b) => a + b, 0) : 0
    },
    initChart() {
      this.formatChart = echarts.init(this.$refs.formatChart, 'macarons')
    },
    loadData() {
      this.loading = true
      const params = {
        startDate: this.dateRange ? this.dateRange[0] : null,
        endDate: this.dateRange ? this.dateRange[1] : null
      }
      statMonthlyInfoFormat(params).then(res => {
        this.data = res.data || {}
        this.renderChart()
      }).finally(() => {
        this.loading = false
      })
    },
    renderChart() {
      if (!this.formatChart) return
      const series = (this.data.series || []).map((s, idx) => ({
        name: s.name,
        type: 'bar',
        stack: 'total',
        barWidth: '45%',
        itemStyle: { color: COLORS[idx % COLORS.length] },
        emphasis: { focus: 'series' },
        data: s.data || [],
        animationDuration: 1500
      }))
      this.formatChart.setOption({
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          formatter: function (params) {
            const m = params[0].axisValue
            let html = m + '<br/>'
            let total = 0
            params.forEach(p => {
              html += `${p.marker} ${p.seriesName}：<b>${p.value}</b> 件<br/>`
              total += p.value || 0
            })
            html += `合计：<b>${total}</b> 件`
            return html
          }
        },
        legend: { data: LEGEND_TOP_DOWN, bottom: 0 },
        grid: { top: 30, left: '3%', right: '4%', bottom: 40, containLabel: true },
        xAxis: [{
          type: 'category',
          data: (this.data.months || []).map(m => m + '月'),
          axisTick: { alignWithLabel: true }
        }],
        yAxis: [{ type: 'value', name: '申请数（件）' }],
        series: series
      }, true)
    },
    resizeChart() {
      this.formatChart && this.formatChart.resize()
    },
    resetQuery() {
      this.dateRange = getDefaultDateRange()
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
.page-header { margin-bottom: 12px; }

.filter-bar {
  display: flex; align-items: center; justify-content: space-between;
  background: #fff; padding: 12px 16px; border-radius: 2px;
  border: 1px solid #e8e8e8; margin-bottom: 12px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
}
.filter-left { display: flex; align-items: baseline; gap: 10px; }
.filter-title {
  font-size: 16px; font-weight: 700; color: #303133;
  padding-left: 10px; border-left: 3px solid #026dc6; line-height: 16px;
}
.filter-sub { font-size: 12px; color: #909399; }
.filter-right { display: flex; align-items: center; gap: 8px; }
.filter-label { font-size: 13px; color: #606266; margin-right: 2px; }
.filter-right .el-button--primary { background-color: #026dc6; border-color: #026dc6; border-radius: 5px; }

.kpi-row { display: flex; gap: 12px; margin-bottom: 12px; }
.kpi-card {
  flex: 1; background: #fff; border-radius: 2px; border: 1px solid #e8e8e8;
  padding: 14px 18px; box-shadow: 0 1px 2px rgba(0,0,0,0.03);
  display: flex; flex-direction: column; justify-content: center;
}
.kpi-label { font-size: 13px; color: #909399; margin-bottom: 6px; }
.kpi-value {
  font-size: 26px; font-weight: 700; color: #303133;
  font-family: 'DIN Alternate', Consolas, monospace; line-height: 1.1;
}
.kpi-foot { font-size: 12px; color: #909399; margin-top: 6px; }

.panel-block {
  background: #fff; border-radius: 2px; border: 1px solid #e8e8e8;
  padding: 16px 20px; box-shadow: 0 1px 2px rgba(0,0,0,0.03);
}
.panel-title {
  font-size: 15px; font-weight: 700; color: #303133;
  padding-left: 10px; border-left: 3px solid #026dc6; line-height: 16px;
  margin-bottom: 14px; display: flex; align-items: center;
}
.chart-canvas { width: 100%; height: 420px; }
</style>
