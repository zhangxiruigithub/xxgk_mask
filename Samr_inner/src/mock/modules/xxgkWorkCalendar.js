// 信息公开 - 工作日历 Mock（xxgk_work_calendar）
// 字段参照：doc/domain/XxgkWorkCalendar.java
import Mock from 'mockjs'

console.log('✅ xxgkWorkCalendar.js 加载成功')

// 日期类型映射
const dateTypeMap = {
  WORKDAY: { label: '工作日', tagType: 'success', color: '#67c23a' },
  WEEKEND: { label: '周末', tagType: 'info', color: '#909399' },
  HOLIDAY: { label: '法定节假日', tagType: 'danger', color: '#f56c6c' },
  ADJUSTED_WORKDAY: { label: '调休工作日', tagType: 'warning', color: '#e6a23c' }
}

// 2026 年法定节假日配置（开始日期、结束日期、节假日名称）
const holidays2026 = [
  { start: '2026-01-01', end: '2026-01-03', name: '元旦' },
  { start: '2026-02-08', end: '2026-02-14', name: '春节' },
  { start: '2026-04-04', end: '2026-04-06', name: '清明节' },
  { start: '2026-05-01', end: '2026-05-05', name: '劳动节' },
  { start: '2026-06-19', end: '2026-06-21', name: '端午节' },
  { start: '2026-09-25', end: '2026-09-27', name: '中秋节' },
  { start: '2026-10-01', end: '2026-10-07', name: '国庆节' }
]

// 调休工作日配置（补班）
const adjustedWorkdays2026 = [
  '2026-02-07', // 春节前补班（周六）
  '2026-02-15', // 春节后补班（周日）
  '2026-09-26' // 中秋国庆调休（周六，已被中秋覆盖则跳过）
]

// 日期工具
function pad(n) { return n < 10 ? '0' + n : '' + n }
function formatDate(d) {
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
}
function getWeekday(d) {
  // 1=周一 ... 7=周日
  const w = d.getDay()
  return w === 0 ? 7 : w
}
function inRange(dateStr, start, end) {
  return dateStr >= start && dateStr <= end
}
function getHolidayName(dateStr) {
  for (const h of holidays2026) {
    if (inRange(dateStr, h.start, h.end)) return h.name
  }
  return ''
}

// 内存数据存储：calendarDate -> 记录
const calendarStore = new Map()

// 初始化 2026 年数据
function init2026() {
  const start = new Date('2026-01-01')
  const end = new Date('2026-12-31')
  for (let d = new Date(start); d <= end; d.setDate(d.getDate() + 1)) {
    const dateStr = formatDate(d)
    const weekday = getWeekday(d)
    const holidayName = getHolidayName(dateStr)
    const isAdjusted = adjustedWorkdays2026.includes(dateStr) && !holidayName

    let isWorkday, dateType, remark = ''
    if (holidayName) {
      isWorkday = 0
      dateType = 'HOLIDAY'
      remark = holidayName + '放假'
    } else if (isAdjusted) {
      isWorkday = 1
      dateType = 'ADJUSTED_WORKDAY'
      remark = '调休补班'
    } else if (weekday >= 6) {
      isWorkday = 0
      dateType = 'WEEKEND'
      remark = '周末休息'
    } else {
      isWorkday = 1
      dateType = 'WORKDAY'
      remark = '工作日'
    }

    calendarStore.set(dateStr, {
      id: calendarStore.size + 1,
      calendarDate: dateStr,
      isWorkday,
      dateType,
      holidayName,
      calendarYear: 2026,
      calendarMonth: d.getMonth() + 1,
      weekday,
      remark,
      deletedFlg: 0,
      deletedAt: null,
      createBy: 'system',
      createTime: '2026-01-01 00:00:00',
      updateBy: 'system',
      updateTime: '2026-01-01 00:00:00'
    })
  }
}
init2026()

// 装饰记录（附加展示字段）
function decorate(row) {
  if (!row) return null
  const t = dateTypeMap[row.dateType] || { label: row.dateType, tagType: 'info', color: '#909399' }
  return {
    ...row,
    dateTypeLabel: t.label,
    dateTypeTagType: t.tagType,
    dateTypeColor: t.color,
    isWorkdayLabel: row.isWorkday === 1 ? '是' : '否'
  }
}

// 月度列表查询
Mock.mock(/\/dev-api\/xxgk\/workCalendar\/list(\?.*)?$/, 'get', function(options) {
  const url = new URL('http://x' + options.url)
  // 参数名与后端 XxgkWorkCalendar 绑定字段一致（calendarYear/calendarMonth），兼容旧名 year/month（20261121）
  const year = parseInt(url.searchParams.get('calendarYear') || url.searchParams.get('year') || '2026')
  const month = url.searchParams.get('calendarMonth') || url.searchParams.get('month') // 1-12
  const rows = []
  calendarStore.forEach(row => {
    if (row.calendarYear === year && (!month || row.calendarMonth === parseInt(month))) {
      if (row.deletedFlg === 0) rows.push(decorate(row))
    }
  })
  rows.sort((a, b) => a.calendarDate.localeCompare(b.calendarDate))
  return { code: 200, msg: '查询成功', rows, total: rows.length }
})

