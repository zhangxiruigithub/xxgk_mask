import request from '@/utils/request'

// 查询岗位列表
export function listPost(query) {
  return request({
    url: '/system/post/list',
    method: 'get',
    params: query
  })
}

// 查询岗位详细
export function getPost(postId) {
  return request({
    url: '/system/post/' + postId,
    method: 'get'
  })
}

// 新增岗位
export function addPost(data) {
  return request({
    url: '/system/post',
    method: 'post',
    data: data
  })
}

// 修改岗位  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function updatePost(data) {
  return request({
    url: '/system/post/edit',
    method: 'post',
    data: data
  })
}

// 删除岗位  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
// updated by zhangxl on 20261028 修复：强制用 [].concat 把单值/数组统一转数组，避免后端 Map 接单个值时 ClassCastException 崩 500
export function delPost(postId) {
  return request({
    url: '/system/post/remove',
    method: 'post',
    data: { postIds: [].concat(postId) }
  })
}
