import auth from '@/plugins/auth'
import router, { constantRoutes, dynamicRoutes } from '@/router'
import { getRouters } from '@/api/menu'
import Layout from '@/layout/index'
import ParentView from '@/components/ParentView'
import InnerLink from '@/layout/components/InnerLink'

const permission = {
  state: {
    routes: [],
    addRoutes: [],
    defaultRoutes: [],
    topbarRouters: [],
    sidebarRouters: []
  },
  mutations: {
    SET_ROUTES: (state, routes) => {
      state.addRoutes = routes
      state.routes = constantRoutes.concat(routes)
    },
    SET_DEFAULT_ROUTES: (state, routes) => {
      state.defaultRoutes = constantRoutes.concat(routes)
    },
    SET_TOPBAR_ROUTES: (state, routes) => {
      state.topbarRouters = routes
    },
    SET_SIDEBAR_ROUTERS: (state, routes) => {
      state.sidebarRouters = routes
    },
  },
  actions: {
    // 生成路由
    GenerateRoutes({ commit }) {
      return new Promise(resolve => {
        // 向后端请求路由数据
        getRouters().then(res => {
          const sdata = JSON.parse(JSON.stringify(res.data))
          const rdata = JSON.parse(JSON.stringify(res.data))
          // 方案A：将工作台（xxgk/workbench）菜单入口重定向到首页 /index，并隐藏列表子节点，
          // 保留 add/detail/natureAdd/entAdd 等子路由正常注册，避免出现两个工作台入口
          adaptWorkbenchRoutes(sdata)
          adaptWorkbenchRoutes(rdata)
          const sidebarRoutes = filterAsyncRouter(sdata)
          const rewriteRoutes = filterAsyncRouter(rdata, false, true)
          const asyncRoutes = filterDynamicRoutes(dynamicRoutes);
          rewriteRoutes.push({ path: '*', redirect: '/404', hidden: true })
          router.addRoutes(asyncRoutes);
          commit('SET_ROUTES', rewriteRoutes)
          commit('SET_SIDEBAR_ROUTERS', constantRoutes.concat(sidebarRoutes))
          commit('SET_DEFAULT_ROUTES', sidebarRoutes)
          commit('SET_TOPBAR_ROUTES', sidebarRoutes)
          resolve(rewriteRoutes)
        })
      })
    }
  }
}

// 遍历后台传来的路由字符串，转换为组件对象
function filterAsyncRouter(asyncRouterMap, lastRouter = false, type = false) {
  return asyncRouterMap.filter(route => {
    if (type && route.children) {
      route.children = filterChildren(route.children)
    }
    if (route.component) {
      // Layout ParentView 组件特殊处理
      if (route.component === 'Layout') {
        route.component = Layout
      } else if (route.component === 'ParentView') {
        route.component = ParentView
      } else if (route.component === 'InnerLink') {
        route.component = InnerLink
      } else {
        route.component = loadView(route.component)
      }
    }
    if (route.children != null && route.children && route.children.length) {
      route.children = filterAsyncRouter(route.children, route, type)
    } else {
      delete route['children']
      delete route['redirect']
    }
    return true
  })
}

function filterChildren(childrenMap, lastRouter = false) {
  var children = []
  childrenMap.forEach((el, index) => {
    if (el.children && el.children.length) {
      if (el.component === 'ParentView' && !lastRouter) {
        el.children.forEach(c => {
          c.path = el.path + '/' + c.path
          if (c.children && c.children.length) {
            children = children.concat(filterChildren(c.children, c))
            return
          }
          children.push(c)
        })
        return
      }
    }
    if (lastRouter) {
      el.path = lastRouter.path + '/' + el.path
    }
    children = children.concat(el)
  })
  return children
}

// 动态路由遍历，验证是否具备权限
export function filterDynamicRoutes(routes) {
  const res = []
  routes.forEach(route => {
    if (route.permissions) {
      if (auth.hasPermiOr(route.permissions)) {
        res.push(route)
      }
    } else if (route.roles) {
      if (auth.hasRoleOr(route.roles)) {
        res.push(route)
      }
    }
  })
  return res
}

export const loadView = (view) => {
  if (process.env.NODE_ENV === 'development') {
    return (resolve) => require([`@/views/${view}`], resolve)
  } else {
    // 使用 import 实现生产环境的路由懒加载
    return () => import(`@/views/${view}`)
  }
}

/**
 * 工作台路由适配：方案A —— 左侧工作台菜单点击跳首页 /index
 * 1. 找到 workbench 父级目录节点，设置 redirect='/index'
 * 2. 将 workbench/index 列表子节点设为 hidden，避免和首页工作台内容重复显示
 * 3. 保留 add/detail/natureAdd/entAdd 等子路由，保证工作台子页面返回跳转正常
 *
 * @param {Array} routes 后端返回的菜单路由数据（会被修改）
 */
function adaptWorkbenchRoutes(routes) {
  if (!Array.isArray(routes)) return
  routes.forEach(route => {
    // 匹配父节点：path='xxgk' 或 path='workbench'
    if (route.path === 'workbench') {
      // 直接是工作台父节点
      route.redirect = '/index'
      hideWorkbenchIndexChild(route)
    } else if (route.path === 'xxgk' && Array.isArray(route.children)) {
      // 找到 xxgk 下的 workbench 子节点
      const workbench = route.children.find(c => c.path === 'workbench')
      if (workbench) {
        workbench.redirect = '/index'
        hideWorkbenchIndexChild(workbench)
      }
    }
    // 递归处理子节点（兼容更深层级的菜单结构）
    if (Array.isArray(route.children)) {
      adaptWorkbenchRoutes(route.children)
    }
  })
}

/**
 * 将 workbench 下的 index 列表子节点设为 hidden
 */
function hideWorkbenchIndexChild(parent) {
  if (!Array.isArray(parent.children)) return
  parent.children.forEach(child => {
    if (child.path === 'index' || child.path === '') {
      child.hidden = true
    }
  })
}

export default permission
