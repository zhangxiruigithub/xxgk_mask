// 信息公开 - 操作日志 Mock（xxgk_biz_oper）
// 数据依据：doc/输入-操作日志场景.md
import Mock from 'mockjs'

const operList = [
  // ===== 场景一：形式审查 =====
  {
    id: 1,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '',
    operType: 'FORMAL_REVIEW_PASS',
    operCategory: 'FORM_REVIEW',
    beforeStatus: 'PENDING',
    afterStatus: 'PASS',
    operAt: '2026-06-19 10:22:38',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '形式审查通过',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"FORM_REVIEW_STATUS":{"before":"PENDING","after":"PASS"}}',
    bizColumn2: '',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-06-19 10:22:38',
    updateTime: '2026-06-19 10:22:38'
  },
  {
    id: 2,
    applyNo: 'ZXSQ-20260701-XYZAB',
    orderNo: '',
    operType: 'FORMAL_REVIEW_REJECT',
    operCategory: 'FORM_REVIEW',
    beforeStatus: 'PENDING',
    afterStatus: 'REJECTED',
    operAt: '2026-07-02 15:45:20',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '形式审查驳回。驳回原因：营业执照扫描件不清晰，需重新上传清晰版本',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"FORM_REVIEW_STATUS":{"before":"PENDING","after":"REJECTED"},"FORM_REJECT_REASON":"营业执照扫描件不清晰，需重新上传清晰版本"}',
    bizColumn2: '',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-07-02 15:45:20',
    updateTime: '2026-07-02 15:45:20'
  },
  // ===== 场景二：关闭申请（初审环节已删除，原"初审通过"数据移除） =====
  {
    id: 4,
    applyNo: 'ZXSQ-20260520-ABCDX',
    orderNo: '',
    operType: 'CLOSE_APPLICATION',
    operCategory: 'CLOSE',
    beforeStatus: 'SUBMITTED',
    afterStatus: 'CLOSED',
    operAt: '2026-05-25 09:30:00',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '关闭申请。关闭类型：申请人主动撤回；关闭备注：申请人电话沟通后确认撤回申请',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"OVERALL_STATUS":{"before":"SUBMITTED","after":"CLOSED"},"CLOSE_REASON_L2":"申请人主动撤回","CLOSE_REASON_DESC":"申请人电话沟通后确认撤回申请"}',
    bizColumn2: '',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-05-25 09:30:00',
    updateTime: '2026-05-25 09:30:00'
  },
  // ===== 场景三：关联OA信息 =====
  {
    id: 5,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1001号',
    operType: 'TRANSFER_OA',
    operCategory: 'OA_BIND',
    beforeStatus: 'ACCEPTED',
    afterStatus: 'PROCESSING',
    operAt: '2026-06-19 14:05:17',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '关联OA信息：公开文书号 公开2026005，办件司局 反垄断局，OA工单号 OA-2026-00512',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"PUBLIC_DOC_NO":"公开2026005","ASSIGN_DEPT":"反垄断局","OA_TASK_ID":"OA-2026-00512"}',
    bizColumn2: '反垄断局',
    bizColumn3: 'OA-2026-00512',
    deletedFlg: 0,
    createTime: '2026-06-19 14:05:17',
    updateTime: '2026-06-19 14:05:17'
  },
  {
    id: 6,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1002号',
    operType: 'TRANSFER_OA',
    operCategory: 'OA_BIND',
    beforeStatus: 'ACCEPTED',
    afterStatus: 'PROCESSING',
    operAt: '2026-06-19 14:08:45',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '关联OA信息：公开文书号 公开2026006，办件司局 科技司，OA工单号 OA-2026-00513',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"PUBLIC_DOC_NO":"公开2026006","ASSIGN_DEPT":"科技司","OA_TASK_ID":"OA-2026-00513"}',
    bizColumn2: '科技司',
    bizColumn3: 'OA-2026-00513',
    deletedFlg: 0,
    createTime: '2026-06-19 14:08:45',
    updateTime: '2026-06-19 14:08:45'
  },
  // ===== 场景四：上传文书 =====
  {
    id: 7,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1001号',
    operType: 'UPLOAD_DELAY_DOC',
    operCategory: 'UPLOAD_DOC',
    beforeStatus: 'IN_PROGRESS',
    afterStatus: 'IN_PROGRESS',
    operAt: '2026-07-05 10:15:00',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '上传延时文书：延期15天，文书生效日期 2026-07-05，延期届满日 2026-08-04',
    fileRequired: 1,
    fileStatus: 'UPLOADED',
    displayFlg: 1,
    bizColumn1: '{"EXT_DAYS":"15天","EXT_NOTICE_AT":"2026-07-05","EXT_END_AT":"2026-08-04"}',
    bizColumn2: '延时文书',
    bizColumn3: '15天',
    deletedFlg: 0,
    createTime: '2026-07-05 10:15:00',
    updateTime: '2026-07-05 10:15:00'
  },
  {
    id: 8,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1001号',
    operType: 'UPLOAD_CONSULT_DOC',
    operCategory: 'UPLOAD_DOC',
    beforeStatus: 'IN_PROGRESS',
    afterStatus: 'IN_PROGRESS',
    operAt: '2026-07-06 09:30:00',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '上传征询文书：征询文书生效日期 2026-07-06，征询截止日 2026-07-20',
    fileRequired: 1,
    fileStatus: 'UPLOADED',
    displayFlg: 1,
    bizColumn1: '{"CONSULT_START_AT":"2026-07-06","CONSULT_DEADLINE":"2026-07-20"}',
    bizColumn2: '征询文书',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-07-06 09:30:00',
    updateTime: '2026-07-06 09:30:00'
  },
  {
    id: 9,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1001号',
    operType: 'UPLOAD_SUPPLY_DOC',
    operCategory: 'UPLOAD_DOC',
    beforeStatus: 'IN_PROGRESS',
    afterStatus: 'IN_PROGRESS',
    operAt: '2026-06-25 11:33:09',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '上传补正文书：补正文书生效日期 2026-06-25，补正通知日期 2026-06-25，补正逾期日期 2026-07-05',
    fileRequired: 1,
    fileStatus: 'UPLOADED',
    displayFlg: 1,
    bizColumn1: '{"SUPP_NOTICE_AT":"2026-06-25","SUPP_NOTIFY_AT":"2026-06-25","SUPP_SUBMIT_DEADLINE":"2026-07-05"}',
    bizColumn2: '补正文书',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-06-25 11:33:09',
    updateTime: '2026-06-25 11:33:09'
  },
  // ===== 场景五：上传补正资料 =====
  {
    id: 10,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '',
    operType: 'UPLOAD_SUPPLY_MATERIAL',
    operCategory: 'UPLOAD_MATERIAL',
    beforeStatus: 'IN_PROGRESS',
    afterStatus: 'IN_PROGRESS',
    operAt: '2026-06-28 16:48:25',
    operUserId: 'AUTH2025001',
    operUserName: '赵佳佳',
    remark: '上传补正资料：补正文件收到日期 2026-06-28，补正时钟开始日期 2026-06-28',
    fileRequired: 1,
    fileStatus: 'UPLOADED',
    displayFlg: 1,
    bizColumn1: '{"SUPP_RECEIVE_AT":"2026-06-28","CLOCK_STATUS":{"before":"STOPPED","after":"RUNNING"}}',
    bizColumn2: '补正资料',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-06-28 16:48:25',
    updateTime: '2026-06-28 16:48:25'
  },
  // ===== 场景六：人工干预 =====
  {
    id: 11,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1002号',
    operType: 'MANUAL_ADJUST',
    operCategory: 'MANUAL',
    beforeStatus: 'IN_PROGRESS',
    afterStatus: 'ABOUT_EXPIRE',
    operAt: '2026-07-10 08:00:00',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '人工干预：优先级由普通调整为重要，预计办结时间 2026-07-18，状态变更为临期。备注：经评估该申请涉及社会公众利益，提升优先级',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"PROC_PRIORITY":"重要","DEADLINE_AT":"2026-07-18","PROC_STATUS":"ABOUT_EXPIRE","LST_REMARK":"经评估该申请涉及社会公众利益，提升优先级"}',
    bizColumn2: '重要',
    bizColumn3: '2026-07-18',
    deletedFlg: 0,
    createTime: '2026-07-10 08:00:00',
    updateTime: '2026-07-10 08:00:00'
  },
  {
    id: 12,
    applyNo: 'ZXSQ-20260805-WANGDL',
    orderNo: '公开办字〔2026〕3007号',
    operType: 'MANUAL_ADJUST',
    operCategory: 'MANUAL',
    beforeStatus: 'PENDING_FORM_REVIEW',
    afterStatus: 'IN_PROGRESS',
    operAt: '2026-08-06 08:50:42',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '人工干预：状态由待形式审查变更为办理中。备注：经电话核实申请人身份信息无误，继续受理流程',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"PROC_PRIORITY":"普通","DEADLINE_AT":"2026-09-05","PROC_STATUS":"IN_PROGRESS","LST_REMARK":"经电话核实申请人身份信息无误，继续受理流程"}',
    bizColumn2: '普通',
    bizColumn3: '2026-09-05',
    deletedFlg: 0,
    createTime: '2026-08-06 08:50:42',
    updateTime: '2026-08-06 08:50:42'
  },
  // ===== 场景七：撤销 =====
  {
    id: 13,
    applyNo: 'ZXSQ-20260515-REVOKED',
    orderNo: '',
    operType: 'REVOKE_USER_INITIATIVE',
    operCategory: 'REVOKE',
    beforeStatus: 'PENDING_FORM_REVIEW',
    afterStatus: 'DRAFT',
    operAt: '2026-05-16 14:20:00',
    operUserId: 'AUTH2025005',
    operUserName: '王大力',
    remark: '用户主动撤销。撤销原因：信息已通过其他渠道获取，不再需要申请公开',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"OVERALL_STATUS":{"before":"PENDING_FORM_REVIEW","after":"DRAFT"},"REVOKE_REASON":"信息已通过其他渠道获取，不再需要申请公开"}',
    bizColumn2: '',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-05-16 14:20:00',
    updateTime: '2026-05-16 14:20:00'
  },
  {
    id: 14,
    applyNo: 'ZXSQ-20260520-ABCDX',
    orderNo: '公开办字〔2026〕0503号',
    operType: 'REVOKE_NEGOTIATE_CONFIRM',
    operCategory: 'REVOKE',
    beforeStatus: 'NEGOTIATE_REVOKING',
    afterStatus: 'REVOKED',
    operAt: '2026-05-24 10:00:00',
    operUserId: 'admin',
    operUserName: '系统管理员',
    remark: '协商撤销确认：撤销协商时间 2026-05-22，状态变更为已撤销',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"REVOKE_STATUS":{"before":"NEGOTIATE_REVOKING","after":"REVOKED"},"REVOKE_AT":"2026-05-22"}',
    bizColumn2: '',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-05-24 10:00:00',
    updateTime: '2026-05-24 10:00:00'
  },
  {
    id: 15,
    applyNo: 'ZXSQ-20260701-XYZAB',
    orderNo: '',
    operType: 'REVOKE_USER_INITIATIVE',
    operCategory: 'REVOKE',
    beforeStatus: 'SUPPLEMENT',
    afterStatus: 'DRAFT',
    operAt: '2026-07-05 11:00:00',
    operUserId: 'AUTH2025003',
    operUserName: '陈思雨',
    remark: '用户主动撤销。撤销原因：补正材料准备困难，改为线下咨询',
    fileRequired: 0,
    fileStatus: 'NOT_REQUIRED',
    displayFlg: 1,
    bizColumn1: '{"OVERALL_STATUS":{"before":"SUPPLEMENT","after":"DRAFT"},"REVOKE_REASON":"补正材料准备困难，改为线下咨询"}',
    bizColumn2: '',
    bizColumn3: '',
    deletedFlg: 0,
    createTime: '2026-07-05 11:00:00',
    updateTime: '2026-07-05 11:00:00'
  }
]

