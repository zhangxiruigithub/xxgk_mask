import request from '@/utils/request'

// 查询部门列表
export function listDept(query) {
  return request({
    url: '/system/dept/list',
    method: 'get',
    params: query
  })
}

// 查询部门列表（排除节点）
export function listDeptExcludeChild(deptId) {
  return request({
    url: '/system/dept/list/exclude/' + deptId,
    method: 'get'
  })
}

// 查询部门详细
export function getDept(deptId) {
  return request({
    url: '/system/dept/' + deptId,
    method: 'get'
  })
}

// 新增部门
export function addDept(data) {
  return request({
    url: '/system/dept',
    method: 'post',
    data: data
  })
}

// 修改部门  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function updateDept(data) {
  return request({
    url: '/system/dept/edit',
    method: 'post',
    data: data
  })
}

// 删除部门  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function delDept(deptId) {
  return request({
    url: '/system/dept/remove',
    method: 'post',
    data: { deptId: deptId }
  })
}