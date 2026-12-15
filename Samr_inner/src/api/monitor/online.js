import request from '@/utils/request'

// 查询在线用户列表
export function list(query) {
  return request({
    url: '/monitor/online/list',
    method: 'get',
    params: query
  })
}

// 强退用户  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function forceLogout(tokenId) {
  return request({
    url: '/monitor/online/forceLogout',
    method: 'post',
    data: { tokenId: tokenId }
  })
}
