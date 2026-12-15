import request from '@/utils/request'

// 查询政府信息公开申请列表
export function listApply(query) {
  return request({
    url: '/xxgk/apply/list',
    method: 'get',
    params: query
  })
}

// 查询政府信息公开申请详细
export function getApply(id) {
  return request({
    url: '/xxgk/apply/' + id,
    method: 'get'
  })
}

// 新增政府信息公开申请
export function addApply(data) {
  return request({
    url: '/xxgk/apply',
    method: 'post',
    data: data
  })
}

// 修改政府信息公开申请（用POST替代PUT，兼容nginx/AAS9对PUT方法的限制）
export function updateApply(data) {
  return request({
    url: '/xxgk/apply/update',
    method: 'post',
    data: data
  })
}

// 删除政府信息公开申请（用POST替代DELETE，兼容nginx/AAS9对DELETE方法的限制）
export function delApply(ids) {
  return request({
    url: '/xxgk/apply/' + ids,
    method: 'post'
  })
}

// 撤销申请（已提交状态下可撤销）
export function revokeApply(id, data) {
  return request({
    url: '/xxgk/apply/revoke/' + id,
    method: 'post',
    data: data || {}
  })
}

// 查询当前用户草稿数量
export function countDraft() {
  return request({
    url: '/xxgk/apply/countDraft',
    method: 'get'
  })
}

// 查询当前用户申请详情（走 V_XXGK_APPLY_USER 视图，含按钮状态派生列）—— 与 Samr-outer 对齐
export function getMyApplyDetail(id) {
  return request({
    url: '/xxgk/apply/myDetail/' + id,
    method: 'get'
  })
}

// 查询申请单的附件列表（含申请材料和补正材料，已过滤征询函/答复书等内部文书）
export function getApplyAttachs(applyNo) {
  return request({
    url: '/xxgk/apply/attachs/' + applyNo,
    method: 'get'
  })
}
