import request from '@/utils/request'

// 查询工作日历月度数据
export function listWorkCalendar(query) {
  return request({
    url: '/xxgk/workCalendar/list',
    method: 'get',
    params: query
  })
}

// 查询单日详细
export function getWorkCalendar(date) {
  return request({
    url: '/xxgk/workCalendar/' + date,
    method: 'get'
  })
}

// 新增/更新工作日历（按日期 upsert）
export function saveWorkCalendar(data) {
  return request({
    url: '/xxgk/workCalendar',
    method: 'post',
    data: data
  })
}

// 批量删除工作日历（用POST替代DELETE，兼容nginx/AAS9对DELETE方法的限制）
export function delWorkCalendar(dates) {
  return request({
    url: '/xxgk/workCalendar/dates',
    method: 'post',
    data: dates
  })
}

// 导入工作日历
export function importWorkCalendar(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/xxgk/workCalendar/import',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 下载导入模板
export function downloadTemplate() {
  return request({
    url: '/xxgk/workCalendar/importTemplate',
    method: 'get',
    responseType: 'blob'
  })
}
