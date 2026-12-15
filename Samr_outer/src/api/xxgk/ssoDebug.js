/**
 * 亚信 SSO 调试 API（临时，联调完成后删除）
 */
import request from '@/utils/request'

const baseUrl = '/xxgk/auth/samr/debug'

/** 1. 证书信息 + SDK 初始化状态 */
export function getCertInfo() {
  return request({
    url: baseUrl + '/certInfo',
    method: 'get'
  })
}

/** 2. SDK 初始化（加载证书） */
export function initSdk() {
  return request({
    url: baseUrl + '/init',
    method: 'get'
  })
}

/** 3. 心跳检测（一类接口） */
export function getHeart() {
  return request({
    url: baseUrl + '/heart',
    method: 'get'
  })
}

/** 4. 获取地址服务（一类接口） */
export function getUrls(keyType) {
  return request({
    url: baseUrl + '/urls',
    method: 'get',
    params: { keyType }
  })
}

/** 5. 批量获取所有地址 */
export function getAllUrls() {
  return request({
    url: baseUrl + '/urls/all',
    method: 'get'
  })
}

/** 6. 伪造 ticket 测试（二类接口，预期失败） */
export function fakeTicket(ticket) {
  return request({
    url: baseUrl + '/fakeTicket',
    method: 'get',
    params: { ticket }
  })
}

/** 7. 获取完整登录URL（不做302，返回URL字符串） */
export function getLoginUrl(keyType) {
  return request({
    url: baseUrl + '/loginUrl',
    method: 'get',
    params: { keyType }
  })
}
