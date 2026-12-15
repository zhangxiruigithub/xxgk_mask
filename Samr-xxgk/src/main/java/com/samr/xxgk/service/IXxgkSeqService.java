package com.samr.xxgk.service;

import com.samr.xxgk.domain.dto.SeqResult;

/**
 * 业务编号生成 Service接口
 *
 * 统一管理申请号、办理单号等带年份的流水号生成
 * 通过行锁保证并发安全，按年份自动重置
 *
 * @author samr
 */
public interface IXxgkSeqService
{
    public static final String USER_APPLY = "USER_APPLY";

    public static final String APPLY = "APPLY";

    public static final String ORDER = "ORDER";
    /**
     * 生成下一个业务编号
     *
     * @param seqType 业务类型：APPLY-申请号 ORDER-办理单号
     * @return 编号生成结果（含年份、流水号、完整编号）
     */
    public SeqResult nextSeq(String seqType);

    /**
     * 推进计数器至指定序号（只进不退）
     *
     * 场景：人工调整办理单 OA 文书序号后，将该年份计数器推高，
     * 保证后续 nextSeq 自动取号不会与人工指定/占用的序号撞号。
     *
     * 并发安全：MERGE 确保行存在 + FOR UPDATE 行锁后判断推进，
     * 与 nextSeq 同一行锁互斥，不会出现"推进的同时被并发取号"。
     *
     * @param seqType 业务类型：ORDER-办理单号
     * @param seqYear 年份
     * @param targetSeq 目标序号（小于当前值时不动作，即只进不退）
     */
    public void advanceTo(String seqType, Integer seqYear, int targetSeq);

    /**
     * 生成"用户年月编号"（姓名首字母缩写 + 年月 + 2位序号）
     *
     * 示例：userId=1001, displayName="王虹" → WH20260101
     *       同一用户同一月内序号递增（FOR UPDATE 行锁保证并发安全）
     *       跨月序号自动从 01 重新开始
     *
     * @param seqType  业务类型：USER_APPLY-用户申请号
     * @param userName   用户ID
     * @param displayName 用户姓名（用于取拼音首字母）
     * @return 编号生成结果（含年份、流水号、完整编号）
     */
    public SeqResult nextUserMonthSeq(String seqType, String userName, String displayName);
}
