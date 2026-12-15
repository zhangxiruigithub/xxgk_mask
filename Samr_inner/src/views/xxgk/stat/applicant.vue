<template>
  <div class="stat-page">
    <!-- 顶部面包屑 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>统计分析</el-breadcrumb-item>
        <el-breadcrumb-item>申请主体类型统计</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 筛选条件 -->
    <div class="filter-bar">
      <div class="filter-left">
        <span class="filter-title">申请主体类型统计</span>
      </div>
      <div class="filter-right">
        <span class="filter-label">时间范围</span>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="起始日期"
          end-placeholder="结束日期"
          value-format="yyyy-MM-dd"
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
        <div class="kpi-label">区间申请总数</div>
        <div class="kpi-value">{{ data.total || 0 }}</div>
        <div class="kpi-foot">{{ dateRangeLabel }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">个人申请</div>
        <div class="kpi-value" style="color:#2f80ed;">{{ data.personalTotal || 0 }}</div>
        <div class="kpi-foot">占比 {{ personalRatio }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">企业申请</div>
        <div class="kpi-value" style="color:#9ad64b;">{{ data.enterpriseTotal || 0 }}</div>
        <div class="kpi-foot">占比 {{ enterpriseRatio }}%</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">完成率</div>
        <div class="kpi-value" style="color:#27ae60;">{{ completionRatio }}%</div>
        <div class="kpi-foot">已完成 {{ data.completedSum || 0 }} / 未完成 {{ data.uncompletedSum || 0 }}</div>
      </div>
    </div>

    <div v-loading="loading">
      <!-- 堆积柱：个人/企业 × 完成/未完成 -->
      <div class="panel-block" style="margin-bottom:12px;">
        <div class="panel-title">
          <i class="el-icon-data-analysis" style="color:#026dc6;" /> 申请主体 × 完成状态（堆积柱）
        </div>
        <div ref="stackChart" class="chart-canvas-lg" />
      </div>

      <!-- 双环形图 -->
      <div class="ring-row">
        <div class="panel-block ring-block">
          <div class="panel-title">
            <i class="el-icon-pie-chart" style="color:#2f80ed;" /> 个人申请 · 完成状态
          </div>
          <div ref="ringPersonal" class="chart-canvas" />
        </div>
        <div class="panel-block ring-block">
          <div class="panel-title">
            <i class="el-icon-pie-chart" style="color:#9ad64b;" /> 企业申请 · 完成状态
          </div>
          <div ref="ringEnterprise" class="chart-canvas" />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import * as echarts from 'echarts'
require('echarts/theme/macarons')
import { statSubjectCompletion } from '@/api/xxgk/stat'

// 颜色
const COLOR_DONE = '#074FA0'      // 深蓝色：已完成（在上）
const COLOR_UNDONE = '#409EFF'   // 浅蓝色：未完成（在下）
const COLOR_PERSONAL = '#2f80ed' // 蓝色：个人
const COLOR_ENT = '#9ad64b'      // 黄绿色：企业

export default {
  name: 'XxgkStatApplicant',
  data() {
    // 默认当年 1月1日 ~ 今天
    const now = new Date()
    const y = now.getFullYear()
    const end = `${y}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
    const start = `${y}-01-01`
    return {
      loading: false,
      dateRange: [start, end],
      stackChart: null,
      ringPersonal: null,
      ringEnterprise: null,
      data: {}
    }
  },
  computed: {
    personalRatio() {
      const t = this.data.total || 0
      return t ? (((this.data.personalTotal || 0) / t) * 100).toFixed(1) : '0.0'
    },
    enterpriseRatio() {
      const t = this.data.total || 0
      return t ? (((this.data.enterpriseTotal || 0) / t) * 100).toFixed(1) : '0.0'
    },
    completionRatio() {
      const t = this.data.total || 0
      return t ? (((this.data.completedSum || 0) / t) * 100).toFixed(1) : '0.0'
    },
    dateRangeLabel() {
      if (this.dateRange && this.dateRange.length === 2) {
        return `${this.dateRange[0]} 至 ${this.dateRange[1]}`
      }
      return ''
    }
  },
  mounted() {
    const now = new Date()
    const y = now.getFullYear()
    const end = `${y}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
    const start = `${y}-01-01`
    this.dateRange = [start, end]

    this.$nextTick(() => {
      this.initCharts()
      this.loadData()
      window.addEventListener('resize', this.resizeCharts)
    })
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.resizeCharts)
    this.stackChart && this.stackChart.dispose()
    this.ringPersonal && this.ringPersonal.dispose()
    this.ringEnterprise && this.ringEnterprise.dispose()
    this.stackChart = null
    this.ringPersonal = null
    this.ringEnterprise = null
  },
  methods: {
    initCharts() {
      this.stackChart = echarts.init(this.$refs.stackChart, 'macarons')
      this.ringPersonal = echarts.init(this.$refs.ringPersonal, 'macarons')
      this.ringEnterprise = echarts.init(this.$refs.ringEnterprise, 'macarons')
    },
    loadData() {
      if (!this.dateRange || this.dateRange.length !== 2) { this.resetQuery(); return }
      this.loading = true
      statSubjectCompletion({ startDate: this.dateRange[0], endDate: this.dateRange[1] }).then(res => {
        this.data = res.data || {}
        this.renderStack()
        this.renderRings()
      }).finally(() => {
        this.loading = false
      })
    },
    /* ====== 堆积柱 ====== */
    renderStack() {
      if (!this.stackChart) return
      const subjects = this.data.subjects || ['个人', '企业']
      const uncomp = this.data.uncompleted || [0, 0]
      const comp = this.data.completed || [0, 0]
      this.stackChart.setOption({
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          formatter: function (params) {
            const subj = params[0].axisValue
            let html = subj + '<br/>'
            let total = 0
            params.forEach(p => {
              html += `${p.marker} ${p.seriesName}：<b>${p.value}</b> 件<br/>`
              total += p.value || 0
            })
            html += `合计：<b>${total}</b> 件`
            return html
          }
        },
        legend: { data: ['未完成', '已完成'], bottom: 0 },
        grid: { top: 30, left: '3%', right: '4%', bottom: 40, containLabel: true },
        xAxis: [{ type: 'category', data: subjects, axisTick: { alignWithLabel: true } }],
        yAxis: [{ type: 'value', name: '申请数（件）' }],
        series: [
          {
            name: '未完成',
            type: 'bar',
            stack: 'total',
            barWidth: '10%',
            itemStyle: { color: COLOR_UNDONE },
            data: uncomp,
            animationDuration: 1200
          },
          {
            name: '已完成',
            type: 'bar',
            stack: 'total',
            barWidth: '10%',
            itemStyle: { color: COLOR_DONE, borderRadius: [4, 4, 0, 0] },
            data: comp,
            animationDuration: 1200
          }
        ]
      }, true)
    },
    /* ====== 双环形图 ====== */
    renderRings() {
      if (!this.ringPersonal || !this.ringEnterprise) return

      // 个人环
      const pTotal = (this.data.personalTotal || 0)
      const pComp = (this.data.personalCompleted || 0)
      const pUncomp = (this.data.personalUncompleted || 0)
      this.ringPersonal.setOption({
        tooltip: { trigger: 'item', formatter: '{b}：{c} ({d}%)' },
        legend: { bottom: 0, data: ['已完成', '未完成'] },
        color: [COLOR_DONE, COLOR_UNDONE],
        graphic: [{
          type: 'text', left: 'center', top: '42%',
          style: { text: `${pTotal}`, fontSize: 28, fontWeight: 'bold', fill: COLOR_PERSONAL }
        }, {
          type: 'text', left: 'center', top: '55%',
          style: { text: '个人申请', fontSize: 12, fill: '#909399' }
        }],
        series: [{
          name: '个人完成状态',
          type: 'pie',
          radius: ['48%', '70%'],
          center: ['50%', '50%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: '#fff', borderWidth: 2 },
          label: {
            show: true,
            formatter: function (p) {
              if (!p.value || p.value === 0) return `${p.name}\n-`
              return `${p.name}\n${p.value} (${p.percent}%)`
            }
          },
          data: [
            { value: pComp, name: '已完成' },
            { value: pUncomp, name: '未完成' }
          ]
        }]
      }, true)

      // 企业环
      const eTotal = (this.data.enterpriseTotal || 0)
      const eComp = (this.data.enterpriseCompleted || 0)
      const eUncomp = (this.data.enterpriseUncompleted || 0)
      this.ringEnterprise.setOption({
        tooltip: { trigger: 'item', formatter: '{b}：{c} ({d}%)' },
        legend: { bottom: 0, data: ['已完成', '未完成'] },
        color: [COLOR_DONE, COLOR_UNDONE],
        graphic: [{
          type: 'text', left: 'center', top: '42%',
          style: { text: `${eTotal}`, fontSize: 28, fontWeight: 'bold', fill: COLOR_ENT }
        }, {
          type: 'text', left: 'center', top: '55%',
          style: { text: '企业申请', fontSize: 12, fill: '#909399' }
        }],
        series: [{
          name: '企业完成状态',
          type: 'pie',
          radius: ['48%', '70%'],
          center: ['50%', '50%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: '#fff', borderWidth: 2 },
          label: {
            show: true,
            formatter: function (p) {
              if (!p.value || p.value === 0) return `${p.name}\n-`
              return `${p.name}\n${p.value} (${p.percent}%)`
            }
          },
          data: [
            { value: eComp, name: '已完成' },
            { value: eUncomp, name: '未完成' }
          ]
        }]
      }, true)
    },
    resizeCharts() {
      this.stackChart && this.stackChart.resize()
      this.ringPersonal && this.ringPersonal.resize()
      this.ringEnterprise && this.ringEnterprise.resize()
    },
    resetQuery() {
      const now = new Date()
      const y = now.getFullYear()
      const end = `${y}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
      const start = `${y}-01-01`
      this.dateRange = [start, end]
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

/* 图表 */
.panel-block {
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  padding: 16px 20px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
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
.chart-canvas-lg {
  width: 100%;
  height: 360px;
}
.chart-canvas {
  width: 100%;
  height: 300px;
}
.ring-row {
  display: flex;
  gap: 12px;
}
.ring-block {
  flex: 1;
}
</style>
