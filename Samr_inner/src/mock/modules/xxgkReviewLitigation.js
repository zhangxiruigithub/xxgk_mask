// 信息公开 - 行政复议诉讼统计 Mock（xxgk_review_litigation_stat）
// 字段参照：doc/domain/XxgkReviewLitigationStat.java
import Mock from 'mockjs'

console.log('✅ xxgkReviewLitigation.js 加载成功')

// 周期类型映射
const periodTypeMap = {
  YEAR: { label: '年度', tagType: 'primary', icon: 'el-icon-date' },
  HALF_YEAR: { label: '半年度', tagType: 'success', icon: 'el-icon-files' },
  QUARTER: { label: '季度', tagType: 'warning', icon: 'el-icon-document' },
  MONTH: { label: '月度', tagType: 'info', icon: 'el-icon-time' }
}

// 装饰记录（附加展示字段）
function decorate(row) {
  return {
    ...row,
    periodTypeLabel: periodTypeMap[row.statPeriodType] ? periodTypeMap[row.statPeriodType].label : row.statPeriodType,
    periodTypeTagType: periodTypeMap[row.statPeriodType] ? periodTypeMap[row.statPeriodType].tagType : 'info',
    periodTypeIcon: periodTypeMap[row.statPeriodType] ? periodTypeMap[row.statPeriodType].icon : 'el-icon-document',
    totalCount: (row.reviewCount || 0) + (row.litigationCount || 0),
    deletedFlgLabel: row.deletedFlg === 0 ? '正常' : '已删除'
  }
}

// 列表数据（覆盖近 3 年各周期类型）
const statList = [
  // 2026 年
  {
    id: 1, statYear: 2026, statPeriodType: 'YEAR', statPeriodCode: '2026',
    reviewCount: 38, litigationCount: 12,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2026-01-15 10:30:00',
    remark: '2026 年度汇总数据（预估）', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2026-01-15 10:30:00', updateBy: 'admin', updateTime: '2026-01-15 10:30:00'
  },
  {
    id: 2, statYear: 2026, statPeriodType: 'HALF_YEAR', statPeriodCode: '2026-H1',
    reviewCount: 22, litigationCount: 7,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2026-07-05 14:20:00',
    remark: '2026 上半年行政复议诉讼情况汇总', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2026-07-05 14:20:00', updateBy: 'admin', updateTime: '2026-07-05 14:20:00'
  },
  {
    id: 3, statYear: 2026, statPeriodType: 'QUARTER', statPeriodCode: '2026-Q1',
    reviewCount: 9, litigationCount: 3,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2026-04-08 09:15:00',
    remark: '2026 第一季度统计', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2026-04-08 09:15:00', updateBy: 'admin', updateTime: '2026-04-08 09:15:00'
  },
  {
    id: 4, statYear: 2026, statPeriodType: 'QUARTER', statPeriodCode: '2026-Q2',
    reviewCount: 13, litigationCount: 4,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2026-07-05 14:22:00',
    remark: '2026 第二季度统计', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2026-07-05 14:22:00', updateBy: 'admin', updateTime: '2026-07-05 14:22:00'
  },
  {
    id: 5, statYear: 2026, statPeriodType: 'MONTH', statPeriodCode: '2026-06',
    reviewCount: 5, litigationCount: 2,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2026-07-03 11:00:00',
    remark: '2026 年 6 月月度汇总', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2026-07-03 11:00:00', updateBy: 'admin', updateTime: '2026-07-03 11:00:00'
  },
  // 2025 年
  {
    id: 6, statYear: 2025, statPeriodType: 'YEAR', statPeriodCode: '2025',
    reviewCount: 45, litigationCount: 15,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2026-01-10 16:00:00',
    remark: '2025 年度行政复议诉讼汇总（已结案）', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2026-01-10 16:00:00', updateBy: 'admin', updateTime: '2026-01-10 16:00:00'
  },
  {
    id: 7, statYear: 2025, statPeriodType: 'HALF_YEAR', statPeriodCode: '2025-H1',
    reviewCount: 26, litigationCount: 8,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2025-07-08 10:00:00',
    remark: '2025 上半年汇总', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2025-07-08 10:00:00', updateBy: 'admin', updateTime: '2025-07-08 10:00:00'
  },
  {
    id: 8, statYear: 2025, statPeriodType: 'HALF_YEAR', statPeriodCode: '2025-H2',
    reviewCount: 19, litigationCount: 7,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2026-01-10 16:05:00',
    remark: '2025 下半年汇总', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2026-01-10 16:05:00', updateBy: 'admin', updateTime: '2026-01-10 16:05:00'
  },
  {
    id: 9, statYear: 2025, statPeriodType: 'QUARTER', statPeriodCode: '2025-Q4',
    reviewCount: 11, litigationCount: 4,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2026-01-10 16:10:00',
    remark: '2025 第四季度统计', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2026-01-10 16:10:00', updateBy: 'admin', updateTime: '2026-01-10 16:10:00'
  },
  // 2024 年
  {
    id: 10, statYear: 2024, statPeriodType: 'YEAR', statPeriodCode: '2024',
    reviewCount: 52, litigationCount: 18,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2025-01-12 15:30:00',
    remark: '2024 年度汇总（已结案）', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2025-01-12 15:30:00', updateBy: 'admin', updateTime: '2025-01-12 15:30:00'
  },
  {
    id: 11, statYear: 2024, statPeriodType: 'QUARTER', statPeriodCode: '2024-Q3',
    reviewCount: 14, litigationCount: 5,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2024-10-08 09:45:00',
    remark: '2024 第三季度统计', deletedFlg: 0, deletedAt: null,
    createBy: 'admin', createTime: '2024-10-08 09:45:00', updateBy: 'admin', updateTime: '2024-10-08 09:45:00'
  },
  // 已删除示例
  {
    id: 12, statYear: 2024, statPeriodType: 'MONTH', statPeriodCode: '2024-08',
    reviewCount: 4, litigationCount: 1,
    inputUserId: 'admin', inputUserName: '法规司管理员', inputAt: '2024-09-03 11:20:00',
    remark: '2024 年 8 月月度汇总（已删除：数据重复录入）', deletedFlg: 1, deletedAt: '2024-09-05 10:00:00',
    createBy: 'admin', createTime: '2024-09-03 11:20:00', updateBy: 'admin', updateTime: '2024-09-05 10:00:00'
  }
]

