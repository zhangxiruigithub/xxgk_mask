import request from '@/utils/request'

/**
 * 状态机统一调度入口
 * 适用于：形式审查通过/驳回、转办OA、上传答复书、关闭申请、撤销等所有状态变更操作
 *
 * @param {Object} data 请求参数
 * @param {String} data.eventCode 事件码（必填），对应 StatusEventEnum.code，如：
 *   - FORMAL_REVIEW_PASS   形式审查通过
 *   - FORMAL_REVIEW_REJECT 形式审查驳回
 *   - TRANSFER_OA          转办OA
 *   - UPLOAD_REPLY_DOC     上传答复书
 *   - CLOSE_APPLICATION    关闭申请
 *   - WITHDRAW_APPLICATION 撤回申请
 *   - 其他见 StatusEventEnum
 * @param {String} data.applyNo 申请单号（必填）
 * @param {String} [data.orderNo] 办理单号（仅针对单张办理单操作时填）
 * @param {String} [data.rejectReason] 驳回原因（FORMAL_REVIEW_REJECT 必填）
 * @param {String} [data.closeReason] 关闭原因（CLOSE_APPLICATION 必填）
 * @param {String} [data.remarkContent] 备注内容
 * @param {Object} [data.extraParams] 扩展参数（参见后端 StateDispatchRequest 注释）
 * @returns {Promise} 成功时 res.data 为最新的 XxgkApply 对象
 */
export function dispatchState(data) {
  return request({
    url: '/xxgk/state/dispatch',
    method: 'post',
    data: data
  })
}
