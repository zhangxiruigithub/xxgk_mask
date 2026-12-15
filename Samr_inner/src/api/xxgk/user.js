import request from '@/utils/request'

// 查询信息公开用户列表
export function listUser(query) {
  return request({
    url: '/xxgk/user/list',
    method: 'get',
    params: query
  })
}

// 查询信息公开用户详细
export function getUser(userId) {
  return request({
    url: '/xxgk/user/' + userId,
    method: 'get'
  })
}

// 新增信息公开用户
export function addUser(data) {
  return request({
    url: '/xxgk/user',
    method: 'post',
    data: data
  })
}

// 修改信息公开用户（用POST替代PUT，兼容nginx/AAS9对PUT方法的限制）
export function updateUser(data) {
  return request({
    url: '/xxgk/user/update',
    method: 'post',
    data: data
  })
}

// 删除信息公开用户（用POST替代DELETE，兼容nginx/AAS9对DELETE方法的限制）
export function delUser(userIds) {
  return request({
    url: '/xxgk/user/' + userIds,
    method: 'post'
  })
}

// 获取当前登录用户的XXGK_USER信息（脱敏字段）——与 Samr-outer 对齐
// 返回 userType(用于判断表单类型) + 自然人/企业脱敏信息
export function getUserXxgkProfile() {
  return request({
    url: '/xxgk/user/profile',
    method: 'get'
  })
}
