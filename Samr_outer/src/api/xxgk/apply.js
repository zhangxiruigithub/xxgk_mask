import request from '@/utils/request'

// 查询当前用户政府信息公开申请列表（走 V_XXGK_APPLY_USER 视图）
export function listApply(query) {
  return request({
    url: '/xxgk/apply/myList',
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

// 查询当前用户申请详情（走 V_XXGK_APPLY_USER 视图，含按钮状态派生列）
export function getMyApplyDetail(id) {
  return request({
    url: '/xxgk/apply/myDetail/' + id,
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

// 查询当前用户本月已提交申请数量（收费阈值统计）
export function countCurrentMonth() {
  return request({
    url: '/xxgk/apply/countCurrentMonth',
    method: 'get'
  })
}

// 查询申请单的答复文书（display_flg=1 的附件）
export function getReplyDocs(applyNo) {
  return request({
    url: '/xxgk/apply/replyDocs/' + applyNo,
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

// 申请人上传补正材料确认提交
// 用户在补正材料上传对话框（temp-mode）分批上传文件后，
// 点击"确认提交"调本接口，触发 UPLOAD_SUPPLEMENT_MATERIAL 状态机：
//   - 状态机内部 processOaAttachments 转正 valid temp 附件 + 软删已删除的
//   - 办理单 SUPP_STATUS=SUPP_COMPLETED + SUPP_RECEIVE_AT
//   - 申请单聚合 SUPP_RECEIVE_AT / SUPP_UPLOAD_AT
//
// @param applyNo  申请单号（路径变量）
// @param body     附件处理参数：{ validAttachIds, deletedAttachIds, attachType, attachSource }
export function uploadSuppMaterial(applyNo, body) {
  return request({
    url: '/xxgk/apply/suppMaterial/' + applyNo,
    method: 'post',
    data: body || {}
  })
}
