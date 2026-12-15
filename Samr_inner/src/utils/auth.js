// Admin-Token 改用 localStorage 存储，不再使用 Cookie。
// 原因：三方安全扫描要求 Cookie 设置 HttpOnly/Secure/SameSite 属性，
// 但 Admin-Token 由前端 JS 写入（三个登录链路：原生登录、亚信 SSO、OA SSO 的 callback.vue 都是前端 setToken），
// 前端 JS 无法控制后端 Set-Cookie 的安全属性，改 localStorage 后：
//   1. 浏览器不会自动把 token 塞进请求头（消除 CSRF 面）
//   2. 后端 JwtAuthenticationTokenFilter 本来就只读 Authorization Header，不碰 Cookie，零改动
//   3. 三方扫描看不到 Admin-Token Cookie，直接消除合规问题
const TokenKey = 'Admin-Token'

export function getToken() {
  return localStorage.getItem(TokenKey)
}

export function setToken(token) {
  return localStorage.setItem(TokenKey, token)
}

export function removeToken() {
  return localStorage.removeItem(TokenKey)
}
