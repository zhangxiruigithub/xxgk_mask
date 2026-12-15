import request from '@/utils/request'

// 查询操作日志列表
export function listBizOper(query) {
  return request({
    url: '/xxgk/bizOper/list',
    method: 'get',
    params: query
  })
}

// 查询操作日志详细
export function getBizOper(id) {
  return request({
    url: '/xxgk/bizOper/' + id,
    method: 'get'
  })
}

// 按申请单号查询全部业务操作日志
export function getBizOperByApplyNo(applyNo) {
  return request({
    url: '/xxgk/bizOper/applyNo/' + applyNo,
    method: 'get'
  })
}

// 按办理单号查询业务操作日志
export function getBizOperByOrderNo(orderNo) {
  return request({
    url: '/xxgk/bizOper/orderNo/' + orderNo,
    method: 'get'
  })
}

// 删除操作日志（用POST替代DELETE，兼容nginx/AAS9对DELETE方法的限制）
export function delBizOper(ids) {
  return request({
    url: '/xxgk/bizOper/' + ids,
    method: 'post'
  })
}
