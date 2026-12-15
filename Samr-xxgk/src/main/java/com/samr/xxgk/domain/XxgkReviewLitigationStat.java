package com.samr.xxgk.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.samr.common.annotation.Excel;
import com.samr.common.core.domain.BaseEntity;
import lombok.Data;

import java.util.Date;

/**
 * 复议诉讼统计表（法规司录入）
 * 
 * @author samr
 */
@Data
public class XxgkReviewLitigationStat extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;

    @Excel(name = "统计年度")
    private Integer statYear;

    @Excel(name = "周期类型")
    private String statPeriodType;

    @Excel(name = "周期编码")
    private String statPeriodCode;

    @Excel(name = "行政复议案件数量")
    private Integer reviewCount;

    @Excel(name = "行政诉讼案件数量")
    private Integer litigationCount;

    @Excel(name = "录入人UID")
    private String inputUserId;

    @Excel(name = "录入人姓名")
    private String inputUserName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "录入时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date inputAt;

    @Excel(name = "备注说明")
    private String remark;

    private Integer deletedFlg;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;
}
