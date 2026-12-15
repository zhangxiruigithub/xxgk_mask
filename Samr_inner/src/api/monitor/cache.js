import request from '@/utils/request'

// 查询缓存详细
export function getCache() {
  return request({
    url: '/monitor/cache',
    method: 'get'
  })
}

// 查询缓存名称列表
export function listCacheName() {
  return request({
    url: '/monitor/cache/getNames',
    method: 'get'
  })
}

// 查询缓存键名列表
export function listCacheKey(cacheName) {
  return request({
    url: '/monitor/cache/getKeys/' + cacheName,
    method: 'get'
  })
}

// 查询缓存内容
export function getCacheValue(cacheName, cacheKey) {
  return request({
    url: '/monitor/cache/getValue/' + cacheName + '/' + cacheKey,
    method: 'get'
  })
}

// 清理指定名称缓存  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function clearCacheName(cacheName) {
  return request({
    url: '/monitor/cache/clearCacheName/' + cacheName,
    method: 'post'
  })
}

// 清理指定键名缓存  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function clearCacheKey(cacheKey) {
  return request({
    url: '/monitor/cache/clearCacheKey/' + cacheKey,
    method: 'post'
  })
}

// 清理全部缓存  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function clearCacheAll() {
  return request({
    url: '/monitor/cache/clearCacheAll',
    method: 'post'
  })
}
