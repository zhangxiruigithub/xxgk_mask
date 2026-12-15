// 信息公开 - 审计操作日志 Mock（xxgk_audit_oper_log）
// 字段参照：doc/domain/XxgkAuditOperLog.java
// auditType 值域 = 后端 StatusEventEnum.code（对应 status_event 字典），由前端 dict-tag 直接渲染，本 mock 不再装饰
import Mock from 'mockjs'

console.log('✅ xxgkAuditOper.js 加载成功')

// 可见性范围映射（detail 页仍展示可见范围标签，保留装饰）
const visibilityScopeMap = {
  PUBLIC: '全员可见',
  INTERNAL: '内部可见',
  RESTRICTED: '受限可见',
  CONFIDENTIAL: '机密'
}

// 审计操作日志列表（12 条，模拟真实业务流转：auditType 全部取自 StatusEventEnum / status_event 字典）
// 后端只记录业务状态机事件，不记录登录/查询/导出等系统操作，故本 mock 不包含此类场景
const auditLogList = [
  {
    id: 1,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '',
    auditType: 'SUBMIT_APPLICATION',
    operationSummary: '提交申请',
    diffDetail: '{"applyNo":"ZXSQ-20260801-0001","applySource":"online","applicantName":"张三"}',
    operatorId: 'USR202608001',
    operatorName: '张三',
    operatorRole: '申请人',
    operateAt: '2026-08-01 09:15:22',
    operateIp: '<IP>',
    displayFlg: 0,
    visibilityScope: 'PUBLIC',
    remark: '外网用户在线提交',
    deletedFlg: 0,
    createTime: '2026-08-01 09:15:22'
  },
  {
    id: 2,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '',
    auditType: 'RECEIVE',
    operationSummary: '收件',
    diffDetail: '{"applyNo":"ZXSQ-20260801-0001","receiveMode":"WINDOW"}',
    operatorId: 'AUTH2025001',
    operatorName: '赵佳佳',
    operatorRole: '受理员',
    operateAt: '2026-08-01 10:02:45',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'PUBLIC',
    remark: '窗口收件确认',
    deletedFlg: 0,
    createTime: '2026-08-01 10:02:45'
  },
  {
    id: 3,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '',
    auditType: 'FORMAL_REVIEW_PASS',
    operationSummary: '形式审查通过',
    diffDetail: '{"beforeStatus":"SUBMITTED","afterStatus":"ACCEPTED","acceptAt":"2026-08-01 10:30:00","deadlineAt":"2026-08-29 10:30:00"}',
    operatorId: 'AUTH2025002',
    operatorName: '李明',
    operatorRole: '审查员',
    operateAt: '2026-08-01 10:30:12',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'PUBLIC',
    remark: '材料齐全，受理',
    deletedFlg: 0,
    createTime: '2026-08-01 10:30:12'
  },
  {
    id: 4,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '公开办字〔2026〕1001号',
    auditType: 'TRANSFER_OA',
    operationSummary: '分拨OA：生成办理单 公开办字〔2026〕1001号',
    diffDetail: '{"beforeStatus":"ACCEPTED","afterStatus":"TRANSFERRED","orderNo":"公开办字〔2026〕1001号","assignDept":"反垄断局","procCount":1}',
    operatorId: 'admin',
    operatorName: '系统管理员',
    operatorRole: '超级管理员',
    operateAt: '2026-08-01 14:05:17',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'PUBLIC',
    remark: '分拨至反垄断局办理',
    deletedFlg: 0,
    createTime: '2026-08-01 14:05:17'
  },
  {
    id: 5,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '公开办字〔2026〕1001号',
    auditType: 'UPLOAD_SUPPLEMENT_DOC',
    operationSummary: '上传补正通知书',
    diffDetail: '{"fileType":"SUPPLEMENT_NOTICE","fileName":"补正通知书.doc","fileSize":105984}',
    operatorId: 'AUTH2025002',
    operatorName: '李明',
    operatorRole: '审查员',
    operateAt: '2026-08-02 11:33:09',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'PUBLIC',
    remark: '要求申请人补充身份证明',
    deletedFlg: 0,
    createTime: '2026-08-02 11:33:09'
  },
  {
    id: 6,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '公开办字〔2026〕1001号',
    auditType: 'UPLOAD_SUPPLEMENT_MATERIAL',
    operationSummary: '上传补正材料',
    diffDetail: '{"fileType":"SUPPLEMENT_MATERIAL","fileName":"身份证扫描件.pdf","fileSize":524288}',
    operatorId: 'USR202608001',
    operatorName: '张三',
    operatorRole: '申请人',
    operateAt: '2026-08-03 09:48:30',
    operateIp: '<IP>',
    displayFlg: 0,
    visibilityScope: 'PUBLIC',
    remark: '外网用户补充材料',
    deletedFlg: 0,
    createTime: '2026-08-03 09:48:30'
  },
  {
    id: 7,
    applyNo: 'ZXSQ-20260805-0007',
    orderNo: '',
    auditType: 'FORMAL_REVIEW_REJECT',
    operationSummary: '形式审查驳回',
    diffDetail: '{"beforeStatus":"SUBMITTED","afterStatus":"NEED_MODIFY","rejectReason":"申请内容不明确，需补正"}',
    operatorId: 'AUTH2025003',
    operatorName: '王芳',
    operatorRole: '审查员',
    operateAt: '2026-08-05 15:12:08',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'PUBLIC',
    remark: '退回申请人补正',
    deletedFlg: 0,
    createTime: '2026-08-05 15:12:08'
  },
  {
    id: 8,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '公开办字〔2026〕1001号',
    auditType: 'UPLOAD_CONSULT_DOC',
    operationSummary: '发出征询函',
    diffDetail: '{"fileType":"CONSULT_LETTER","fileName":"征询函-价格司.doc","consultDept":"价格司"}',
    operatorId: 'AUTH2025002',
    operatorName: '李明',
    operatorRole: '审查员',
    operateAt: '2026-08-06 10:20:55',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'INTERNAL',
    remark: '向价格司征询相关政策',
    deletedFlg: 0,
    createTime: '2026-08-06 10:20:55'
  },
  {
    id: 9,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '公开办字〔2026〕1001号',
    auditType: 'UPLOAD_DELAY_DOC',
    operationSummary: '延期通知：延长办理期限 15 个工作日',
    diffDetail: '{"beforeDeadline":"2026-08-29","afterDeadline":"2026-09-19","delayDays":15}',
    operatorId: 'AUTH2025002',
    operatorName: '李明',
    operatorRole: '审查员',
    operateAt: '2026-08-20 16:05:42',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'PUBLIC',
    remark: '因征询未回函，依法延期',
    deletedFlg: 0,
    createTime: '2026-08-20 16:05:42'
  },
  {
    id: 10,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '公开办字〔2026〕1001号',
    auditType: 'UPLOAD_REPLY_DOC',
    operationSummary: '上传答复书',
    diffDetail: '{"fileType":"REPLY_DOC","fileName":"政府信息公开答复书.doc","fileSize":204800}',
    operatorId: 'AUTH2025002',
    operatorName: '李明',
    operatorRole: '审查员',
    operateAt: '2026-09-15 14:30:18',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'PUBLIC',
    remark: '作出予以公开答复',
    deletedFlg: 0,
    createTime: '2026-09-15 14:30:18'
  },
  {
    id: 11,
    applyNo: 'ZXSQ-20260801-0001',
    orderNo: '公开办字〔2026〕1001号',
    auditType: 'FINISH_ARCHIVE',
    operationSummary: '办结归档',
    diffDetail: '{"beforeStatus":"ANSWERED","afterStatus":"FINISHED","archiveNo":"DA-2026-1001"}',
    operatorId: 'AUTH2025004',
    operatorName: '陈强',
    operatorRole: '审批员',
    operateAt: '2026-09-18 09:10:33',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'PUBLIC',
    remark: '办理完结，归档入库',
    deletedFlg: 0,
    createTime: '2026-09-18 09:10:33'
  },
  {
    id: 12,
    applyNo: 'ZXSQ-20260810-0015',
    orderNo: '公开办字〔2026〕1015号',
    auditType: 'MANUAL_ADJUST',
    operationSummary: '人工干预：调整办理单文书序号',
    diffDetail: '{"adjustType":"DOC_SEQ","beforeSeq":3,"afterSeq":2,"orderNo":"公开办字〔2026〕1015号"}',
    operatorId: 'admin',
    operatorName: '系统管理员',
    operatorRole: '超级管理员',
    operateAt: '2026-09-20 11:25:07',
    operateIp: '<IP>',
    displayFlg: 1,
    visibilityScope: 'RESTRICTED',
    remark: '人工干预需审计留痕',
    deletedFlg: 0,
    createTime: '2026-09-20 11:25:07'
  }
]

