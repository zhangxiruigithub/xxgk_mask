import request from '@/utils/request'

// 查询审计操作日志列表
export function listAuditOper(query) {
  return request({
    url: '/xxgk/auditOper/list',
    method: 'get',
    params: query
  })
}

// 查询审计操作日志详细
export function getAuditOper(id) {
  return request({
    url: '/xxgk/auditOper/' + id,
    method: 'get'
  })
}

// 删除审计操作日志（用POST替代DELETE，兼容nginx/AAS9对DELETE方法的限制）
export function delAuditOper(ids) {
  return request({
    url: '/xxgk/auditOper/' + ids,
    method: 'post'
  })
}
