package com.samr.xxgk.service.impl;

import com.samr.common.utils.DateUtils;
import com.samr.xxgk.domain.XxgkReviewLitigationStat;
import com.samr.xxgk.mapper.XxgkReviewLitigationStatMapper;
import com.samr.xxgk.service.IXxgkReviewLitigationStatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 复议诉讼统计表 Service业务层处理
 *
 * @author samr
 */
@Service
public class XxgkReviewLitigationStatServiceImpl implements IXxgkReviewLitigationStatService {

    @Autowired
    private XxgkReviewLitigationStatMapper xxgkReviewLitigationStatMapper;

    @Override
    public XxgkReviewLitigationStat selectXxgkReviewLitigationStatById(Long id) {
        return xxgkReviewLitigationStatMapper.selectXxgkReviewLitigationStatById(id);
    }

    @Override
    public XxgkReviewLitigationStat selectXxgkReviewLitigationStatByPeriodCode(String statPeriodCode) {
        return xxgkReviewLitigationStatMapper.selectXxgkReviewLitigationStatByPeriodCode(statPeriodCode);
    }

    @Override
    public List<XxgkReviewLitigationStat> selectXxgkReviewLitigationStatList(XxgkReviewLitigationStat xxgkReviewLitigationStat) {
        return xxgkReviewLitigationStatMapper.selectXxgkReviewLitigationStatList(xxgkReviewLitigationStat);
    }

    @Override
    public int insertXxgkReviewLitigationStat(XxgkReviewLitigationStat xxgkReviewLitigationStat) {
        xxgkReviewLitigationStat.setCreateTime(DateUtils.getNowDate());
        if (xxgkReviewLitigationStat.getInputAt() == null) {
            xxgkReviewLitigationStat.setInputAt(DateUtils.getNowDate());
        }
        if (xxgkReviewLitigationStat.getDeletedFlg() == null) {
            xxgkReviewLitigationStat.setDeletedFlg(0);
        }
        if (xxgkReviewLitigationStat.getReviewCount() == null) {
            xxgkReviewLitigationStat.setReviewCount(0);
        }
        if (xxgkReviewLitigationStat.getLitigationCount() == null) {
            xxgkReviewLitigationStat.setLitigationCount(0);
        }
        return xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(xxgkReviewLitigationStat);
    }

    @Override
    public int updateXxgkReviewLitigationStat(XxgkReviewLitigationStat xxgkReviewLitigationStat) {
        xxgkReviewLitigationStat.setUpdateTime(DateUtils.getNowDate());
        return xxgkReviewLitigationStatMapper.updateXxgkReviewLitigationStat(xxgkReviewLitigationStat);
    }

    @Override
    public int deleteXxgkReviewLitigationStatByIds(Long[] ids, String updateBy) {
        return xxgkReviewLitigationStatMapper.deleteXxgkReviewLitigationStatByIds(ids, updateBy);
    }

    @Override
    public int deleteXxgkReviewLitigationStatById(Long id, String updateBy) {
        return xxgkReviewLitigationStatMapper.deleteXxgkReviewLitigationStatById(id, updateBy);
    }

    @Override
    public boolean checkStatPeriodCodeUnique(String statPeriodCode) {
        int count = xxgkReviewLitigationStatMapper.checkStatPeriodCodeUnique(statPeriodCode);
        return count == 0;
    }
}
