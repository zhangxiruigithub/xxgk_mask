package com.samr.web.controller.xxgk;

import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.BaseEntity;
import com.samr.common.utils.SecurityUtils;
import com.samr.common.utils.ip.IpUtils;

/**
 * XXGK 模块 Controller 基类（HTTP 入口层专属）
 *
 * 职责：封装 XXGK 业务特有的"操作人身份"判断三件套 + 常用便捷方法
 *   统一收敛 SecurityUtils 调用，避免每个 Controller 重复写
 *   "前缀判断 → 角色 → 姓名"的逻辑，保证口径一致
 *
 * 本类自包含：角色判断规则直接写在本类中，不依赖 Samr-xxgk 模块的工具类。
 *   Samr-xxgk Service 层完全不碰 SecurityUtils，Controller 层作为 HTTP 入口是唯一合法的 SecurityUtils 消费方。
 *
 * 设计约束：
 *   1. 只放 protected helper 方法，不放 @RequestMapping/@PostMapping 等请求映射
 *      （避免 Spring 把父类方法也注册成路由）
 *   2. 只在本类（Samr-admin Controller 层）碰 SecurityUtils，Samr-xxgk Service 层完全不碰
 *      （Service 层通过 Controller 传的 params / DTO 字段拿 operator 信息）
 *   3. 不写 @Autowired 字段，全部静态方法调用，无初始化依赖
 *
 * 继承链：
 *   BaseController（Samr-common，系统框架 原生）
 *       ↑
 *   XxgkBaseController（本类，xxgk 专属）
 *       ↑
 *   XxgkApplyController / XxgkStateController / ...
 *
 * @author samr
 */
public abstract class XxgkBaseController extends BaseController
{
    /** operatorRole 取值常量（替代散落的魔法字符串） */
    public static final String ROLE_APPLICANT   = "APPLICANT";   // 外网申请用户
    public static final String ROLE_XXGK_ADMIN  = "XXGKADMIN";  // 内网 OA 办件员
    public static final String ROLE_ADMIN       = "ADMIN";       // 兜底（平台内置账号等）
    /**
     * operatorId：当前登录人的 username
     * 本系统约定 sso_* = 申请用户，oa_* = OA 办件员，其他 = 平台账号
     *
     * @return 带前缀自解释的 username；当前端未登录（匿名）时返回 "ANONYMOUS"
     */
    protected String getOperatorId()
    {
        String u = SecurityUtils.getUsername();
        return u != null ? u : SecurityUtils.ANONYMOUS;
    }

    /**
     * operatorRole：当前登录人的业务角色
     *   - sso_* → "APPLICANT"（申请用户）
     *   - oa_*  → "XXGKADMIN"（OA 办件员）
     *   - 其他  → "ADMIN"（平台账号等兜底）
     *
     * @return 三选一，永不为 null
     */
    protected String getXxgkRole()
    {
        String username = SecurityUtils.getUsername();
        if (username == null)
        {
            return ROLE_ADMIN;
        }
        if (username.startsWith("sso_"))
        {
            return ROLE_APPLICANT;
        }
        if (username.startsWith("oa_"))
        {
            return ROLE_XXGK_ADMIN;
        }
        return ROLE_ADMIN;
    }

    /**
     * operatorName：展示用操作人姓名
     *   - 申请用户（sso_*）→ "申请人本人"（隐私保护，不外露真实姓名）
     *   - 其他              → SecurityUtils.getNickNameSafe()（OA 办件员/平台账号显示 nickName）
     *
     * @return 永不为 null
     */
    protected String getOperatorName()
    {
        return ROLE_APPLICANT.equals(getXxgkRole())
            ? "申请人本人"
            : SecurityUtils.getNickNameSafe();
    }


    protected String getOperatorIp()
    {
        return IpUtils.getIpAddr();
    }

    /**
     * 往 DTO 的 params Map 里塞 operatorName
     * 用于 insert/update 场景：Controller 组装好真实姓名 → params 透传给 Service → Service 写入状态机
     *
     * 为什么要这个方法：
     *   triggerSubmit / uploadSuppMaterial 的 operatorName 来自 params["operatorName"]，
     *   每个 Controller 调用点都写一遍 dto.getParams().put("operatorName", ...) 很烦，
     *   收在父类里一行搞定。
     *
     * @param dto 继承 BaseEntity 的 DTO/Entity
     */
    protected void fillOperatorParams(BaseEntity dto)
    {
        if (dto != null)
        {
            dto.getParams().put("operatorId", getOperatorId());
            dto.getParams().put("operatorName", getOperatorName());
            dto.getParams().put("operatorRole", getXxgkRole());
            dto.getParams().put("operatorIp", getOperatorIp());
        }
    }
}
