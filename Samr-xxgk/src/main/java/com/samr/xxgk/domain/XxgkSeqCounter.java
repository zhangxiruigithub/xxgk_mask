package com.samr.xxgk.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

/**
 * 业务编号流水计数对象 xxgk_seq_counter
 *
 * 用于统一管理申请号、办理单号等带年份的流水号
 * 通过 SEQ_TYPE 区分业务类型，按年份自动重置
 *
 * @author samr
 */
@Data
public class XxgkSeqCounter
{
    private static final long serialVersionUID = 1L;

    /** 业务类型：APPLY-申请号 ORDER-办理单号 */
    private String seqType;

    /** 年份 */
    private Integer seqYear;

    /** 当前已用流水号 */
    private Integer currentSeq;

    /** 最后更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
