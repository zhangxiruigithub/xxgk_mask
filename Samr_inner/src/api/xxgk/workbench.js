import request from '@/utils/request'

// 查询政府信息公开工作台列表
export function listWorkbench(query) {
  return request({
    url: '/xxgk/workbench/list',
    method: 'get',
    params: query
  })
}

// 工作台统计（全量未办结申请的多维度分组计数，独立于列表分页）
// 后端走 GET /xxgk/workbench/stat，返回 { INPUT:2, SUBMITTED:5, ... }
export function statWorkbench(query) {
  return request({
    url: '/xxgk/workbench/stat',
    method: 'get',
    params: query
  })
}

// 查询政府信息公开工作台详细（含申请人信息）
export function getWorkbench(id) {
  return request({
    url: '/xxgk/workbench/' + id,
    method: 'get'
  })
}

// 修改政府信息公开工作台（仅备注、答复方式等补充字段，用POST替代PUT，兼容nginx/AAS9对PUT方法的限制）
export function updateWorkbench(data) {
  return request({
    url: '/xxgk/workbench/update',
    method: 'post',
    data: data
  })
}

// 下载政府信息公开申请书PDF（仅转办OA后可下载）
// 使用 axios 携带 Authorization 头，避免 window.open 导致认证失败
export function exportApplyPdf(id) {
  return request({
    url: '/xxgk/procOrder/exportApplyPdf/' + id,
    method: 'get',
    responseType: 'blob'
  })
}