// 20261122 操作类型展示改由前端 status_event 字典渲染，删除本地 operTypeMap 装饰（值与后端 StatusEventEnum 已对齐）
// 操作大类映射（对齐场景文档）
const operCategoryMap = {
  // 20261122 初审环节已删除，移除 FIRST_TRIAL 映射；新增 CLOSE 对应关闭申请场景
  FORM_REVIEW: '形式审查',
  CLOSE: '关闭申请',
  OA_BIND: '关联OA信息',
  UPLOAD_DOC: '上传文书',
  UPLOAD_MATERIAL: '上传补正资料',
  MANUAL: '人工干预',
  REVOKE: '撤销'
}

// ===== 分页查询 =====
Mock.mock(/\/dev-api\/xxgk\/bizOper\/list\?.*/, 'get', function(options) {
  const url = new URL('http://x' + options.url)
  const pageNum = parseInt(url.searchParams.get('pageNum') || '1')
  const pageSize = parseInt(url.searchParams.get('pageSize') || '10')
  const applyNo = url.searchParams.get('applyNo')
  const orderNo = url.searchParams.get('orderNo')
  // 20261122 申请单号/办理单号合并查询框入参，与后端 applyNoOrOrderNo 对齐
  const applyNoOrOrderNo = url.searchParams.get('applyNoOrOrderNo')
  const operType = url.searchParams.get('operType')
  const operCategory = url.searchParams.get('operCategory')
  const operUserName = url.searchParams.get('operUserName')
  const fileStatus = url.searchParams.get('fileStatus')
  const beginOperAt = url.searchParams.get('beginOperAt')
  const endOperAt = url.searchParams.get('endOperAt')

  let list = operList.slice()
  if (applyNo) list = list.filter(o => (o.applyNo || '').toLowerCase().includes(applyNo.toLowerCase()))
  if (orderNo) list = list.filter(o => (o.orderNo || '').toLowerCase().includes(orderNo.toLowerCase()))
  if (applyNoOrOrderNo) {
    const kw = applyNoOrOrderNo.toLowerCase()
    list = list.filter(o => (o.applyNo || '').toLowerCase().includes(kw) || (o.orderNo || '').toLowerCase().includes(kw))
  }
  if (operType) list = list.filter(o => o.operType === operType)
  if (operCategory) list = list.filter(o => o.operCategory === operCategory)
  if (operUserName) list = list.filter(o => (o.operUserName || '').toLowerCase().includes(operUserName.toLowerCase()))
  if (fileStatus) list = list.filter(o => o.fileStatus === fileStatus)
  if (beginOperAt) list = list.filter(o => o.operAt >= beginOperAt)
  if (endOperAt) list = list.filter(o => o.operAt <= endOperAt + ' 23:59:59')

  const total = list.length
  const rows = list.slice((pageNum - 1) * pageSize, pageNum * pageSize).map(o => ({
    ...o,
    // 20261122 operType 展示交给前端 status_event 字典，mock 不再装饰 operTypeLabel 等字段
    operCategoryLabel: operCategoryMap[o.operCategory] || o.operCategory
  }))
  return { code: 200, msg: '查询成功', rows, total }
})

// ===== 单条详情 =====
Mock.mock(/\/dev-api\/xxgk\/bizOper\/\d+/, 'get', function(options) {
  const m = options.url.match(/\/xxgk\/bizOper\/(\d+)/)
  const id = m ? parseInt(m[1]) : 0
  const row = operList.find(o => o.id === id)
  if (row) {
    return {
      code: 200, msg: '查询成功',
      data: {
        ...row,
        // 20261122 operType 展示交给前端 status_event 字典，mock 不再装饰 operTypeLabel 等字段
        operCategoryLabel: operCategoryMap[row.operCategory] || row.operCategory
      }
    }
  }
  return { code: 500, msg: '记录不存在', data: null }
})

// ===== 删除 =====
Mock.mock(/\/dev-api\/xxgk\/bizOper\/.+/, 'delete', function() {
  return { code: 200, msg: '删除成功' }
})
