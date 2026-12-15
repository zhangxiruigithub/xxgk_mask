package com.samr.xxgk.domain;

import com.samr.common.annotation.Excel;
import com.samr.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class XxgkBizOper extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Long id;

    @Excel(name = "申请单号")
    private String applyNo;

    @Excel(name = "办理单号")
    private String orderNo;

    @Excel(name = "操作类型")
    private String operType;

    @Excel(name = "操作大类")
    private String operCategory;

    @Excel(name = "操作前状态")
    private String beforeStatus;

    @Excel(name = "操作后状态")
    private String afterStatus;

    @Excel(name = "操作时间")
    private LocalDateTime operAt;

    @Excel(name = "操作人ID")
    private String operUserId;

    @Excel(name = "操作人姓名")
    private String operUserName;

    @Excel(name = "备注")
    private String remark;

    @Excel(name = "是否需上传文件")
    private Integer fileRequired;

    @Excel(name = "文件状态")
    private String fileStatus;

    @Excel(name = "显示标记")
    private Integer displayFlg;

    private String bizColumn1;

    private String bizColumn2;

    private String bizColumn3;

    private Integer deletedFlg;

    private LocalDateTime deletedAt;
}