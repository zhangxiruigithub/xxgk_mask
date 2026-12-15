import Mock from 'mockjs'

console.log('✅ xxgkApply.js 加载成功')

// 外网申请状态（依据 /doc/输入-操作与状态变更.md 外网状态部分）
// DRAFT(草稿) SUBMITTED(已提交) NEED_MODIFY(需修改) IN_PROGRESS(办理中)
// NEED_SUPPLEMENT(需补正) ANSWERED(已答复) REVOKED(已撤销) CLOSED(已关闭)

// 新增申请接口（POST）
Mock.mock(/\/dev-api\/xxgk\/apply$/, 'post', (options) => {
  console.log('✅ 拦截到新增申请请求', options.body)
  return {
    code: 200,
    msg: '新增成功[Mock]'
  }
})

// 列表接口
Mock.mock(/^\/dev-api\/xxgk\/apply\/list/, 'get', () => {
  console.log('✅ 成功拦截到列表请求')
  return {
    code: 200,
    msg: '查询成功[Mock]',
    rows: [
      {
        id: 1,
        applyNo: 'ZXSQ-20260801-0001',
        status: 'DRAFT',
        applicantType: 1,
        natureName: '赵佳佳',
        applyContent: '申请公开辖区住宅装修垃圾外运合规清运企业名录及备案材料',
        applyUsage: 'PRODUCTION',
        applySource: 'WEBSITE',
        applyAt: '2026-08-01 09:30:00'
      },
      {
        id: 2,
        applyNo: 'ZXSQ-20260802-0002',
        status: 'SUBMITTED',
        applicantType: 2,
        entName: '某某科技有限公司',
        applyContent: '申请公开渣土处置收费标准及合规外运车辆资质清单',
        applyUsage: 'PRODUCTION',
        applySource: 'WEBSITE',
        applyAt: '2026-08-02 14:20:00'
      },
      {
        id: 3,
        applyNo: 'ZXSQ-20260803-0003',
        status: 'NEED_MODIFY',
        applicantType: 1,
        natureName: '李明',
        applyContent: '申请公开小区建筑垃圾处置管理规定',
        applyUsage: 'LIVING',
        applySource: 'WINDOW',
        applyAt: '2026-08-03 10:15:00'
      },
      {
        id: 4,
        applyNo: 'ZXSQ-20260804-0004',
        status: 'IN_PROGRESS',
        applicantType: 2,
        entName: '某某建筑工程有限公司',
        applyContent: '申请公开建筑垃圾运输消纳统一收费指导标准',
        applyUsage: 'PRODUCTION',
        applySource: 'WEBSITE',
        applyAt: '2026-08-04 16:00:00'
      },
      {
        id: 5,
        applyNo: 'ZXSQ-20260805-0005',
        status: 'NEED_SUPPLEMENT',
        applicantType: 1,
        natureName: '王芳',
        applyContent: '申请公开收费票据开具管理文件',
        applyUsage: 'PRODUCTION',
        applySource: 'MAIL',
        applyAt: '2026-08-05 11:45:00'
      },
      {
        id: 6,
        applyNo: 'ZXSQ-20260806-0006',
        status: 'ANSWERED',
        applicantType: 2,
        entName: '某某律师事务所',
        applyContent: '申请公开某地块房屋拆除清运相关政府信息',
        applyUsage: 'LIVING',
        applySource: 'WEBSITE',
        applyAt: '2026-07-20 09:00:00'
      },
      {
        id: 7,
        applyNo: 'ZXSQ-20260807-0007',
        status: 'REVOKED',
        applicantType: 1,
        natureName: '张伟',
        applyContent: '申请公开某街道拆迁补偿标准',
        applyUsage: 'LIVING',
        applySource: 'OTHER',
        applyAt: '2026-07-25 13:30:00'
      },
      {
        id: 8,
        applyNo: 'ZXSQ-20260808-0008',
        status: 'CLOSED',
        applicantType: 2,
        entName: '某某物业管理有限公司',
        applyContent: '申请公开小区物业指定清运车队监管办法',
        applyUsage: 'PRODUCTION',
        applySource: 'WEBSITE',
        applyAt: '2026-07-18 15:10:00'
      }
    ],
    total: 8
  }
})

