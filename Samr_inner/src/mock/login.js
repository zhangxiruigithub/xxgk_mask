import Mock from 'mockjs'

// 1. 验证码接口（登录页必调）
Mock.mock('/dev-api/captchaImage', 'get', {
  code: 200,
  msg: '操作成功',
  img: 'data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7',
  uuid: 'mock-uuid-888888'
})

// 2. 登录接口
Mock.mock('/dev-api/login', 'post', {
  code: 200,
  msg: '操作成功',
  token: 'mock-admin-token-888888',
  data: {
    token: 'mock-admin-token-888888'
  }
})

// 3. 获取用户信息+权限
Mock.mock('/dev-api/getInfo', 'get', {
  code: 200,
  msg: '操作成功',
  permissions: ['*:*:*'],
  roles: ['admin'],
  user: {
    userId: 1,
    userName: 'admin',
    nickName: '模拟管理员',
    avatar: '',
    deptId: 103
  }
})

// 4. 获取动态菜单路由
Mock.mock('/dev-api/getRouters', 'get', {
  code: 200,
  msg: '操作成功',
  data: [
    {
      path: '/system',
      component: 'Layout',
      alwaysShow: true,
      meta: { title: '系统管理', icon: 'system' },
      children: [
        {
          path: 'user',
          component: 'system/user/index',
          name: 'User',
          meta: { title: '用户管理', icon: 'user' }
        }
      ]
    },
    // ====== 新增：xxgk 模块 + apply 页面 ======
    {
      path: '/xxgk', // 模块根路径
      component: 'Layout', // 固定写法：继承系统主布局（侧边栏+顶栏）
      alwaysShow: true, // 只有1个子菜单也显示父级菜单
      meta: { title: '信息公开', icon: 'form' }, // 侧边栏菜单名+图标
      children: [
        {
          path: 'apply', // 申请单页面
          component: 'xxgk/apply/index', // 对应文件：src/views/xxgk/apply/index.vue
          name: 'XxgkApply',
          meta: { title: '申请办理', icon: 'edit', noCache: true }
        },
        {
          path: 'apply/detail', // 申请详情页面（不在侧边栏显示）
          component: 'xxgk/apply/detail',
          name: 'XxgkApplyDetail',
          hidden: true,
          meta: { title: '申请详情', icon: 'edit', noCache: true, activeMenu: '/xxgk/apply' }
        },

        {
          path: 'user', // 子页面路径
          component: 'xxgk/user/index', // 对应文件：src/views/xxgk/user/index.vue
          name: 'XxgkUser',
          meta: { title: '用户信息', icon: 'user-solid' }
        },
        {
          path: 'user/detail', // 用户详情页面（不在侧边栏显示）
          component: 'xxgk/user/detail', // 对应文件：src/views/xxgk/user/detail.vue
          name: 'XxgkUserDetail',
          hidden: true, // 不在侧边栏显示
          meta: { title: '用户详情', icon: 'user', noCache: true, activeMenu: '/xxgk/user' }
        },
        {
          path: 'workbench', // 工作台页面（后台管理员）
          component: 'xxgk/workbench/index', // 对应文件：src/views/xxgk/workbench/index.vue
          name: 'XxgkWorkbench',
          meta: { title: '工作台', icon: 'list', noCache: true }
        },
        {
          path: 'workbench/detail', // 工作台详情页面（不在侧边栏显示）
          component: 'xxgk/workbench/detail', // 对应文件：src/views/xxgk/workbench/detail.vue
          name: 'XxgkWorkbenchDetail',
          hidden: true, // 不在侧边栏显示
          meta: { title: '工作台详情', icon: 'list', noCache: true, activeMenu: '/xxgk/workbench' }
        },
        {
          path: 'workbench/add', // 新增申请单（选择申请来源/申请人类型）
          component: 'xxgk/workbench/add',
          name: 'XxgkWorkbenchAdd',
          hidden: true,
          meta: { title: '新增申请单', icon: 'list', noCache: true, activeMenu: '/xxgk/workbench' }
        },
        {
          path: 'apply/nature/add', // 在线申请-个人用户
          component: 'xxgk/apply/nature/add',
          name: 'XxgkApplyNatureAdd',
          hidden: true,
          meta: { title: '在线申请（个人用户）', icon: 'edit', noCache: true, activeMenu: '/xxgk/apply' }
        },
        {
          path: 'apply/nature/edit', // 修改申请-个人用户
          component: 'xxgk/apply/nature/edit',
          name: 'XxgkApplyNatureEdit',
          hidden: true,
          meta: { title: '修改申请（个人用户）', icon: 'edit', noCache: true, activeMenu: '/xxgk/apply' }
        },
        {
          path: 'apply/ent/add', // 在线申请-企业用户
          component: 'xxgk/apply/ent/add',
          name: 'XxgkApplyEntAdd',
          hidden: true,
          meta: { title: '在线申请（企业用户）', icon: 'edit', noCache: true, activeMenu: '/xxgk/apply' }
        },
        {
          path: 'apply/ent/edit', // 修改申请-企业用户
          component: 'xxgk/apply/ent/edit',
          name: 'XxgkApplyEntEdit',
          hidden: true,
          meta: { title: '修改申请（企业用户）', icon: 'edit', noCache: true, activeMenu: '/xxgk/apply' }
        },
        {
          path: 'bizOper', // 操作日志
          component: 'xxgk/bizOper/index',
          name: 'XxgkBizOper',
          meta: { title: '操作日志', icon: 'log', noCache: true }
        },
        {
          path: 'bizOper/detail', // 操作日志详情
          component: 'xxgk/bizOper/detail',
          name: 'XxgkBizOperDetail',
          hidden: true,
          meta: { title: '日志详情', icon: 'log', noCache: true, activeMenu: '/xxgk/bizOper' }
        },
        {
          path: 'auditOper', // 审计操作日志
          component: 'xxgk/auditOper/index',
          name: 'XxgkAuditOper',
          meta: { title: '审计日志', icon: 'log', noCache: true }
        },
        {
          path: 'auditOper/detail', // 审计操作日志详情
          component: 'xxgk/auditOper/detail',
          name: 'XxgkAuditOperDetail',
          hidden: true,
          meta: { title: '审计日志详情', icon: 'log', noCache: true, activeMenu: '/xxgk/auditOper' }
        },
        {
          path: 'attach', // 附件管理
          component: 'xxgk/attach/index',
          name: 'XxgkAttach',
          meta: { title: '附件管理', icon: 'upload', noCache: true }
        },
        {
          path: 'attach/detail', // 附件详情
          component: 'xxgk/attach/detail',
          name: 'XxgkAttachDetail',
          hidden: true,
          meta: { title: '附件详情', icon: 'upload', noCache: true, activeMenu: '/xxgk/attach' }
        },
        {
          path: 'stat/applicant', // 统计分析-申请主体与答复状态
          component: 'xxgk/stat/applicant',
          name: 'XxgkStatApplicant',
          meta: { title: '主体与答复统计', icon: 'chart', noCache: true }
        },
        {
          path: 'stat/monthly', // 统计分析-申请书按月统计趋势
          component: 'xxgk/stat/monthly',
          name: 'XxgkStatMonthly',
          meta: { title: '按月趋势统计', icon: 'chart', noCache: true }
        },
        {
          path: 'stat/usage', // 统计分析-用途类型按月统计
          component: 'xxgk/stat/usage',
          name: 'XxgkStatUsage',
          meta: { title: '用途类型统计', icon: 'chart', noCache: true }
        },
        {
          path: 'workCalendar', // 工作日历
          component: 'xxgk/workCalendar/index',
          name: 'XxgkWorkCalendar',
          meta: { title: '工作日历', icon: 'date', noCache: true }
        },
        {
          path: 'reviewLitigation', // 行政复议诉讼汇总
          component: 'xxgk/reviewLitigation/index',
          name: 'XxgkReviewLitigation',
          meta: { title: '复议诉讼汇总', icon: 'documentation', noCache: true }
        }
      ]
    }
  ]
})

// 5. 登出接口（可选，避免点退出报错）
Mock.mock('/dev-api/logout', 'post', {
  code: 200,
  msg: '操作成功'
})

// 6. 用户个人信息接口（刷新用户信息按钮使用）
Mock.mock('/dev-api/system/user/profile', 'get', {
  code: 200,
  msg: '操作成功',
  data: {
    userId: 1,
    userName: 'admin',
    nickName: '赵佳佳',
    phonenumber: '13677266252',
    email: 'zhaojiajiazf@163.com',
    sex: '0',
    avatar: '',
    deptId: 103,
    dept: {
      deptId: 103,
      deptName: '北京市某某技术发展有限公司'
    },
    createTime: '2026-01-01 10:00:00'
  },
  roleGroup: '管理员',
  postGroup: '研发'
})
