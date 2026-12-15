package com.samr.xxgk.mapper;

import com.samr.xxgk.domain.XxgkBizOper;
import com.samr.xxgk.dto.XxgkBizOperDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface XxgkBizOperMapper {

    XxgkBizOper selectById(Long id);

    List<XxgkBizOper> selectList(XxgkBizOperDto query);

    int insert(XxgkBizOper entity);

    int update(XxgkBizOper entity);

    int deleteById(@Param("id") Long id, @Param("updateBy") String updateBy);

    int deleteByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    List<XxgkBizOper> selectByApplyNo(String applyNo);

    List<XxgkBizOper> selectByOrderNo(String orderNo);

    /**
     * 根据ID查询操作日志（包含已逻辑删除的记录）
     * 用于逻辑删除断言验证
     *
     * @param id 主键
     * @return 操作日志
     */
    XxgkBizOper selectByIdIncludeDeleted(Long id);

    /**
     * 人工调整文书序号时，把该申请单下旧办理单号的业务流水跟随刷成新号
     *
     * BIZ_OPER 为业务视角流水（面向办件人展示现行号），改号后跟随变更；
     * 历史追溯走 AUDIT_OPER.PROC_ORDER_ID，本表不承担跨改号审计职责。
     *
     * @param applyNo    申请单号（限定范围，防止跨申请单误刷同号单据）
     * @param oldOrderNo 旧办理单号（BL-年-4位）
     * @param newOrderNo 新办理单号
     * @return 更新行数
     */
    int updateOrderNoByApplyAndOld(@Param("applyNo") String applyNo,
                                   @Param("oldOrderNo") String oldOrderNo,
                                   @Param("newOrderNo") String newOrderNo);
}