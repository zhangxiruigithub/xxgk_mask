import Vue from 'vue'   //加载 Vue 核心库，得到 Vue 构造函数，所有 Vue 功能的基础
import Cookies from 'js-cookie'  //Cookie 工具库，用来存储 token、主题设置等

import Element from 'element-ui'  //加载 Element UI 组件库，项目里的按钮、表格、弹窗都来自它
import './assets/styles/element-variables.scss'

import '@/assets/styles/index.scss' // global css
import '@/assets/styles/ruoyi.scss' // 全局样式覆盖
import App from './App'  //加载 Vuex 状态管理，全局存储用户信息、菜单、权限等共享数据
import store from './store'  //加载 Vuex 状态管理，全局存储用户信息、菜单、权限等共享数据
import router from './router'  //加载路由配置，控制「浏览器地址 → 页面组件」的对应关系
import directive from './directive' // directive 自定义指令
import plugins from './plugins' // plugins 插件
import { download } from '@/utils/request'  //加载下载文件的工具函数

import './assets/icons' // icon
import './permission' // permission control 核心权限文件，注册路由守卫。这里只是注册规则，路由跳转时才真正执行
import { getDicts } from "@/api/system/dict/data";
import { getConfigKey } from "@/api/system/config";
import { parseTime, resetForm, addDateRange, selectDictLabel, selectDictLabels, handleTree } from "@/utils/ruoyi";
// 分页组件
import Pagination from "@/components/Pagination";
// 自定义表格工具组件
import RightToolbar from "@/components/RightToolbar"
// 富文本组件
import Editor from "@/components/Editor"
// 文件上传组件
import FileUpload from "@/components/FileUpload"
// 图片上传组件
import ImageUpload from "@/components/ImageUpload"
// 图片预览组件
import ImagePreview from "@/components/ImagePreview"
// 字典标签组件
import DictTag from '@/components/DictTag'
// 头部标签组件
import VueMeta from 'vue-meta'
// 字典数据组件
import DictData from '@/components/DictData'

// 全局方法挂载 
Vue.prototype.getDicts = getDicts
Vue.prototype.getConfigKey = getConfigKey
Vue.prototype.parseTime = parseTime
Vue.prototype.resetForm = resetForm
Vue.prototype.addDateRange = addDateRange
Vue.prototype.selectDictLabel = selectDictLabel
Vue.prototype.selectDictLabels = selectDictLabels
Vue.prototype.download = download
Vue.prototype.handleTree = handleTree

// 全局组件挂载 
Vue.component('DictTag', DictTag)
Vue.component('Pagination', Pagination)
Vue.component('RightToolbar', RightToolbar)
Vue.component('Editor', Editor)
Vue.component('FileUpload', FileUpload)
Vue.component('ImageUpload', ImageUpload)
Vue.component('ImagePreview', ImagePreview)


// 安装 Vue 插件
Vue.use(directive)
Vue.use(plugins)
Vue.use(VueMeta)
DictData.install()




/**
 * If you don't want to use mock-server
 * you want to use MockJs for mock api
 * you can execute: mockXHR()
 *
 * Currently MockJs will be used in the production environment,
 * please remove it before going online! ! !
 */



// 只在开发环境加载 mock
console.log("当前环境:", process.env.NODE_ENV);
if (process.env.NODE_ENV === 'development' && process.env.VUE_APP_USE_MOCK === 'true') {
  require('@/mock')
}


Vue.use(Element, {
  size: Cookies.get('size') || 'medium' // set element-ui default size
})

Vue.config.productionTip = false


new Vue({
  el: '#app',
  router,
  store,
  render: h => h(App)
})
