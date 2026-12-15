import router from './router'
import store from './store'
import { Message, MessageBox } from 'element-ui'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { getToken } from '@/utils/auth'
import { isRelogin } from '@/utils/request'
import { updateLastActiveTime, isSessionTimeout, startTimeoutWatcher, stopTimeoutWatcher } from '@/utils/session-timeout'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register', '/sso/callback']

// 标记是否已弹出超时提示，避免重复弹窗
let timeoutAlertShown = false

/**
 * 会话超时处理：清除 token，停止检测，提示用户，跳转登录
 */
function handleSessionTimeout(redirectPath) {
  if (timeoutAlertShown) return
  timeoutAlertShown = true
  stopTimeoutWatcher()
  store.dispatch('FedLogOut').then(() => {
    MessageBox.confirm(
      '由于您长时间未操作，为保障账户安全，请重新登录。',
      '会话已超时',
      { confirmButtonText: '重新登录', cancelButtonText: '取消', type: 'warning', closeOnClickModal: false }
    ).then(() => {
      timeoutAlertShown = false
      router.push({ path: '/login', query: { redirect: redirectPath } })
    }).catch(() => {
      timeoutAlertShown = false
    })
  })
}

router.beforeEach((to, from, next) => {
  NProgress.start()
  if (getToken()) {
    // 检查会话是否超时（30分钟无操作）
    if (isSessionTimeout()) {
      handleSessionTimeout(to.fullPath)
      next(false) // 中断当前导航
      NProgress.done()
      return
    }
    // 每次路由切换更新最后操作时间
    updateLastActiveTime()

    to.meta.title && store.dispatch('settings/setTitle', to.meta.title)
    /* has token*/
    if (to.path === '/login') {
      next({ path: '/' })
      NProgress.done()
    } else {
      if (store.getters.roles.length === 0) {
        isRelogin.show = true
        // 判断当前用户是否已拉取完user_info信息
        store.dispatch('GetInfo').then(() => {
          isRelogin.show = false
          store.dispatch('GenerateRoutes').then(accessRoutes => {
            // 根据roles权限生成可访问的路由表
            router.addRoutes(accessRoutes) // 动态添加可访问路由表
            // 启动定时检测器（30秒轮询一次，超时则触发回调）
            startTimeoutWatcher(() => {
              if (!timeoutAlertShown) {
                handleSessionTimeout(router.currentRoute.fullPath)
              }
            })
            next({ ...to, replace: true }) // hack方法 确保addRoutes已完成
          })
        }).catch(err => {
            store.dispatch('LogOut').then(() => {
              Message.error(err)
              next({ path: '/' })
            })
          })
      } else {
        next()
      }
    }
  } else {
    // 没有token
    if (whiteList.indexOf(to.path) !== -1) {
      // 在免登录白名单，直接进入
      next()
    } else {
      next(`/login?redirect=${to.fullPath}`) // 否则全部重定向到登录页
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})
