/**
 * ============================================================================
 * attach.js —— 外网附件相关 API
 * ============================================================================
 * 外网用户只需要"下载 + 预览"两个接口（申请详情页里的附件列表），
 * 不需要 CRUD（CRUD 是内网管理端的职责，由 Samr_inner 的 attach.js 提供）
 *
 * 注意：
 *   这两个接口（/preview/{id} 和 /download/{id}）后端**不带 @PreAuthorize**，
 *   改用 Service 层 checkAccessPermission 做业务校验：
 *     - 外网用户只能访问自己申请单的附件
 *     - 征询文书（CONSULT_DOC）不对外公开
 *   前端调这两个接口必须带 Token（axios 拦截器自动加 Authorization header）
 *   但 iframe/window.open 直接访问 URL 时无法带 Token —— 所以外网组件里
 *   预览用 request(responseType=blob) 拿 blob 再 window.open(blobUrl)，
 *   不直接把 URL 塞给 iframe
 * ============================================================================
 */
import request from '@/utils/request'

/**
 * 下载附件（attachment 方式，浏览器弹"另存为"）
 *
 * 后端：XxgkAttachController.downloadFile()
 * 物理文件获取：XxgkAttachServiceImpl.writeFileToResponse(false)
 * 下载完成后自动 XXGK_ATTACH.download_count +1
 *
 * @param {number} id 附件主键（XXGK_ATTACH.ID）
 * @returns {Promise<Blob>} 文件二进制流
 */
export function downloadAttach(id) {
  return request({
    url: '/xxgk/attach/download/' + id,
    method: 'get',
    responseType: 'blob'   // ⭐ 关键：告诉 axios 不要 parse JSON，原样返回二进制
  })
}

/**
 * 预览附件（inline 方式，浏览器内嵌显示）
 *
 * 后端：XxgkAttachController.previewFile()
 * 物理文件获取：XxgkAttachServiceImpl.writeFileToResponse(true)
 * 不更新 download_count（那是下载的语义）
 *
 * 使用场景：外网 XxgkFileUpload.handlePreview() 里，
 *   有 attachId 的非 Office 文件走此接口拿 blob，再 window.open(blobUrl)
 *   图片和 PDF 浏览器原生支持 inline 渲染；其他类型可能弹乱码/提示不支持
 *
 * @param {number} id 附件主键
 * @returns {Promise<Blob>} 文件二进制流
 */
export function previewAttach(id) {
  return request({
    url: '/xxgk/attach/preview/' + id,
    method: 'get',
    responseType: 'blob'
  })
}