let nextId = statList.length + 1

// 分页查询
Mock.mock(/\/dev-api\/xxgk\/reviewLitigation\/list(\?.*)?$/, 'get', function(options) {
  const url = new URL('http://x' + options.url)
  const pageNum = parseInt(url.searchParams.get('pageNum') || '1')
  const pageSize = parseInt(url.searchParams.get('pageSize') || '10')
  const statYear = url.searchParams.get('statYear')
  const statPeriodType = url.searchParams.get('statPeriodType')
  const statPeriodCode = url.searchParams.get('statPeriodCode')
  const inputUserName = url.searchParams.get('inputUserName')
  const showDeleted = url.searchParams.get('showDeleted')

  let list = statList.slice()
  if (statYear) list = list.filter(o => String(o.statYear) === String(statYear))
  if (statPeriodType) list = list.filter(o => o.statPeriodType === statPeriodType)
  if (statPeriodCode) list = list.filter(o => (o.statPeriodCode || '').toLowerCase().includes(statPeriodCode.toLowerCase()))
  if (inputUserName) list = list.filter(o => (o.inputUserName || '').toLowerCase().includes(inputUserName.toLowerCase()))
  // 默认隐藏已删除
  if (showDeleted !== '1') list = list.filter(o => o.deletedFlg === 0)

  // 按年度降序 + 周期编码降序
  list.sort((a, b) => {
    if (b.statYear !== a.statYear) return b.statYear - a.statYear
    return (b.statPeriodCode || '').localeCompare(a.statPeriodCode || '')
  })

  const total = list.length
  const rows = list.slice((pageNum - 1) * pageSize, pageNum * pageSize).map(decorate)
  return { code: 200, msg: '查询成功', rows, total }
})

// 单条详细
Mock.mock(/\/dev-api\/xxgk\/reviewLitigation\/\d+$/, 'get', function(options) {
  const m = options.url.match(/\/xxgk\/reviewLitigation\/(\d+)/)
  const id = m ? parseInt(m[1]) : 0
  const row = statList.find(o => o.id === id)
  if (row) return { code: 200, msg: '查询成功', data: decorate(row) }
  return { code: 500, msg: '记录不存在', data: null }
})

// 新增
Mock.mock(/\/dev-api\/xxgk\/reviewLitigation$/, 'post', function(options) {
  let body = {}
  try { body = JSON.parse(options.body) } catch (e) { body = {} }
  const now = Mock.mock('@now("yyyy-MM-dd HH:mm:ss")')
  const row = {
    ...body,
    id: nextId++,
    statYear: body.statYear || new Date().getFullYear(),
    deletedFlg: 0,
    deletedAt: null,
    createBy: body.inputUserId || 'admin',
    createTime: now,
    updateBy: body.inputUserId || 'admin',
    updateTime: now
  }
  statList.push(row)
  return { code: 200, msg: '新增成功', data: decorate(row) }
})

// 修改
Mock.mock(/\/dev-api\/xxgk\/reviewLitigation$/, 'put', function(options) {
  let body = {}
  try { body = JSON.parse(options.body) } catch (e) { body = {} }
  const idx = statList.findIndex(o => o.id === body.id)
  if (idx === -1) return { code: 500, msg: '记录不存在' }
  const now = Mock.mock('@now("yyyy-MM-dd HH:mm:ss")')
  statList[idx] = {
    ...statList[idx],
    ...body,
    updateBy: body.inputUserId || 'admin',
    updateTime: now
  }
  return { code: 200, msg: '修改成功', data: decorate(statList[idx]) }
})

// 删除（软删除）
Mock.mock(/\/dev-api\/xxgk\/reviewLitigation\/.+$/, 'delete', function(options) {
  const m = options.url.match(/\/xxgk\/reviewLitigation\/(.+)$/)
  const ids = (m ? m[1] : '').split(',').map(s => parseInt(s)).filter(Boolean)
  const now = Mock.mock('@now("yyyy-MM-dd HH:mm:ss")')
  ids.forEach(id => {
    const row = statList.find(o => o.id === id)
    if (row) {
      row.deletedFlg = 1
      row.deletedAt = now
      row.updateTime = now
    }
  })
  return { code: 200, msg: '删除成功' }
})
