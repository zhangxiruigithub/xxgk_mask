import request from '@/utils/request'

// 查询申请主体类型统计（饼图）
export function statApplicantType(query) {
  return request({
    url: '/xxgk/stat/applicantType',
    method: 'get',
    params: query
  })
}

// 查询答复状态统计（饼图）
export function statAnswerStatus(query) {
  return request({
    url: '/xxgk/stat/answerStatus',
    method: 'get',
    params: query
  })
}

// 查询申请书按月统计（柱状/折线趋势）
export function statMonthlyApply(query) {
  return request({
    url: '/xxgk/stat/monthlyApply',
    method: 'get',
    params: query
  })
}

// 查询用途类型按月统计（堆叠柱状）
export function statMonthlyUsage(query) {
  return request({
    url: '/xxgk/stat/monthlyUsage',
    method: 'get',
    params: query
  })
}

// 查询申请主体 × 完成状态统计（堆积柱 + 双环形图共用）
export function statSubjectCompletion(query) {
  return request({
    url: '/xxgk/stat/subjectCompletion',
    method: 'get',
    params: query
  })
}

// 查询获取信息方式按月统计（堆叠柱状）
export function statMonthlyInfoFormat(query) {
  return request({
    url: '/xxgk/stat/monthlyInfoFormat',
    method: 'get',
    params: query
  })
}
