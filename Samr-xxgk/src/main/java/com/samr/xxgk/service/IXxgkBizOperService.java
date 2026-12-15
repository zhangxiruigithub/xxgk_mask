package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkBizOper;
import com.samr.xxgk.dto.XxgkBizOperDto;

import java.util.List;

public interface IXxgkBizOperService {

    XxgkBizOper selectById(Long id);

    List<XxgkBizOper> selectList(XxgkBizOperDto query);

    Long insert(XxgkBizOper entity);

    int update(XxgkBizOper entity);

    int deleteById(Long id, String updateBy);

    int deleteByIds(Long[] ids, String updateBy);

    List<XxgkBizOper> selectByApplyNo(String applyNo);

    List<XxgkBizOper> selectByOrderNo(String orderNo);
}