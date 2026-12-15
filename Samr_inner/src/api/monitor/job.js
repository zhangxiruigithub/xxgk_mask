import request from '@/utils/request'

// 查询定时任务调度列表
export function listJob(query) {
  return request({
    url: '/monitor/job/list',
    method: 'get',
    params: query
  })
}

// 查询定时任务调度详细
export function getJob(jobId) {
  return request({
    url: '/monitor/job/' + jobId,
    method: 'get'
  })
}

// 新增定时任务调度
export function addJob(data) {
  return request({
    url: '/monitor/job',
    method: 'post',
    data: data
  })
}

// 修改定时任务调度  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function updateJob(data) {
  return request({
    url: '/monitor/job/edit',
    method: 'post',
    data: data
  })
}

// 删除定时任务调度  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
// updated by zhangxl on 20261028 修复：强制用 [].concat 把单值/数组统一转数组，避免后端 Map 接单个值时 ClassCastException 崩 500
export function delJob(jobId) {
  return request({
    url: '/monitor/job/remove',
    method: 'post',
    data: { jobIds: [].concat(jobId) }
  })
}

// 任务状态修改  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function changeJobStatus(jobId, status) {
  const data = {
    jobId,
    status
  }
  return request({
    url: '/monitor/job/changeStatus',
    method: 'post',
    data: data
  })
}


// 定时任务立即执行一次  // updated by zhangxl on 20261027 三方安全测试：PUT/DELETE 改 POST
export function runJob(jobId, jobGroup) {
  const data = {
    jobId,
    jobGroup
  }
  return request({
    url: '/monitor/job/run',
    method: 'post',
    data: data
  })
}