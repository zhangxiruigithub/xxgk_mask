import { getToken } from '@/utils/auth'

/**
 * 申请须知已读标记（localStorage 承载）
 *
 * 设计要点：
 * 1. 标记值存当前登录 token。token 每次登录由后端重新生成（TokenService.createToken 使用 fastUUID），
 *    会话续期只延长 Redis 有效期、不更换 token 串，因此"标记值 == 当前 token"即代表本次登录已完成确认，
 *    天然实现"每次登录弹一次"，token 变化后旧标记自动失效；
 * 2. 使用 localStorage 而非 sessionStorage：同一 token 下刷新页面、新开标签页都不会重复弹窗；
 * 3. 退出登录、会话超时须调用 clearGuideAgreed 清理旧 token 标记，避免残留脏值。
 */
const GUIDE_AGREED_KEY = 'xxgk_guide_agreed'

/**
 * 本次登录是否已完成申请须知确认
 * 无 token，或标记值与当前 token 不一致，均视为未确认
 */
export function isGuideAgreed() {
  const token = getToken()
  return !!token && localStorage.getItem(GUIDE_AGREED_KEY) === token
}

/**
 * 记录本次登录已确认申请须知（以当前 token 作为标记值）
 * 无 token 时不写入，避免未登录状态（须知页在白名单内可匿名访问）产生脏标记
 */
export function markGuideAgreed() {
  const token = getToken()
  if (!token) {
    return
  }
  localStorage.setItem(GUIDE_AGREED_KEY, token)
}

/**
 * 清理已读标记（退出登录、会话超时时调用）
 */
export function clearGuideAgreed() {
  localStorage.removeItem(GUIDE_AGREED_KEY)
}
