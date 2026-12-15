package com.samr.xxgk.mapper;

import com.samr.xxgk.domain.XxgkSeqCounter;
import org.apache.ibatis.annotations.Param;

/**
 * 业务编号流水计数 Mapper接口
 *
 * @author samr
 */
public interface XxgkSeqCounterMapper
{
    /**
     * 确保计数器行存在（达梦 MERGE INTO 原子操作）
     * 消除并发初始化竞争：两个线程同时看到行不存在时不会同时 insert 报 UK 冲突
     *
     * @param seqType 业务类型
     * @param seqYear 年份
     */
    public void ensureCounterExists(@Param("seqType") String seqType, @Param("seqYear") Integer seqYear);

    /**
     * 行锁查询计数记录（保证并发安全）
     *
     * @param seqType 业务类型
     * @param seqYear 年份
     * @return 计数记录
     */
    public XxgkSeqCounter selectForUpdate(@Param("seqType") String seqType, @Param("seqYear") Integer seqYear);

    /**
     * 新增计数记录（新年份第一次生成编号时调用）
     *
     * @param seqType 业务类型
     * @param seqYear 年份
     * @param currentSeq 当前流水号
     * @return 结果
     */
    public int insertCounter(@Param("seqType") String seqType, @Param("seqYear") Integer seqYear, @Param("currentSeq") Integer currentSeq);

    /**
     * 更新当前流水号
     *
     * @param seqType 业务类型
     * @param seqYear 年份
     * @param currentSeq 新的流水号
     * @return 结果
     */
    public int updateSeq(@Param("seqType") String seqType, @Param("seqYear") Integer seqYear, @Param("currentSeq") Integer currentSeq);
}