// 分页查询
Mock.mock(/\/dev-api\/xxgk\/auditOper\/list(\?.*)?$/, 'get', function(options) {
  const url = new URL('http://x' + options.url)
  const pageNum = parseInt(url.searchParams.get('pageNum') || '1')
  const pageSize = parseInt(url.searchParams.get('pageSize') || '10')
  const applyNo = url.searchParams.get('applyNo')
  const orderNo = url.searchParams.get('orderNo')
  const auditType = url.searchParams.get('auditType')
  const operatorName = url.searchParams.get('operatorName')
  const operatorRole = url.searchParams.get('operatorRole')
  const visibilityScope = url.searchParams.get('visibilityScope')
  const beginOperateAt = url.searchParams.get('beginOperateAt')
  const endOperateAt = url.searchParams.get('endOperateAt')
  const keyword = url.searchParams.get('keyword')

  let list = auditLogList.slice()
  if (applyNo) list = list.filter(o => (o.applyNo || '').toLowerCase().includes(applyNo.toLowerCase()))
  if (orderNo) list = list.filter(o => (o.orderNo || '').toLowerCase().includes(orderNo.toLowerCase()))
  if (auditType) list = list.filter(o => o.auditType === auditType)
  if (operatorName) list = list.filter(o => (o.operatorName || '').toLowerCase().includes(operatorName.toLowerCase()))
  if (operatorRole) list = list.filter(o => (o.operatorRole || '').toLowerCase().includes(operatorRole.toLowerCase()))
  if (visibilityScope) list = list.filter(o => o.visibilityScope === visibilityScope)
  if (beginOperateAt) list = list.filter(o => o.operateAt >= beginOperateAt)
  if (endOperateAt) list = list.filter(o => o.operateAt <= endOperateAt + ' 23:59:59')
  if (keyword) {
    const kw = keyword.toLowerCase()
    list = list.filter(o =>
      (o.operationSummary || '').toLowerCase().includes(kw) ||
      (o.applyNo || '').toLowerCase().includes(kw) ||
      (o.operatorName || '').toLowerCase().includes(kw) ||
      // 20261122 关键字查询补充办理单号模糊匹配，与后端 Mapper 四列 OR 口径对齐
      (o.orderNo || '').toLowerCase().includes(kw)
    )
  }

  const total = list.length
  // auditType 交由前端 status_event 字典渲染，仅装饰可见范围标签
  const rows = list.slice((pageNum - 1) * pageSize, pageNum * pageSize).map(o => ({
    ...o,
    visibilityScopeLabel: visibilityScopeMap[o.visibilityScope] || o.visibilityScope
  }))
  return { code: 200, msg: '查询成功', rows, total }
})

// 单条详情
Mock.mock(/\/dev-api\/xxgk\/auditOper\/\d+$/, 'get', function(options) {
  const m = options.url.match(/\/xxgk\/auditOper\/(\d+)/)
  const id = m ? parseInt(m[1]) : 0
  const row = auditLogList.find(o => o.id === id)
  if (row) {
    return {
      code: 200, msg: '查询成功',
      data: {
        ...row,
        visibilityScopeLabel: visibilityScopeMap[row.visibilityScope] || row.visibilityScope
      }
    }
  }
  return { code: 500, msg: '记录不存在', data: null }
})

// 删除
Mock.mock(/\/dev-api\/xxgk\/auditOper\/.+$/, 'delete', function() {
  return { code: 200, msg: '删除成功' }
})
