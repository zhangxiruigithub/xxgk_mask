package com.samr.xxgk.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 办件操作流水查询条件 DTO
 *
 * <p>仅承载接口入参，不映射数据库实体；由 XxgkBizOperController.list 接收查询参数。
 * 原为 XxgkBizOper 的静态内部类，20261110 迁移至 dto 包，避免 domain 类承担查询入参职责。</p>
 *
 * @author samr
 */
@Data
public class XxgkBizOperDto {

    /** 申请单号（模糊匹配，Mapper 用 LIKE %xx%） */
    private String applyNo;

    /** 办理单号（模糊匹配，Mapper 用 LIKE %xx%） */
    private String orderNo;

    /** 单号关键字：申请单号/办理单号合并查询框入参，APPLY_NO、ORDER_NO 任一模糊命中即返回（20261122 条件筛选合并） */
    private String applyNoOrOrderNo;

    /** 操作类型 */
    private String operType;

    /** 操作大类 */
    private String operCategory;

    /** 操作人ID */
    private String operUserId;

    /** 操作人姓名（模糊匹配） */
    private String operUserName;

    /** 操作时间范围-起 */
    private LocalDateTime beginOperAt;

    /** 操作时间范围-止 */
    private LocalDateTime endOperAt;

    /** 显示标记：1-显示 0-隐藏 */
    private Integer displayFlg;

    /** 文件状态 */
    private String fileStatus;
}
