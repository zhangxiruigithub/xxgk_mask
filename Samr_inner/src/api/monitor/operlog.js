import request from '@/utils/request'

// 查询操作日志列表
export function list(query) {
  return request({
    url: '/monitor/operlog/list',
    method: 'get',
    params: query
  })
}

// 删除操作日志  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
// updated by zhangxl on 20261028 修复：强制用 [].concat 把单值/数组统一转数组，避免后端 Map 接单个值时 ClassCastException 崩 500
export function delOperlog(operId) {
  return request({
    url: '/monitor/operlog/remove',
    method: 'post',
    data: { operIds: [].concat(operId) }
  })
}

// 清空操作日志  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function cleanOperlog() {
  return request({
    url: '/monitor/operlog/clean',
    method: 'post'
  })
}
