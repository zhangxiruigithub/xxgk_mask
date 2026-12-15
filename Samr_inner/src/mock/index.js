// # Mock 入口文件

import './login'
import './modules/xxgkApply' // 引入即注册，没有数组展开，不会报错
import './modules/xxgkUser' // 引入即注册，没有数组展开，不会报错
import './modules/xxgkWorkbench' // 引入即注册，没有数组展开，不会报错
import './modules/user' // 引入即注册，没有数组展开，不会报错
import './modules/xxgkBizOper' // 操作日志 Mock
import './modules/xxgkAuditOper' // 审计操作日志 Mock
import './modules/xxgkAttach' // 附件管理 Mock
import './modules/xxgkStat' // 统计分析 Mock
import './modules/xxgkWorkCalendar' // 工作日历 Mock
import './modules/xxgkReviewLitigation' // 行政复议诉讼汇总 Mock
console.log('[Mock] 本地模拟接口已全部加载')
