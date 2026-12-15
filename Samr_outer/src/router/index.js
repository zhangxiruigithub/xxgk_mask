import Vue from 'vue'
import Router from 'vue-router'
import Layout from '@/layout'

Vue.use(Router)

export const constantRoutes = [
  { path: '/redirect', component: Layout, hidden: true, children: [{ path: '/redirect/:path(.*)', component: () => import('@/views/redirect') }] },
  { path: '/login', component: () => import('@/views/login'), hidden: true },
  { path: '/sso/callback', component: () => import('@/views/sso/callback'), hidden: true },
  { path: '/404', component: () => import('@/views/error/404'), hidden: true },
  { path: '/401', component: () => import('@/views/error/401'), hidden: true },
  {
    path: '',
    component: Layout,
    redirect: 'index',
    children: [
      { path: 'index', component: () => import('@/views/index'), name: 'Index', meta: { title: '首页', icon: 'dashboard', affix: true } },
      { path: 'xxgk/guide', name: 'Guide', component: () => import('@/views/xxgk/apply/guide'), meta: { title: '申请须知' }, hidden: true },
      { path: 'xxgk/apply', name: 'MyApply', component: () => import('@/views/xxgk/apply/index'), meta: { title: '我的申请', icon: 'form' } },
      { path: 'xxgk/apply/detail', name: 'ApplyDetail', component: () => import('@/views/xxgk/apply/detail'), meta: { title: '申请详情' } },
      { path: 'xxgk/apply/nature/add', name: 'NatureAdd', component: () => import('@/views/xxgk/apply/nature/add'), meta: { title: '自然人申请' } },
      { path: 'xxgk/apply/nature/edit', name: 'NatureEdit', component: () => import('@/views/xxgk/apply/nature/edit'), meta: { title: '修改申请' } },
      { path: 'xxgk/apply/ent/add', name: 'EntAdd', component: () => import('@/views/xxgk/apply/ent/add'), meta: { title: '法人申请' } },
      { path: 'xxgk/apply/ent/edit', name: 'EntEdit', component: () => import('@/views/xxgk/apply/ent/edit'), meta: { title: '修改申请' } }
    ]
  },
  { path: '/user', component: Layout, hidden: true, redirect: 'noredirect', children: [{ path: 'profile', component: () => import('@/views/profile/index'), name: 'Profile', meta: { title: '个人中心', icon: 'user' } }] }
]

let routerPush = Router.prototype.push
let routerReplace = Router.prototype.replace
Router.prototype.push = function push(location) { return routerPush.call(this, location).catch(err => err) }
Router.prototype.replace = function push(location) { return routerReplace.call(this, location).catch(err => err) }

export default new Router({
  mode: 'hash',
  base: process.env.VUE_APP_PUBLIC_PATH,
  scrollBehavior: () => ({ y: 0 }),
  routes: constantRoutes
})
