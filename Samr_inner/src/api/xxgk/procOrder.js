import request from '@/utils/request'

// 查询政府信息公开办理单列表
export function listProcOrder(query) {
  return request({
    url: '/xxgk/procOrder/list',
    method: 'get',
    params: query
  })
}

// 查询政府信息公开办理单详细
export function getProcOrder(id) {
  return request({
    url: '/xxgk/procOrder/' + id,
    method: 'get'
  })
}

// 新增政府信息公开办理单
export function addProcOrder(data) {
  return request({
    url: '/xxgk/procOrder',
    method: 'post',
    data: data
  })
}

// 修改政府信息公开办理单（用POST替代PUT，兼容nginx/AAS9对PUT方法的限制）
export function updateProcOrder(data) {
  return request({
    url: '/xxgk/procOrder/update',
    method: 'post',
    data: data
  })
}

// 删除政府信息公开办理单（用POST替代DELETE，兼容nginx/AAS9对DELETE方法的限制）
export function delProcOrder(ids) {
  return request({
    url: '/xxgk/procOrder/' + ids,
    method: 'post'
  })
}

// 查询指定年份已存在办理单的最大序号（全局，用于分拨司局对话框计算下一个文书号序号）
export function getMaxOrderSeq(year) {
  return request({
    url: '/xxgk/procOrder/maxSeq/' + year,
    method: 'get'
  })
}
