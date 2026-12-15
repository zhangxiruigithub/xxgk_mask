// 信息公开 - 统计分析 Mock（xxgk_stat）
// 统计事项：办理单
import Mock from 'mockjs'

console.log('✅ xxgkStat.js 加载成功')

// 解析查询参数中的年份
function getYear(options) {
  const url = new URL('http://x' + options.url)
  return url.searchParams.get('year') || '2026'
}

// 1. 申请主体类型统计（饼图）：个人申请 / 企业申请
Mock.mock(/\/dev-api\/xxgk\/stat\/applicantType(\?.*)?$/, 'get', function(options) {
  const year = getYear(options)
  // 基础数据按年份微调
  const base = { '2026': { personal: 850, enterprise: 620 }, '2025': { personal: 720, enterprise: 540 } }
  const d = base[year] || base['2026']
  return {
    code: 200,
    msg: '查询成功',
    data: {
      year,
      total: d.personal + d.enterprise,
      legend: ['个人申请', '企业申请'],
      series: [
        { value: d.personal, name: '个人申请' },
        { value: d.enterprise, name: '企业申请' }
      ]
    }
  }
})

// 2. 答复状态统计（饼图）：已答复 / 未答复
Mock.mock(/\/dev-api\/xxgk\/stat\/answerStatus(\?.*)?$/, 'get', function(options) {
  const year = getYear(options)
  const base = { '2026': { answered: 850, unanswered: 420 }, '2025': { answered: 720, unanswered: 380 } }
  const d = base[year] || base['2026']
  return {
    code: 200,
    msg: '查询成功',
    data: {
      year,
      total: d.answered + d.unanswered,
      legend: ['已答复', '未答复'],
      series: [
        { value: d.answered, name: '已答复' },
        { value: d.unanswered, name: '未答复' }
      ]
    }
  }
})

// 3. 申请书按月统计（趋势 + 答复状态堆积）
Mock.mock(/\/dev-api\/xxgk\/stat\/monthlyApply(\?.*)?$/, 'get', function(options) {
  const year = getYear(options)
  const base = {
    '2026': {
      months: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12],
      total: [120, 200, 150, 80, 70, 110, 130, 140, 100, 90, 85, 75],
      answered: [80, 140, 110, 60, 55, 85, 100, 110, 80, 70, 65, 58],
      unanswered: [40, 60, 40, 20, 15, 25, 30, 30, 20, 20, 20, 17]
    },
    '2025': {
      months: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12],
      total: [95, 170, 130, 70, 60, 95, 115, 120, 85, 75, 70, 65],
      answered: [65, 115, 95, 50, 45, 70, 85, 90, 65, 55, 52, 48],
      unanswered: [30, 55, 35, 20, 15, 25, 30, 30, 20, 20, 18, 17]
    }
  }
  const d = base[year] || base['2026']
  const yearTotal = d.total.reduce((a, b) => a + b, 0)
  const yearAnswered = d.answered.reduce((a, b) => a + b, 0)
  return {
    code: 200,
    msg: '查询成功',
    data: {
      year,
      months: d.months,
      total: d.total,
      answered: d.answered,
      unanswered: d.unanswered,
      yearTotal,
      yearAnswered
    }
  }
})

// 4. 用途类型按月统计（堆叠柱状）
Mock.mock(/\/dev-api\/xxgk\/stat\/monthlyUsage(\?.*)?$/, 'get', function(options) {
  const year = getYear(options)
  const base = {
    '2026': {
      months: ['一月', '二月', '三月', '四月', '五月', '六月', '七月'],
      production: [45, 75, 60, 30, 25, 40, 50],
      life: [35, 60, 45, 25, 20, 35, 40],
      research: [25, 40, 30, 15, 15, 20, 25],
      other: [15, 25, 15, 10, 10, 15, 15]
    },
    '2025': {
      months: ['一月', '二月', '三月', '四月', '五月', '六月', '七月'],
      production: [35, 65, 50, 25, 20, 35, 45],
      life: [30, 50, 40, 20, 18, 30, 35],
      research: [20, 35, 25, 12, 12, 18, 22],
      other: [10, 20, 15, 8, 10, 12, 13]
    }
  }
  const d = base[year] || base['2026']
  const yearTotal = d.production.reduce((a, b) => a + b, 0) +
    d.life.reduce((a, b) => a + b, 0) +
    d.research.reduce((a, b) => a + b, 0) +
    d.other.reduce((a, b) => a + b, 0)
  return {
    code: 200,
    msg: '查询成功',
    data: {
      year,
      months: d.months,
      legend: ['生产需要', '生活需要', '科研需要', '其他用途'],
      series: [
        { name: '生产需要', data: d.production },
        { name: '生活需要', data: d.life },
        { name: '科研需要', data: d.research },
        { name: '其他用途', data: d.other }
      ],
      yearTotal
    }
  }
})
