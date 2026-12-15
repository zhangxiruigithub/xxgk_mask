import request from '@/utils/request'

// 查询登录日志列表
export function list(query) {
  return request({
    url: '/monitor/logininfor/list',
    method: 'get',
    params: query
  })
}

// 删除登录日志  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
// updated by zhangxl on 20261028 修复：强制用 [].concat 把单值/数组统一转数组，避免后端 Map 接单个值时 ClassCastException 崩 500
export function delLogininfor(infoId) {
  return request({
    url: '/monitor/logininfor/remove',
    method: 'post',
    data: { infoIds: [].concat(infoId) }
  })
}

// 解锁用户登录状态
export function unlockLogininfor(userName) {
  return request({
    url: '/monitor/logininfor/unlock/' + userName,
    method: 'get'
  })
}

// 清空登录日志  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function cleanLogininfor() {
  return request({
    url: '/monitor/logininfor/clean',
    method: 'post'
  })
}
