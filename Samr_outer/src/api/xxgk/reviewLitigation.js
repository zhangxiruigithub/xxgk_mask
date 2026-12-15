import request from '@/utils/request'

// 查询行政复议诉讼统计列表
export function listReviewLitigation(query) {
  return request({
    url: '/xxgk/reviewLitigation/list',
    method: 'get',
    params: query
  })
}

// 查询行政复议诉讼统计详细
export function getReviewLitigation(id) {
  return request({
    url: '/xxgk/reviewLitigation/' + id,
    method: 'get'
  })
}

// 新增行政复议诉讼统计
export function addReviewLitigation(data) {
  return request({
    url: '/xxgk/reviewLitigation',
    method: 'post',
    data: data
  })
}

// 修改行政复议诉讼统计（用POST替代PUT，兼容nginx/AAS9对PUT方法的限制）
export function updateReviewLitigation(data) {
  return request({
    url: '/xxgk/reviewLitigation/update',
    method: 'post',
    data: data
  })
}

// 删除行政复议诉讼统计（用POST替代DELETE，兼容nginx/AAS9对DELETE方法的限制）
export function delReviewLitigation(ids) {
  return request({
    url: '/xxgk/reviewLitigation/' + ids,
    method: 'post'
  })
}
