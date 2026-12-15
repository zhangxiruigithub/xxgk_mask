package com.samr.xxgk.service.impl;

import com.samr.common.utils.DateUtils;
import com.samr.xxgk.domain.XxgkBizOper;
import com.samr.xxgk.dto.XxgkBizOperDto;
import com.samr.xxgk.mapper.XxgkBizOperMapper;
import com.samr.xxgk.service.IXxgkBizOperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class XxgkBizOperServiceImpl implements IXxgkBizOperService {

    @Autowired
    private XxgkBizOperMapper bizOperMapper;

    @Override
    public XxgkBizOper selectById(Long id) {
        XxgkBizOper entity = bizOperMapper.selectById(id);
        return entity;
    }

    @Override
    public List<XxgkBizOper> selectList(XxgkBizOperDto query) {
        return bizOperMapper.selectList(query);
    }

    @Override
    public Long insert(XxgkBizOper entity) {
        entity.setCreateTime(DateUtils.getNowDate());
        entity.setUpdateTime(DateUtils.getNowDate());
        if (entity.getOperAt() == null) {
            entity.setOperAt(LocalDateTime.now());
        }
        if (entity.getFileRequired() == null) {
            entity.setFileRequired(0);
        }
        if (entity.getFileStatus() == null) {
            entity.setFileStatus("NOT_REQUIRED");
        }
        if (entity.getDisplayFlg() == null) {
            entity.setDisplayFlg(1);
        }
        if (entity.getDeletedFlg() == null) {
            entity.setDeletedFlg(0);
        }
        bizOperMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public int update(XxgkBizOper entity) {
        entity.setUpdateTime(DateUtils.getNowDate());
        return bizOperMapper.update(entity);
    }

    @Override
    public int deleteById(Long id, String updateBy) {
        return bizOperMapper.deleteById(id, updateBy);
    }

    @Override
    public int deleteByIds(Long[] ids, String updateBy) {
        return bizOperMapper.deleteByIds(ids, updateBy);
    }

    @Override
    public List<XxgkBizOper> selectByApplyNo(String applyNo) {
        List<XxgkBizOper> list = bizOperMapper.selectByApplyNo(applyNo);
        return list;
    }

    @Override
    public List<XxgkBizOper> selectByOrderNo(String orderNo) {
        List<XxgkBizOper> list = bizOperMapper.selectByOrderNo(orderNo);
        return list;
    }
}