// 单日详细
Mock.mock(/\/dev-api\/xxgk\/workCalendar\/\d{4}-\d{2}-\d{2}$/, 'get', function(options) {
  const m = options.url.match(/\/xxgk\/workCalendar\/(\d{4}-\d{2}-\d{2})/)
  const date = m ? m[1] : ''
  const row = calendarStore.get(date)
  if (row && row.deletedFlg === 0) {
    return { code: 200, msg: '查询成功', data: decorate(row) }
  }
  // 不存在则按默认规则生成
  const d = new Date(date)
  const weekday = getWeekday(d)
  const holidayName = getHolidayName(date)
  const isAdjusted = adjustedWorkdays2026.includes(date) && !holidayName
  let isWorkday, dateType, remark = ''
  if (holidayName) {
    isWorkday = 0
    dateType = 'HOLIDAY'
    remark = holidayName + '放假'
  } else if (isAdjusted) {
    isWorkday = 1
    dateType = 'ADJUSTED_WORKDAY'
    remark = '调休补班'
  } else if (weekday >= 6) {
    isWorkday = 0
    dateType = 'WEEKEND'
    remark = '周末休息'
  } else {
    isWorkday = 1
    dateType = 'WORKDAY'
    remark = '工作日'
  }
  return {
    code: 200,
    msg: '查询成功',
    data: decorate({
      id: null,
      calendarDate: date,
      isWorkday,
      dateType,
      holidayName,
      calendarYear: d.getFullYear(),
      calendarMonth: d.getMonth() + 1,
      weekday,
      remark,
      deletedFlg: 0,
      deletedAt: null,
      createBy: 'system',
      createTime: '',
      updateBy: '',
      updateTime: ''
    })
  }
})

// 新增/更新（按 calendarDate upsert）
Mock.mock(/\/dev-api\/xxgk\/workCalendar$/, 'post', function(options) {
  let body = {}
  try { body = JSON.parse(options.body) } catch (e) { body = {} }
  const date = body.calendarDate
  if (!date) return { code: 500, msg: 'calendarDate 不能为空' }
  const existing = calendarStore.get(date) || {}
  const weekday = getWeekday(new Date(date))
  const newRow = {
    ...existing,
    ...body,
    calendarDate: date,
    calendarYear: parseInt(date.substring(0, 4)),
    calendarMonth: parseInt(date.substring(5, 7)),
    weekday,
    deletedFlg: 0,
    deletedAt: null,
    updateBy: 'admin',
    updateTime: Mock.mock('@now("yyyy-MM-dd HH:mm:ss")')
  }
  if (!newRow.id) newRow.id = (calendarStore.size + 1)
  if (!newRow.createBy) newRow.createBy = 'admin'
  if (!newRow.createTime) newRow.createTime = Mock.mock('@now("yyyy-MM-dd HH:mm:ss")')
  calendarStore.set(date, newRow)
  return { code: 200, msg: '保存成功', data: decorate(newRow) }
})

// 删除（按日期）
Mock.mock(/\/dev-api\/xxgk\/workCalendar\/.+$/, 'delete', function(options) {
  const m = options.url.match(/\/xxgk\/workCalendar\/(.+)$/)
  const dates = (m ? m[1] : '').split(',')
  dates.forEach(date => {
    const row = calendarStore.get(date)
    if (row) {
      row.deletedFlg = 1
      row.deletedAt = Mock.mock('@now("yyyy-MM-dd HH:mm:ss")')
    }
  })
  return { code: 200, msg: '删除成功' }
})

// 导入
Mock.mock(/\/dev-api\/xxgk\/workCalendar\/import$/, 'post', function(options) {
  // 模拟导入：从 body 中提取文件名，简单返回成功
  const fileName = options.body && options.body.match(/filename="([^"]+)"/)
  const name = fileName ? fileName[1] : '工作日历导入.xlsx'
  return {
    code: 200,
    msg: '导入成功',
    data: {
      fileName: name,
      totalRows: 365,
      successRows: 362,
      failRows: 3,
      failMessages: [
        '第 12 行：日期格式错误（应为 yyyy-MM-dd）',
        '第 45 行：日期类型字段缺失',
        '第 89 行：重复的日历日期'
      ]
    }
  }
})

// 下载模板
Mock.mock(/\/dev-api\/xxgk\/workCalendar\/importTemplate$/, 'get', function() {
  return { code: 200, msg: '下载成功' }
})
