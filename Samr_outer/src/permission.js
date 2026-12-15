import router from './router'
import store from './store'
import { Message, MessageBox } from 'element-ui'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { getToken } from '@/utils/auth'
import { updateLastActiveTime, isSessionTimeout, startTimeoutWatcher, stopTimeoutWatcher } from '@/utils/session-timeout'
import { isGuideAgreed } from '@/utils/notice-guide'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register', '/sso/callback', '/xxgk/guide']
let timeoutAlertShown = false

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
    if (isSessionTimeout()) {
      handleSessionTimeout(to.fullPath)
      next(false)
      NProgress.done()
      return
    }
    updateLastActiveTime()
    to.meta.title && store.dispatch('settings/setTitle', to.meta.title)
    if (to.path === '/login') {
      next({ path: '/' })
      NProgress.done()
    } else {
      // 申请须知强制拦截：本次登录未确认"已阅读并同意"前，除须知页外任何业务页面一律重定向回须知页
      // 已读标记与当前 token 绑定（utils/notice-guide.js），token 变化即重新拦截；两个登录入口不再各自判定，统一由本守卫兜底
      if (to.path !== '/xxgk/guide' && !isGuideAgreed()) {
        next({ path: '/xxgk/guide', query: { redirect: to.fullPath } })
        NProgress.done()
        return
      }
      if (store.getters.roles.length === 0 || !store.getters.userType) {
        store.dispatch('GetInfo').then(() => {
          startTimeoutWatcher(() => {
            if (!timeoutAlertShown) {
              handleSessionTimeout(router.currentRoute.fullPath)
            }
          })
          next()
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
    if (whiteList.indexOf(to.path) !== -1) {
      next()
    } else {
      next(`/login?redirect=${to.fullPath}`)
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})
