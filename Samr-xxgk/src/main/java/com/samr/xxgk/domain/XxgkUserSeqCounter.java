package com.samr.xxgk.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

/**
 * 按用户+年月计数的业务编号流水对象 xxgk_user_month_seq
 *
 * 用于生成用户自定义编码：姓名首字母缩写 + 年月 + 2位序号
 * 示例：王虹 2026年1月第3条 → WH20260103
 *
 * @author samr
 */
@Data
public class XxgkUserSeqCounter
{
    private static final long serialVersionUID = 1L;

    /** 业务类型：USER_APPLY-用户申请号 */
    private String seqType;

    /** 用户ID */
    private String userName;

    /** 年份 */
    private Integer seqYear;

    /** 月份 1-12 */
    private Integer seqMonth;

    /** 当前已用流水号（自增，2位序号） */
    private Integer currentSeq;

    /** 最后更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
