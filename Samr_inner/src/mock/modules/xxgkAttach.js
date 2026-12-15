// 信息公开 - 附件管理 Mock（xxgk_attach）
// 字段参照：doc/domain/XxgkAttach.java
import Mock from 'mockjs'

console.log('✅ xxgkAttach.js 加载成功')

// 附件类型映射
const attachTypeMap = {
  ID_CARD_FRONT: { label: '身份证正面', tagType: 'primary', icon: 'el-icon-postcard' },
  ID_CARD_BACK: { label: '身份证反面', tagType: 'primary', icon: 'el-icon-postcard' },
  ENT_LICENSE: { label: '营业执照', tagType: 'success', icon: 'el-icon-document' },
  APPLY_MATERIAL: { label: '申请材料', tagType: 'primary', icon: 'el-icon-folder' },
  SUPPLY_MATERIAL: { label: '补正材料', tagType: 'warning', icon: 'el-icon-folder-add' },
  DELAY_DOC: { label: '延期文书', tagType: 'warning', icon: 'el-icon-files' },
  CONSULT_DOC: { label: '征询文书', tagType: 'warning', icon: 'el-icon-files' },
  SUPPLY_DOC: { label: '补正文书', tagType: 'warning', icon: 'el-icon-files' },
  ANSWER_DOC: { label: '答复文书', tagType: 'success', icon: 'el-icon-files' },
  OTHER: { label: '其他', tagType: 'info', icon: 'el-icon-document-copy' }
}

// 附件来源映射
const attachSourceMap = {
  USER_UPLOAD: '用户上传',
  ADMIN_UPLOAD: '管理员上传',
  SYSTEM_GEN: '系统生成'
}

// 上传状态映射：0=待上传 1=上传中 2=上传成功 3=上传失败
const uploadStatusMap = {
  0: { label: '待上传', tagType: 'warning' },
  1: { label: '上传中', tagType: 'primary' },
  2: { label: '上传成功', tagType: 'success' },
  3: { label: '上传失败', tagType: 'danger' }
}

