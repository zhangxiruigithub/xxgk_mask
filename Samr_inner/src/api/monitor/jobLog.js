import request from '@/utils/request'

// 查询调度日志列表
export function listJobLog(query) {
  return request({
    url: '/monitor/jobLog/list',
    method: 'get',
    params: query
  })
}

// 删除调度日志  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
// updated by zhangxl on 20261028 修复：强制用 [].concat 把单值/数组统一转数组，避免后端 Map 接单个值时 ClassCastException 崩 500
export function delJobLog(jobLogId) {
  return request({
    url: '/monitor/jobLog/remove',
    method: 'post',
    data: { jobLogIds: [].concat(jobLogId) }
  })
}

// 清空调度日志  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function cleanJobLog() {
  return request({
    url: '/monitor/jobLog/clean',
    method: 'post'
  })
}
