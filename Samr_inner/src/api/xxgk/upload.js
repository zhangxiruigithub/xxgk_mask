/**
 * ============================================================================
 * upload.js —— 内网文件上传相关 API
 * ============================================================================
 *
 * 【2026-10-05 架构重构后】：
 *   本文件内的 batchSaveAttach() 已废弃删除。
 *
 * 当前正确链路：
 *   1. XxgkFileUpload 组件 temp-mode 调 POST /xxgk/upload/temp
 *      → 后端 uploadTemp() → insertTemp() 直接写 XXGK_ATTACH(APPLY_NO=null)
 *      → 返回真实 attachId
 *   2. 前端提交业务状态时（如 OA 文书上传调状态机 dispatch）
 *      → extraParams 带 validAttachIds + deletedAttachIds
 *      → 状态机 Rule.processOaAttachments() 自动转正 + 软删
 *
 *   新建申请场景（add.vue）：组件传 temp-mode，走上述 temp+状态机转正流程
 *   补正材料场景（外网 detail.vue）：同上，状态机 Rule 内部处理
 *   编辑已有申请（edit.vue）：组件不传 temp-mode + 传 apply-no，走 uploadFile() 直接落库
 *
 * 详见中间文档第十一章 + AbstractStateRule.processOaAttachments()。
 * ============================================================================
 */
