/**
 * ============================================================================
 * attach.js —— 内网附件管理 API
 * ============================================================================
 *
 * 内网比外网多了 CRUD 能力（因为内网有"附件管理"菜单和"办件详情"页面）
 *
 * 注意：
 *   download() 后端不带 @PreAuthorize（iframe/link.click 无法带 Token），
 *   走 checkAccessPermission 业务校验
 *   list/get/del 走 @PreAuthorize 标准权限体系（内网调这些接口时走 axios 能带 Token）
 * ============================================================================
 */
import request from '@/utils/request'

/**
 * 分页查询附件列表（内网"附件管理"菜单）
 * 后端：XxgkAttachController.list() → startPage() → attachService.selectAttachList()
 * 权限：@PreAuthorize("@ss.hasPermi('xxgk:attach:list')")
 *
 * @param {Object} query  查询条件（XxgkAttach 字段，后端自动映射 + MyBatis 动态 SQL）
 * @param {string} [query.applyNo]    按申请号过滤
 * @param {string} [query.orderNo]    按办理单号过滤
 * @param {string} [query.attachType] 按附件类型过滤
 * @returns {Promise<TableDataInfo>} { total: number, rows: XxgkAttach[] }
 */
export function listAttach(query) {
  return request({
    url: '/xxgk/attach/list',
    method: 'get',
    params: query
  })
}

/**
 * 查询附件详情
 * 权限：@PreAuthorize("@ss.hasPermi('xxgk:attach:query')")
 */
export function getAttach(id) {
  return request({
    url: '/xxgk/attach/' + id,
    method: 'get'
  })
}

/**
 * 删除附件（批量，ids 逗号分隔）
 * ⚠️ 用 POST 替代 DELETE —— 兼容 Nginx/AAS9 对 DELETE 方法的限制
 * 后端：XxgkAttachController.remove() → deleteAttachByIds()（内部软删除 DELETED_FLG=1）
 * 权限：@PreAuthorize("@ss.hasPermi('xxgk:attach:remove')")
 */
export function delAttach(ids) {
  return request({
    url: '/xxgk/attach/' + ids,
    method: 'post'
  })
}

/**
 * 下载附件
 * 与外网 downloadAttach() 同一个后端接口（XxgkAttachController.downloadFile），
 * 但后端权限放开（用 checkAccessPermission 替代 @PreAuthorize），
 * 因为内网下载场景（办件详情里 link.click）也无法带 Token
 */
export function downloadAttach(id) {
  return request({
    url: '/xxgk/attach/download/' + id,
    method: 'get',
    responseType: 'blob'
  })
}