// 详情接口
Mock.mock(/^\/dev-api\/xxgk\/apply\/\d+/, 'get', (options) => {
  const match = options.url.match(/\/dev-api\/xxgk\/apply\/(\d+)/)
  const id = match ? parseInt(match[1]) : 1
  const statusMap = {
    1: 'DRAFT', 2: 'SUBMITTED', 3: 'NEED_MODIFY', 4: 'IN_PROGRESS',
    5: 'NEED_SUPPLEMENT', 6: 'ANSWERED', 7: 'REVOKED', 8: 'CLOSED'
  }
  const status = statusMap[id] || 'NEED_SUPPLEMENT'
  const isEnt = id % 2 === 0
  // 需修改状态返回驳回原因
  const rejectReason = status === 'NEED_MODIFY'
    ? '申请材料中证件照片不清晰，请重新上传清晰的证件正反面照片'
    : ''
  return {
    code: 200,
    msg: '操作成功',
    data: {
      id: id,
      applyNo: 'ZXSQ-2026080' + id + '-000' + id,
      status: status,
      rejectReason: rejectReason,
      applicantType: isEnt ? 2 : 1,
      natureName: '赵佳佳',
      natureOrgName: '北京市某某技术发展有限公司',
      idCardType: '0',
      idCardNumber: '110227196902192289',
      idCardNumberMask: '110227********2289',
      idCardPhotoFront: '/static/upload/id_front.jpg',
      idCardPhotoBack: '/static/upload/id_back.jpg',
      entName: '某某科技有限公司',
      creditCode: '91110108MA01XXXX9X',
      entLegalPerson: '张三',
      contactName: '李四',
      phone: '13677266252',
      phoneMask: '136****6252',
      fax: '010-87788872',
      address: '北京市西城区某街道101号楼1992室',
      postalCode: '100000',
      email: 'zhaojiajiazf@163.com',
      emailMask: 'z*******@163.com',
      applyContent: '本人依据《中华人民共和国政府信息公开条例》，申请公开 XX 区 XX 街道 XX 地块房屋拆除清运相关政府信息。',
      applyUsage: 'PRODUCTION',
      applyPurpose: '1. 辖区住宅装修垃圾外运合规清运企业名录及备案材料；2. 建筑垃圾运输消纳统一收费指导标准。',
      applyInfoFormat: 'PAPER',
      suppStatus: status === 'NEED_SUPPLEMENT' ? 'pending' : '',
      applyAt: '2026-08-01 10:05:00',
      acceptAt: '2026-08-03 09:30:00',
      attachments: [
        { name: '公开信息示意文件名称.doc', size: 103 * 1024, url: '#', type: 'doc' }
      ],
      supplements: status === 'NEED_SUPPLEMENT'
        ? [{ name: '补正材料示意文件名称.doc', size: 103 * 1024, uploadAt: '2026-08-05 16:20:00', url: '#', type: 'doc' }]
        : [],
      oaDocs: ['IN_PROGRESS', 'ANSWERED'].includes(status)
        ? [{ name: 'OA文书示意文件名称.doc', size: 103 * 1024, uploadAt: '2026-08-06 14:00:00', uploader: '李四', url: '#', type: 'doc' }]
        : []
    }
  }
})

// 修改申请接口（PUT）
Mock.mock(/\/dev-api\/xxgk\/apply$/, 'put', (options) => {
  console.log('✅ 拦截到修改申请请求', options.body)
  return {
    code: 200,
    msg: '修改成功[Mock]'
  }
})

// 撤销申请接口（POST）：将 SUBMITTED 状态改为 REVOKED
Mock.mock(/\/dev-api\/xxgk\/apply\/revoke\/\d+$/, 'post', (options) => {
  const m = options.url.match(/\/xxgk\/apply\/revoke\/(\d+)/)
  const id = m ? parseInt(m[1]) : 0
  console.log('✅ 拦截到撤销申请请求 id=', id)
  return {
    code: 200,
    msg: '撤销成功，申请已退回草稿状态[Mock]',
    data: { id, status: 'REVOKED' }
  }
})

// 查询当前用户草稿数量（最多10条判断用）
Mock.mock(/\/dev-api\/xxgk\/apply\/countDraft(\?.*)?$/, 'get', () => {
  console.log('✅ 拦截到草稿计数请求')
  // 返回当前用户 DRAFT 状态的草稿数量
  return {
    code: 200,
    msg: '查询成功[Mock]',
    data: { count: 2 } // 模拟当前有 2 条草稿
  }
})
