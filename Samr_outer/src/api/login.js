import request from '@/utils/request'


// 登录方法
export function login(username, password, code, uuid) {
  const data = {
    username,
    password,
    code,
    uuid
  }
  return request({
    url: '/login',
    headers: {
      isToken: false
    },
    method: 'post',
    data: data
  })
}

// 注册方法
export function register(data) {
  return request({
    url: '/register',
    headers: {
      isToken: false
    },
    method: 'post',
    data: data
  })
}

// 获取用户详细信息
export function getInfo() {
  return request({
    url: '/getInfo',
    method: 'get'
  })
}

// 退出方法
export function logout() {
  return request({
    url: '/logout',
    method: 'post'
  })
}

// 获取验证码
export function getCodeImg() {
  return request({
    url: '/captchaImage',
    headers: {
      isToken: false
    },
    method: 'get',
    timeout: 20000
  })
}

// SSO 回调认证：用亚信 ticket 换取本系统 token
// 后端 SamrSsoAuthController#callback，返回 { code, msg, token }
export function ssoCallback(ticket) {
  return request({
    url: '/xxgk/auth/samr/callback',
    headers: {
      isToken: false
    },
    method: 'get',
    params: { ticket }
  })
}

// 退出 SSO 登录（如后端补登出接口，可切换到 /xxgk/auth/samr/logout）
export function ssoLogout() {
  return request({
    url: '/xxgk/auth/samr/logout',
    method: 'get'
  })
}