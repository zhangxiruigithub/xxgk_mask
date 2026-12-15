import Mock from 'mockjs'
import workbenchData from './workbench.json'

console.log('✅ xxgkWorkbench.js 加载成功')

// 工作台数据副本（避免修改污染原始 JSON）
const workbenchList = (workbenchData.rows || []).map(item => ({ ...item }))

// 解析 URL 查询参数
function parseQuery(url) {
  const queryStr = (url.split('?')[1] || '').split('#')[0]
  const params = {}
  queryStr.split('&').forEach(pair => {
    if (!pair) return
    const idx = pair.indexOf('=')
    const key = decodeURIComponent(pair.slice(0, idx))
    const value = idx === -1 ? '' : decodeURIComponent(pair.slice(idx + 1))
    if (key) params[key] = value
  })
  return params
}

// 兼容取值：扁平字段 或 嵌套 params[xxx]（addDateRange 会把日期范围放到 params 子对象）
function pick(params, flatKey) {
  return params[flatKey] !== undefined ? params[flatKey] : params['params[' + flatKey + ']']
}

// 统计卡片数量（对齐设计稿 9 张卡片）
function calcStatCounts(list) {
  return {
    PENDING_FORM_REVIEW: list.filter(r => r.procStatus === 'PENDING_FORM_REVIEW').length,
    PENDING_INITIAL_REVIEW: list.filter(r => r.procStatus === 'PENDING_INITIAL_REVIEW').length,
    ABOUT_EXPIRE: list.filter(r => r.procStatus === 'ABOUT_EXPIRE').length,
    EXPIRED: list.filter(r => r.procStatus === 'EXPIRED').length,
    SUPPLEMENT: list.filter(r => r.procStatus === 'SUPPLEMENT').length,
    CONSULT: list.filter(r => r.procStatus === 'CONSULT').length,
    '9': list.filter(r => r.priority === '9').length,
    '1': list.filter(r => r.priority === '1').length
  }
}

// 1. 查询工作台列表（支持分页 + 多条件筛选 + 统计）
Mock.mock(/^\/dev-api\/xxgk\/workbench\/list/, 'get', (options) => {
  const params = parseQuery(options.url)
  const pageNum = parseInt(params.pageNum) || 1
  const pageSize = parseInt(params.pageSize) || 10

  let list = workbenchList.slice()

  const keyword = pick(params, 'keyword')
  if (keyword) {
    const kw = String(keyword).toLowerCase()
    list = list.filter(r =>
      (r.applyNo || '').toLowerCase().includes(kw) ||
      (r.orderNo || '').toLowerCase().includes(kw) ||
      (r.applicantName || '').toLowerCase().includes(kw)
    )
  }
  if (params.applyNo) list = list.filter(r => (r.applyNo || '').indexOf(params.applyNo) >= 0)
  if (params.applicantName) list = list.filter(r => (r.applicantName || '').indexOf(params.applicantName) >= 0)
  if (params.applicantType) list = list.filter(r => String(r.applicantType) === String(params.applicantType))
  if (params.entType) list = list.filter(r => r.entType === params.entType)
  if (params.assignDept) list = list.filter(r => (r.assignDept || '').indexOf(params.assignDept) >= 0)
  if (params.procStatus) list = list.filter(r => r.procStatus === params.procStatus)
  if (params.priority) list = list.filter(r => r.priority === params.priority)
  if (params.answerCategory) list = list.filter(r => r.answerCategory === params.answerCategory)
  if (params.applySource) list = list.filter(r => r.applySource === params.applySource)
  if (params.applyInfoFormat) list = list.filter(r => r.applyInfoFormat === params.applyInfoFormat)
  if (params.orderYear) list = list.filter(r => String(r.orderYear) === String(params.orderYear))
  if (params.answerFlag) list = list.filter(r => String(r.answerFlag) === String(params.answerFlag))

  const beginAcceptAt = pick(params, 'beginAcceptAt')
  const endAcceptAt = pick(params, 'endAcceptAt')
  if (beginAcceptAt) list = list.filter(r => (r.acceptAt || '') >= beginAcceptAt)
  if (endAcceptAt) list = list.filter(r => (r.acceptAt || '') <= endAcceptAt + ' 23:59:59')

  const total = list.length
  const start = (pageNum - 1) * pageSize
  const rows = list.slice(start, start + pageSize)

  return {
    code: 200,
    msg: '查询成功[Mock]',
    total: total,
    statCounts: calcStatCounts(list),
    rows: rows
  }
})

// 2. 查询工作台详情（含申请人信息）
Mock.mock(/^\/dev-api\/xxgk\/workbench\/\d+$/, 'get', (options) => {
  const match = options.url.match(/\/xxgk\/workbench\/(\d+)/)
  const id = match ? parseInt(match[1]) : null
  const row = workbenchList.find(r => r.id === id)
  if (row) {
    return { code: 200, msg: '查询成功[Mock]', data: row }
  }
  return { code: 200, msg: '工作台记录不存在[Mock]', data: null }
})

// 3. 修改工作台（仅备注、答复方式等补充字段）
Mock.mock('/dev-api/xxgk/workbench', 'put', (options) => {
  const body = JSON.parse(options.body || '{}')
  const idx = workbenchList.findIndex(r => r.id === body.id)
  if (idx === -1) {
    return { code: 500, msg: '工作台记录不存在[Mock]' }
  }
  ['answerCategory', 'applyInfoFormat', 'answerInfo', 'remark'].forEach(key => {
    if (body[key] !== undefined) {
      workbenchList[idx][key] = body[key]
    }
  })
  return { code: 200, msg: '修改成功[Mock]' }
})
