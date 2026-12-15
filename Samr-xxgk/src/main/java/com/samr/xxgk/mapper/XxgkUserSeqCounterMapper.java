package com.samr.xxgk.mapper;

import com.samr.xxgk.domain.XxgkUserSeqCounter;
import org.apache.ibatis.annotations.Param;

/**
 * 按用户+年月计数的业务编号流水 Mapper接口
 *
 * @author samr
 */
public interface XxgkUserSeqCounterMapper
{
    /**
     * 行锁查询计数记录（保证并发安全）
     */
    XxgkUserSeqCounter selectForUpdate(
        @Param("seqType")  String seqType,
        @Param("userName")   String   userName,
        @Param("seqYear")  Integer seqYear,
        @Param("seqMonth") Integer seqMonth
    );

    /**
     * 新增计数记录（新用户/新月第一次生成编号时调用）
     */
    int insertCounter(
        @Param("seqType")  String  seqType,
        @Param("userName")   String    userName,
        @Param("seqYear")  Integer seqYear,
        @Param("seqMonth") Integer seqMonth,
        @Param("currentSeq") Integer currentSeq
    );

    /**
     * 更新当前流水号
     */
    int updateSeq(
        @Param("seqType")  String  seqType,
        @Param("userName")   String  userName,
        @Param("seqYear")  Integer seqYear,
        @Param("seqMonth") Integer seqMonth,
        @Param("currentSeq") Integer currentSeq
    );
}