// 附件列表（12 条覆盖主要场景）
const attachList = [
  {
    id: 1,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '',
    bizOperId: 2,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/06/18/id_front_admin.jpg',
    objectId: 'ATT20260618001',
    previewUrl: '/preview/2026/06/18/id_front_admin.jpg',
    fileName: '身份证正面.jpg',
    fileSize: 256897,
    fileExt: 'jpg',
    contentType: 'image/jpeg',
    pageCount: 1,
    attachType: 'ID_CARD_FRONT',
    attachSource: 'ADMIN_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 5,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'admin',
    createTime: '2026-06-18 09:15:22',
    updateBy: 'admin',
    updateTime: '2026-06-18 09:15:22',
    remark: '窗口受理时上传身份证扫描件'
  },
  {
    id: 2,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '',
    bizOperId: 2,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/06/18/id_back_admin.jpg',
    objectId: 'ATT20260618002',
    previewUrl: '/preview/2026/06/18/id_back_admin.jpg',
    fileName: '身份证反面.jpg',
    fileSize: 241035,
    fileExt: 'jpg',
    contentType: 'image/jpeg',
    pageCount: 1,
    attachType: 'ID_CARD_BACK',
    attachSource: 'ADMIN_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 3,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'admin',
    createTime: '2026-06-18 09:15:30',
    updateBy: 'admin',
    updateTime: '2026-06-18 09:15:30',
    remark: '窗口受理时上传身份证扫描件'
  },
  {
    id: 3,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '',
    bizOperId: 2,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/06/18/apply_material.pdf',
    objectId: 'ATT20260618003',
    previewUrl: '/preview/2026/06/18/apply_material.pdf',
    fileName: '信息公开申请书.pdf',
    fileSize: 1059840,
    fileExt: 'pdf',
    contentType: 'application/pdf',
    pageCount: 3,
    attachType: 'APPLY_MATERIAL',
    attachSource: 'USER_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 12,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'AUTH2025001',
    createTime: '2026-06-18 09:20:11',
    updateBy: 'AUTH2025001',
    updateTime: '2026-06-18 09:20:11',
    remark: '申请人在线提交的申请材料'
  },
  {
    id: 4,
    applyNo: 'ZXSQ-20260802-0002',
    orderNo: '',
    bizOperId: 4,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/08/02/business_license.pdf',
    objectId: 'ATT20260802001',
    previewUrl: '/preview/2026/08/02/business_license.pdf',
    fileName: '营业执照.pdf',
    fileSize: 524288,
    fileExt: 'pdf',
    contentType: 'application/pdf',
    pageCount: 1,
    attachType: 'ENT_LICENSE',
    attachSource: 'ADMIN_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 2,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'admin',
    createTime: '2026-08-02 10:30:42',
    updateBy: 'admin',
    updateTime: '2026-08-02 10:30:42',
    remark: '法人申请营业执照扫描件'
  },
  {
    id: 5,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1001号',
    bizOperId: 7,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/07/05/delay_notice.docx',
    objectId: 'ATT20260705001',
    previewUrl: '/preview/2026/07/05/delay_notice.docx',
    fileName: '延期通知书.docx',
    fileSize: 35840,
    fileExt: 'docx',
    contentType: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    pageCount: 2,
    attachType: 'DELAY_DOC',
    attachSource: 'ADMIN_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 8,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'admin',
    createTime: '2026-07-05 10:15:00',
    updateBy: 'admin',
    updateTime: '2026-07-05 10:15:00',
    remark: '上传延期15天文书，生效日期 2026-07-05'
  },
  {
    id: 6,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1001号',
    bizOperId: 8,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/07/06/consult_notice.pdf',
    objectId: 'ATT20260706001',
    previewUrl: '/preview/2026/07/06/consult_notice.pdf',
    fileName: '征询文书.pdf',
    fileSize: 71680,
    fileExt: 'pdf',
    contentType: 'application/pdf',
    pageCount: 2,
    attachType: 'CONSULT_DOC',
    attachSource: 'ADMIN_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 4,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'admin',
    createTime: '2026-07-06 09:30:00',
    updateBy: 'admin',
    updateTime: '2026-07-06 09:30:00',
    remark: '上传征询文书，截止日 2026-07-20'
  },
  {
    id: 7,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1001号',
    bizOperId: 9,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/06/25/supply_notice.pdf',
    objectId: 'ATT20260625001',
    previewUrl: '/preview/2026/06/25/supply_notice.pdf',
    fileName: '补正通知书.pdf',
    fileSize: 65536,
    fileExt: 'pdf',
    contentType: 'application/pdf',
    pageCount: 2,
    attachType: 'SUPPLY_DOC',
    attachSource: 'ADMIN_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 6,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'admin',
    createTime: '2026-06-25 11:33:09',
    updateBy: 'admin',
    updateTime: '2026-06-25 11:33:09',
    remark: '上传补正文书，逾期日期 2026-07-05'
  },
  {
    id: 8,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '',
    bizOperId: 10,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/06/28/supply_material.zip',
    objectId: 'ATT20260628001',
    previewUrl: '',
    fileName: '补正资料.zip',
    fileSize: 2097152,
    fileExt: 'zip',
    contentType: 'application/zip',
    pageCount: 0,
    attachType: 'SUPPLY_MATERIAL',
    attachSource: 'USER_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 1,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'AUTH2025001',
    createTime: '2026-06-28 16:48:25',
    updateBy: 'AUTH2025001',
    updateTime: '2026-06-28 16:48:25',
    remark: '申请人上传补正资料压缩包'
  },
  {
    id: 9,
    applyNo: 'ZXSQ-20260618-JSUSH',
    orderNo: '公开办字〔2026〕1001号',
    bizOperId: 0,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/08/10/answer_doc.pdf',
    objectId: 'ATT20260810001',
    previewUrl: '/preview/2026/08/10/answer_doc.pdf',
    fileName: '答复文书.pdf',
    fileSize: 102400,
    fileExt: 'pdf',
    contentType: 'application/pdf',
    pageCount: 5,
    attachType: 'ANSWER_DOC',
    attachSource: 'SYSTEM_GEN',
    uploadStatus: 0,
    displayFlg: 1,
    downloadCount: 0,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'admin',
    createTime: '2026-08-10 14:00:00',
    updateBy: 'admin',
    updateTime: '2026-08-10 14:00:00',
    remark: '答复文书待上传（占位记录）'
  },
  {
    id: 10,
    applyNo: 'ZXSQ-20260720-0009',
    orderNo: '',
    bizOperId: 8,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/07/20/other.txt',
    objectId: 'ATT20260720001',
    previewUrl: '/preview/2026/07/20/other.txt',
    fileName: '情况说明.txt',
    fileSize: 2048,
    fileExt: 'txt',
    contentType: 'text/plain',
    pageCount: 1,
    attachType: 'OTHER',
    attachSource: 'USER_UPLOAD',
    uploadStatus: 3,
    displayFlg: 0,
    downloadCount: 0,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'AUTH2025005',
    createTime: '2026-07-20 11:22:33',
    updateBy: 'AUTH2025005',
    updateTime: '2026-07-20 11:22:33',
    remark: '上传失败：文件格式不受支持（已隐藏）'
  },
  {
    id: 11,
    applyNo: 'ZXSQ-20260802-0002',
    orderNo: '',
    bizOperId: 4,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/08/02/apply_material2.pdf',
    objectId: 'ATT20260802002',
    previewUrl: '/preview/2026/08/02/apply_material2.pdf',
    fileName: '授权委托书.pdf',
    fileSize: 204800,
    fileExt: 'pdf',
    contentType: 'application/pdf',
    pageCount: 1,
    attachType: 'APPLY_MATERIAL',
    attachSource: 'USER_UPLOAD',
    uploadStatus: 1,
    displayFlg: 1,
    downloadCount: 0,
    deletedFlg: 0,
    deletedAt: '',
    createBy: 'AUTH2025001',
    createTime: '2026-08-02 10:35:11',
    updateBy: 'AUTH2025001',
    updateTime: '2026-08-02 10:35:11',
    remark: '授权委托书上传中'
  },
  {
    id: 12,
    applyNo: 'ZXSQ-20260520-ABCDX',
    orderNo: '',
    bizOperId: 4,
    bucketId: 'xxgk-attach-bucket',
    objectKey: '2026/05/20/old_material.pdf',
    objectId: 'ATT20260520001',
    previewUrl: '/preview/2026/05/20/old_material.pdf',
    fileName: '已撤销申请材料.pdf',
    fileSize: 81920,
    fileExt: 'pdf',
    contentType: 'application/pdf',
    pageCount: 2,
    attachType: 'APPLY_MATERIAL',
    attachSource: 'USER_UPLOAD',
    uploadStatus: 2,
    displayFlg: 1,
    downloadCount: 0,
    deletedFlg: 1,
    deletedAt: '2026-05-24 10:05:00',
    createBy: 'AUTH2025003',
    createTime: '2026-05-20 09:00:00',
    updateBy: 'admin',
    updateTime: '2026-05-24 10:05:00',
    remark: '已删除（申请单已撤销）'
  }
]

