import cache from '@/plugins/cache'

/**
 * 会话超时管理
 * 需求：互联网用户超过30分钟未操作，重新确认亚信统一认证平台的登录状态
 *
 * 实现原理：
 * - 每次用户操作（点击/输入/滚动/API请求/路由切换）时更新 lastActiveTime
 * - 路由守卫 + 定时器双检测，超时则清除 token 并跳转登录页
 */

// 超时阈值（毫秒），默认 30 分钟
const TIMEOUT_MS = parseInt(process.env.VUE_APP_SESSION_TIMEOUT) || 30 * 60 * 1000

// localStorage key
const LAST_ACTIVE_KEY = 'xxgk_last_active_time'

/**
 * 记录用户最后一次操作时间
 */
export function updateLastActiveTime() {
  cache.local.set(LAST_ACTIVE_KEY, Date.now().toString())
}

/**
 * 获取最后一次操作时间
 */
export function getLastActiveTime() {
  const val = cache.local.get(LAST_ACTIVE_KEY)
  return val ? parseInt(val) : 0
}

/**
 * 检查会话是否已超时
 * @returns {boolean} true=已超时
 */
export function isSessionTimeout() {
  const last = getLastActiveTime()
  if (!last) return false
  return Date.now() - last > TIMEOUT_MS
}

/**
 * 获取剩余活跃时间（秒），用于前端提示
 */
export function getRemainingSeconds() {
  const last = getLastActiveTime()
  if (!last) return TIMEOUT_MS / 1000
  const remaining = TIMEOUT_MS - (Date.now() - last)
  return Math.max(0, Math.floor(remaining / 1000))
}

let timerId = null

/**
 * 启动定时检测器
 * 每 30 秒检查一次，超时则回调
 * @param {Function} onTimeout 超时回调
 */
export function startTimeoutWatcher(onTimeout) {
  stopTimeoutWatcher()
  timerId = setInterval(() => {
    if (isSessionTimeout()) {
      stopTimeoutWatcher()
      onTimeout && onTimeout()
    }
  }, 30 * 1000)
}

/**
 * 停止定时检测器
 */
export function stopTimeoutWatcher() {
  if (timerId) {
    clearInterval(timerId)
    timerId = null
  }
}
