import request from '@/utils/request'

// 查询字典类型列表
export function listType(query) {
  return request({
    url: '/system/dict/type/list',
    method: 'get',
    params: query
  })
}

// 查询字典类型详细
export function getType(dictId) {
  return request({
    url: '/system/dict/type/' + dictId,
    method: 'get'
  })
}

// 新增字典类型
export function addType(data) {
  return request({
    url: '/system/dict/type',
    method: 'post',
    data: data
  })
}

// 修改字典类型  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function updateType(data) {
  return request({
    url: '/system/dict/type/edit',
    method: 'post',
    data: data
  })
}

// 删除字典类型  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
// updated by zhangxl on 20261028 修复：强制用 [].concat 把单值/数组统一转数组，避免后端 Map 接单个值时 ClassCastException 崩 500
export function delType(dictId) {
  return request({
    url: '/system/dict/type/remove',
    method: 'post',
    data: { dictIds: [].concat(dictId) }
  })
}

// 刷新字典缓存  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function refreshCache() {
  return request({
    url: '/system/dict/type/refreshCache',
    method: 'post'
  })
}

// 获取字典选择框列表
export function optionselect() {
  return request({
    url: '/system/dict/type/optionselect',
    method: 'get'
  })
}