// 文件大小格式化
function formatFileSize(size) {
  if (!size) return '0 B'
  if (size < 1024) return size + ' B'
  if (size < 1024 * 1024) return (size / 1024).toFixed(1) + ' KB'
  if (size < 1024 * 1024 * 1024) return (size / (1024 * 1024)).toFixed(2) + ' MB'
  return (size / (1024 * 1024 * 1024)).toFixed(2) + ' GB'
}

// 为记录附加展示字段
function decorate(row) {
  return {
    ...row,
    attachTypeLabel: attachTypeMap[row.attachType] ? attachTypeMap[row.attachType].label : row.attachType,
    attachTypeTagType: attachTypeMap[row.attachType] ? attachTypeMap[row.attachType].tagType : 'info',
    attachTypeIcon: attachTypeMap[row.attachType] ? attachTypeMap[row.attachType].icon : 'el-icon-document',
    attachSourceLabel: attachSourceMap[row.attachSource] || row.attachSource,
    uploadStatusLabel: uploadStatusMap[row.uploadStatus] ? uploadStatusMap[row.uploadStatus].label : '未知',
    uploadStatusTagType: uploadStatusMap[row.uploadStatus] ? uploadStatusMap[row.uploadStatus].tagType : 'info',
    fileSizeText: formatFileSize(row.fileSize)
  }
}

