import Mock from 'mockjs'

/**
 * ============================================================
 *  Samr_outer 登录链路 Mock（前后端标准接口契约）
 *  契约对齐：
 *   - img 字段仅为纯 base64（不含 data:image/... 前缀），前端自行拼接前缀
 *   - 必须返回 captchaEnabled 字段控制验证码显示
 *   - 登录接口的 /login 和 /captchaImage 路径都在请求拦截层使用
 *  使用方法：
 *   - 方式 1（Mock.js 拦截）：.env.development 中 VUE_APP_USE_MOCK=true
 *   - 方式 2（前端兜底）：login.vue getCode().catch(...) 内置 fallback，无需启用 MockJS
 * ============================================================
 */

// 1. 验证码接口（登录页首次加载必调）
//    注意：img 仅 base64 本体，前端会加前缀 data:image/gif;base64,
const BASE64_1X1_GIF = 'R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7'
const MOCK_UUID = 'mock-uuid-888888'

Mock.mock(/\/captchaImage/, 'get', {
  code: 200,
  msg: '操作成功',
  img: BASE64_1X1_GIF,
  uuid: MOCK_UUID,
  captchaEnabled: true
})

// 2. 登录接口
//    Mock 模式下验证码规则：code === 'MOCK' 且 uuid === MOCK_UUID 则通过
Mock.mock(/\/login/, 'post', function (options) {
  try {
    const body = JSON.parse(options.body)
    const { username, password, code, uuid } = body
    if (uuid === MOCK_UUID && (code || '').toUpperCase() !== 'MOCK') {
      return {
        code: 500,
        msg: '验证码错误（Mock 模式验证码固定为 MOCK，不区分大小写）'
      }
    }
    if (!username || !password) {
      return {
        code: 500,
        msg: '用户名或密码不能为空'
      }
    }
    return {
      code: 200,
      msg: '操作成功',
      token: 'mock-admin-token-888888'
    }
  } catch (e) {
    return { code: 500, msg: 'Mock 登录解析请求失败：' + e.message }
  }
})

// 3. 获取用户信息+权限
Mock.mock(/\/getInfo/, 'get', {
  code: 200,
  msg: '操作成功',
  permissions: ['*:*:*'],
  roles: ['admin'],
  user: {
    userId: 1,
    userName: 'admin',
    nickName: '模拟用户',
    avatar: '',
    deptId: 103,
    phonenumber: '13800000000',
    email: 'user@example.com',
    dept: {
      deptId: 103,
      deptName: '申请人'
    }
  }
})

// 4. 获取动态菜单路由（外网工程不依赖动态路由，返回空数组）
Mock.mock(/\/getRouters/, 'get', {
  code: 200,
  msg: '操作成功',
  data: []
})

// 5. 登出接口
Mock.mock(/\/logout/, 'post', {
  code: 200,
  msg: '操作成功'
})

// 6. 用户个人信息接口
Mock.mock(/\/system\/user\/profile/, 'get', {
  code: 200,
  msg: '操作成功',
  data: {
    userId: 1,
    userName: 'admin',
    nickName: '模拟用户',
    phonenumber: '13800000000',
    email: 'user@example.com',
    sex: '0',
    avatar: '',
    deptId: 103,
    dept: {
      deptId: 103,
      deptName: '申请人'
    },
    createTime: '2026-01-01 10:00:00'
  },
  roleGroup: '普通用户',
  postGroup: '申请人'
})
