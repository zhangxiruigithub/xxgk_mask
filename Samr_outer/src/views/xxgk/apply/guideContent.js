/**
 * 政府信息公开申请须知 正文（前端静态承载）
 *
 * 维护约定：
 * 1. 正文随前端打包发布，修改文案需走一次前端发版；不读写 sys_config，不依赖后端接口。
 * 2. 正文审批通过后：按段落顺序把文字补入 sections，并把 pendingApproval 改为 false；
 *    页面逐段以纯文本渲染（不使用 v-html），不解析 HTML，避免匿名页面引入 XSS 风险。
 * 3. 正文未审批期间，页面展示 placeholder + pendingText 占位提示。
 *
 * TODO: 正文内容待甲方审批后填充
 */
export default {
  // 页面标题
  title: '政府信息公开申请须知',
  // 正文是否仍在审批中：true 展示占位提示，false 渲染 sections
  pendingApproval: true,
  // 占位提示主文案（审批中展示）
  placeholder: '此处显示《申请须知》',
  // 占位提示副文案（审批中展示）
  pendingText: '内容正在审批中，稍后更新',
  // 正文段落：纯文本，一行一段，按顺序渲染
  sections: []
}