// 分页查询
Mock.mock(/\/dev-api\/xxgk\/attach\/list(\?.*)?$/, 'get', function(options) {
  const url = new URL('http://x' + options.url)
  const pageNum = parseInt(url.searchParams.get('pageNum') || '1')
  const pageSize = parseInt(url.searchParams.get('pageSize') || '10')
  const applyNo = url.searchParams.get('applyNo')
  const orderNo = url.searchParams.get('orderNo')
  const attachType = url.searchParams.get('attachType')
  const attachSource = url.searchParams.get('attachSource')
  const uploadStatus = url.searchParams.get('uploadStatus')
  const displayFlg = url.searchParams.get('displayFlg')
  const beginCreateTime = url.searchParams.get('beginCreateTime')
  const endCreateTime = url.searchParams.get('endCreateTime')
  const keyword = url.searchParams.get('keyword')

  let list = attachList.slice()
  if (applyNo) list = list.filter(o => (o.applyNo || '').toLowerCase().includes(applyNo.toLowerCase()))
  if (orderNo) list = list.filter(o => (o.orderNo || '').toLowerCase().includes(orderNo.toLowerCase()))
  if (attachType) list = list.filter(o => o.attachType === attachType)
  if (attachSource) list = list.filter(o => o.attachSource === attachSource)
  if (uploadStatus !== null && uploadStatus !== '' && uploadStatus !== undefined) {
    list = list.filter(o => o.uploadStatus === parseInt(uploadStatus))
  }
  if (displayFlg !== null && displayFlg !== '' && displayFlg !== undefined) {
    list = list.filter(o => o.displayFlg === parseInt(displayFlg))
  }
  if (beginCreateTime) list = list.filter(o => o.createTime >= beginCreateTime)
  if (endCreateTime) list = list.filter(o => o.createTime <= endCreateTime + ' 23:59:59')
  if (keyword) {
    const kw = keyword.toLowerCase()
    list = list.filter(o =>
      (o.fileName || '').toLowerCase().includes(kw) ||
      (o.applyNo || '').toLowerCase().includes(kw) ||
      (o.objectId || '').toLowerCase().includes(kw)
    )
  }

  const total = list.length
  const rows = list.slice((pageNum - 1) * pageSize, pageNum * pageSize).map(decorate)
  return { code: 200, msg: '查询成功', rows, total }
})

// 单条详情
Mock.mock(/\/dev-api\/xxgk\/attach\/\d+$/, 'get', function(options) {
  const m = options.url.match(/\/xxgk\/attach\/(\d+)/)
  const id = m ? parseInt(m[1]) : 0
  const row = attachList.find(o => o.id === id)
  if (row) {
    return { code: 200, msg: '查询成功', data: decorate(row) }
  }
  return { code: 500, msg: '记录不存在', data: null }
})

// 下载
Mock.mock(/\/dev-api\/xxgk\/attach\/download\/\d+$/, 'get', function(options) {
  const m = options.url.match(/\/xxgk\/attach\/download\/(\d+)/)
  const id = m ? parseInt(m[1]) : 0
  const row = attachList.find(o => o.id === id)
  if (row) {
    // 模拟下载计数+1
    row.downloadCount = (row.downloadCount || 0) + 1
    return { code: 200, msg: '下载成功' }
  }
  return { code: 500, msg: '记录不存在' }
})

// 删除
Mock.mock(/\/dev-api\/xxgk\/attach\/.+$/, 'delete', function() {
  return { code: 200, msg: '删除成功' }
})
