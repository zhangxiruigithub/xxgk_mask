// 信息公开 - 用户信息同步表 Mock（xxgk_user）
import Mock from 'mockjs'

const userList = [
  {
    userId: 1,
    authUserId: 'AUTH2025001',
    authUserKey: 'k8s2a9f7d8f7g',
    userType: '1',
    natureName: '赵佳佳',
    idCardType: '0',
    idCardNumber: '110101199001011234',
    idCardNumberMask: '110***********1234',
    certEffDate: '2018-01-01',
    certExpDate: '2038-01-01',
    userRealLvl: '3',
    userBirthday: '1990-01-01',
    userSex: '2',
    userEdu: '硕士研究生',
    userWork: '研发工程师',
    userHomeAddress: '北京市朝阳区XX街道XX小区1号楼',
    userLifeAddress: '北京市海淀区XX街道XX小区2号楼',
    idCardPhotoFront: '/profile/front_1.jpg',
    idCardPhotoBack: '/profile/back_1.jpg',
    contactPerson: '赵佳佳',
    phone: '13677266252',
    phoneMask: '136****6252',
    phoneSm: 'sm_abc123',
    fax: '010-66668888',
    address: '北京市海淀区中关村南大街5号',
    addressMask: '北京市海淀区****',
    postalCode: '100081',
    email: 'zhaojiajiazf@163.com',
    emailMask: 'zhao***@163.com',
    emailSm: 'sm_def456',
    syncTime: '2026-08-05 14:32:18',
    deletedFlg: 0,
    createTime: '2026-01-03 10:15:30'
  },
  {
    userId: 2,
    authUserId: 'AUTH2025002',
    authUserKey: 'm3k5j2h8g1f0d',
    userType: '2',
    entName: '北京市某某技术发展有限公司',
    creditCode: '91110108MA01XXXXXX',
    entType: '有限责任公司',
    legalPerson: '李明远',
    legalCertType: '0',
    legalCertNo: '110102197505054321',
    legalCertNoMask: '110***********4321',
    legalMobile: '13912345678',
    legalCertBeginDate: '2015-06-15',
    legalCertEndDate: '2045-06-14',
    corpStatus: '存续',
    legalCertPath: '/profile/license_2.jpg',
    contactPerson: '王秘书',
    phone: '13800138000',
    phoneMask: '138****8000',
    fax: '010-62345678',
    address: '北京市海淀区中关村软件园8号楼',
    addressMask: '北京市海淀区****',
    postalCode: '100193',
    email: 'contact@example-tech.com',
    emailMask: 'cont***@example-tech.com',
    syncTime: '2026-07-28 09:11:42',
    deletedFlg: 0,
    createTime: '2026-02-14 16:42:08'
  },
  {
    userId: 3,
    authUserId: 'AUTH2025003',
    authUserKey: 'n6v1b3s5a8g2f',
    userType: '1',
    natureName: '陈思雨',
    idCardType: '0',
    idCardNumber: '310101199506061234',
    idCardNumberMask: '310***********1234',
    userRealLvl: '4',
    userBirthday: '1995-06-06',
    userSex: '2',
    userEdu: '大学本科',
    userWork: '产品经理',
    contactPerson: '陈思雨',
    phone: '18621889900',
    phoneMask: '186****9900',
    fax: '021-88990011',
    address: '上海市浦东新区张江高科技园区',
    addressMask: '上海市浦东新区****',
    postalCode: '201203',
    email: 'chensy@example.com',
    emailMask: 'che***@example.com',
    syncTime: '2026-08-01 11:45:10',
    deletedFlg: 0,
    createTime: '2026-03-21 09:02:17'
  },
  {
    userId: 4,
    authUserId: 'AUTH2025004',
    authUserKey: 'q4w7r9t2y1u0i',
    userType: '3',
    entName: '中华环境保护基金会',
    creditCode: '5310000050000000XX',
    entType: '基金会',
    legalPerson: '刘建国',
    legalCertType: '0',
    legalCertNo: '110101196008080011',
    legalCertNoMask: '110***********0011',
    corpStatus: '存续',
    contactPerson: '苏主任',
    phone: '13901239876',
    phoneMask: '139****9876',
    fax: '010-84128888',
    address: '北京市东城区东四西大街86号',
    postalCode: '100010',
    email: 'office@cepf.org.cn',
    emailMask: 'off***@cepf.org.cn',
    syncTime: '2026-06-18 15:28:35',
    deletedFlg: 0,
    createTime: '2026-04-09 13:55:48'
  },
  {
    userId: 5,
    authUserId: 'AUTH2025005',
    authUserKey: 'p2o5i8u1y4t7r',
    userType: '1',
    natureName: '王大力',
    idCardType: '0',
    idCardNumber: '440101198804041357',
    idCardNumberMask: '440***********1357',
    userRealLvl: '2',
    userBirthday: '1988-04-04',
    userSex: '1',
    userEdu: '大专',
    userWork: '自营店主',
    contactPerson: '王大力',
    phone: '13500002222',
    phoneMask: '135****2222',
    fax: '',
    address: '广东省广州市天河区体育西路103号',
    postalCode: '510620',
    email: 'wangdl_gz@126.com',
    emailMask: 'wan***@126.com',
    syncTime: '2026-08-03 20:17:55',
    deletedFlg: 0,
    createTime: '2026-05-02 19:32:00'
  },
  {
    userId: 6,
    authUserId: 'AUTH2025006',
    authUserKey: 'z0x9c8v7b6n5m',
    userType: '2',
    entName: '上海绿源生物科技有限公司',
    creditCode: '91310115MA1K3YYYYY',
    entType: '有限责任公司（自然人投资）',
    legalPerson: '张绿源',
    legalCertType: '0',
    legalCertNo: '320101197808185678',
    legalCertNoMask: '320***********5678',
    legalMobile: '13988887777',
    corpStatus: '存续',
    contactPerson: '财务部 黄会计',
    phone: '18930001234',
    phoneMask: '189****1234',
    fax: '021-50801234',
    address: '上海市浦东新区张江路777号',
    postalCode: '201210',
    email: 'finance@luyuan-bio.cn',
    emailMask: 'fin***@luyuan-bio.cn',
    syncTime: '2026-08-06 08:44:12',
    deletedFlg: 0,
    createTime: '2026-06-16 08:11:22'
  },
  {
    userId: 7,
    authUserId: 'AUTH2025007',
    authUserKey: 'a1s2d3f4g5h6j',
    userType: '1',
    natureName: '刘小芳',
    idCardType: '0',
    idCardNumber: '510104199809097890',
    idCardNumberMask: '510***********7890',
    userRealLvl: '3',
    userBirthday: '1998-09-09',
    userSex: '2',
    userEdu: '硕士研究生',
    userWork: '高校教师',
    contactPerson: '刘小芳',
    phone: '13808084444',
    phoneMask: '138****4444',
    address: '四川省成都市武侯区一环路南一段24号',
    postalCode: '610065',
    email: 'liuxfang@scu.edu.cn',
    emailMask: 'liu***@scu.edu.cn',
    syncTime: '2026-08-06 18:09:33',
    deletedFlg: 0,
    createTime: '2026-07-01 14:16:05'
  },
  {
    userId: 8,
    authUserId: 'AUTH2025008',
    authUserKey: 'k3l6p9o2i5u8y',
    userType: '3',
    entName: '某市民办非营利性法律援助中心',
    creditCode: '52330100MJ888888XX',
    entType: '民办非企业单位',
    legalPerson: '周助援',
    corpStatus: '正常',
    contactPerson: '前台',
    phone: '0571-88888899',
    phoneMask: '0571-****8899',
    fax: '0571-88888899-8000',
    address: '浙江省杭州市西湖区文三路478号',
    postalCode: '310013',
    email: 'service@hzlf.org.cn',
    emailMask: 'ser***@hzlf.org.cn',
    syncTime: '2026-08-02 17:50:01',
    deletedFlg: 0,
    createTime: '2026-07-15 10:30:00'
  }
]

