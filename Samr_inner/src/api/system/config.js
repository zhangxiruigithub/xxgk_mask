import request from '@/utils/request'

// 查询参数列表
export function listConfig(query) {
  return request({
    url: '/system/config/list',
    method: 'get',
    params: query
  })
}

// 查询参数详细
export function getConfig(configId) {
  return request({
    url: '/system/config/' + configId,
    method: 'get'
  })
}

// 根据参数键名查询参数值
export function getConfigKey(configKey) {
  return request({
    url: '/system/config/configKey/' + configKey,
    method: 'get'
  })
}

// 新增参数配置
export function addConfig(data) {
  return request({
    url: '/system/config',
    method: 'post',
    data: data
  })
}

// 修改参数配置  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function updateConfig(data) {
  return request({
    url: '/system/config/edit',
    method: 'post',
    data: data
  })
}

// 删除参数配置  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
// updated by zhangxl on 20261028 修复：强制用 [].concat 把单值/数组统一转数组，避免后端 Map 接单个值时 ClassCastException 崩 500
export function delConfig(configId) {
  return request({
    url: '/system/config/remove',
    method: 'post',
    data: { configIds: [].concat(configId) }
  })
}

// 刷新参数缓存  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function refreshCache() {
  return request({
    url: '/system/config/refreshCache',
    method: 'post'
  })
}
