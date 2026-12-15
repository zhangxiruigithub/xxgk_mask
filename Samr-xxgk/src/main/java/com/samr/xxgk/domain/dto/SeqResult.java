package com.samr.xxgk.domain.dto;

import lombok.Data;

/**
 * 编号生成结果
 *
 * 包含年份、流水号、完整编号字符串
 *
 * @author samr
 */
@Data
public class SeqResult
{
    /** 年份 */
    private Integer year;

    /** 流水号 */
    private Integer seq;

    /** 完整编号，如 XXGK-2026-0001 */
    private String fullNo;

    public SeqResult(Integer year, Integer seq, String fullNo)
    {
        this.year = year;
        this.seq = seq;
        this.fullNo = fullNo;
    }
}
