import request from '@/utils/request'

// 查询公告列表
export function listNotice(query) {
  return request({
    url: '/system/notice/list',
    method: 'get',
    params: query
  })
}

// 查询公告详细
export function getNotice(noticeId) {
  return request({
    url: '/system/notice/' + noticeId,
    method: 'get'
  })
}

// 新增公告
export function addNotice(data) {
  return request({
    url: '/system/notice',
    method: 'post',
    data: data
  })
}

// 修改公告  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function updateNotice(data) {
  return request({
    url: '/system/notice/edit',
    method: 'post',
    data: data
  })
}

// 删除公告  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
// updated by zhangxl on 20261028 修复：强制用 [].concat 把单值/数组统一转数组，避免后端 Map 接单个值时 ClassCastException 崩 500
export function delNotice(noticeId) {
  return request({
    url: '/system/notice/remove',
    method: 'post',
    data: { noticeIds: [].concat(noticeId) }
  })
}