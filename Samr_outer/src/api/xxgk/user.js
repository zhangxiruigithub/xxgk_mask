import request from '@/utils/request'

// 获取当前登录用户的XXGK_USER信息（脱敏字段）
// 返回 userType(用于判断表单类型) + 自然人/企业脱敏信息
export function getUserXxgkProfile() {
  return request({
    url: '/xxgk/user/profile',
    method: 'get'
  })
}