// ===== 分页查询 =====
Mock.mock(/\/dev-api\/xxgk\/user\/list\?.*/, 'get', function(options) {
  const url = new URL('http://x' + options.url)
  const pageNum = parseInt(url.searchParams.get('pageNum') || '1')
  const pageSize = parseInt(url.searchParams.get('pageSize') || '10')
  const userType = url.searchParams.get('userType')
  const userName = url.searchParams.get('userName')
  const phone = url.searchParams.get('phone')
  const email = url.searchParams.get('email')

  let list = userList.slice()
  if (userType) list = list.filter(u => u.userType === userType)
  if (userName) {
    const kw = userName.trim().toLowerCase()
    list = list.filter(u =>
      (u.userType === '1' ? (u.natureName || '').toLowerCase().includes(kw) : false) ||
      (u.userType === '2' || u.userType === '3' ? (u.entName || '').toLowerCase().includes(kw) : false)
    )
  }
  if (phone) list = list.filter(u => (u.phone || '').includes(phone))
  if (email) list = list.filter(u => (u.email || '').toLowerCase().includes(email.toLowerCase()))

  const total = list.length
  const rows = list.slice((pageNum - 1) * pageSize, pageNum * pageSize)
  return { code: 200, msg: '查询成功', rows, total }
})

// ===== 单条详情 =====
Mock.mock(/\/dev-api\/xxgk\/user\/\d+/, 'get', function(options) {
  const m = options.url.match(/\/xxgk\/user\/(\d+)/)
  const id = m ? parseInt(m[1]) : 0
  const row = userList.find(u => u.userId === id)
  if (row) return { code: 200, msg: '查询成功', data: row }
  return { code: 500, msg: '用户不存在', data: null }
})

// ===== 删除 =====
Mock.mock(/\/dev-api\/xxgk\/user\/.+/, 'delete', function() {
  return { code: 200, msg: '删除成功' }
})
