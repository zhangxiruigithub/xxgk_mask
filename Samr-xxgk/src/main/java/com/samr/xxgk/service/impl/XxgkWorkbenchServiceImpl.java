package com.samr.xxgk.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.samr.common.utils.StringUtils;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.domain.vo.XxgkApplyWorkbenchVO;
import com.samr.xxgk.service.IXxgkApplyService;
import com.samr.xxgk.service.IXxgkAttachService;
import com.samr.xxgk.service.IXxgkBizOperService;
import com.samr.xxgk.service.IXxgkProcOrderService;
import com.samr.xxgk.service.IXxgkWorkbenchService;
import com.samr.xxgk.utils.SensitiveCryptoHelper;

/**
 * 工作台 Service业务层处理
 * 工作台为复合视图，复用已有申请受理单、办理单、附件Service，不新增Mapper
 *
 * @author samr
 */
@Service
public class XxgkWorkbenchServiceImpl implements IXxgkWorkbenchService
{
    @Autowired
    private IXxgkApplyService xxgkApplyService;

    @Autowired
    private IXxgkProcOrderService xxgkProcOrderService;

    @Autowired
    private IXxgkAttachService xxgkAttachService;

    @Autowired
    private IXxgkBizOperService xxgkBizOperService;

    /**
     * 查询工作台列表（查视图 V_XXGK_WORKBENCH）
     * 返回 XxgkApplyWorkbenchVO 含 innerStatus/remainDays/按钮位 等派生子段
     *
     * @param xxgkApply 查询条件（innerStatus/applyNo/applicantName/isExpired/aboutExpire/remainDays/时间范围）
     * @return 台账行
     */
    @Override
    public List<XxgkApplyWorkbenchVO> selectWorkbenchList(XxgkApplyWorkbenchVO xxgkApply)
    {
        return xxgkApplyService.selectWorkbenchList(xxgkApply);
    }

    /**
     * 工作台统计：全量未办结申请的多维度分组计数
     * 聚合 Mapper 返回的 List<Map<STAT_KEY, CNT>> 为 statCounts Map
     */
    @Override
    public Map<String, Integer> selectStatCounts(XxgkApplyWorkbenchVO query)
    {
        // 初始化为全 0，保证前端 stat-card 不会因为 key 缺失显示 NaN
        Map<String, Integer> statCounts = new HashMap<String, Integer>();
        statCounts.put("INPUT", 0);
        statCounts.put("SUBMITTED", 0);
        statCounts.put("PROCESSING", 0);   // 办理中（INNER_STATUS）
        statCounts.put("TRANSFERRED", 0);
        statCounts.put("ABOUT_EXPIRE", 0);
        statCounts.put("EXPIRED", 0);
        statCounts.put("SUPPLEMENT", 0);
        statCounts.put("CONSULTING", 0);
        statCounts.put("9", 0);              // 紧急
        statCounts.put("1", 0);              // 普通

        List<Map<String, Object>> rows = xxgkApplyService.selectWorkbenchStatCounts(query);
        if (rows != null)
        {
            for (Map<String, Object> row : rows)
            {
                Object keyObj = row.get("STAT_KEY");
                Object cntObj = row.get("CNT");
                if (keyObj != null && cntObj != null)
                {
                    String key = keyObj.toString();
                    Integer cnt = ((Number) cntObj).intValue();
                    statCounts.put(key, cnt);
                }
            }
        }
        return statCounts;
    }

    /**
     * 查询工作台详细（含申请人信息、关联办理单信息、附件列表）
     *
     * @param id 申请受理单主键
     * @return Map包含：apply(申请受理单)、procOrders(办理单列表)、attachs(附件列表)
     */
    @Override
    public Map<String, Object> selectWorkbenchById(Long id)
    {
        Map<String, Object> result = new HashMap<String, Object>();
        // 一次查询：真实表 LEFT JOIN 视图，拿完整字段 + canXxx/innerStatus/remainDays 等派生列
        XxgkApplyWorkbenchVO apply = xxgkApplyService.selectWorkbenchById(id);
        // 内网工作台详情：_SM 密文解密回填明文属性，前端展示字段名不变
        SensitiveCryptoHelper.decryptApply(apply);
        result.put("apply", apply);
        // 查询关联办理单列表
        XxgkProcOrder procOrderQuery = new XxgkProcOrder();
        if (apply != null && apply.getApplyNo() != null)
        {
            procOrderQuery.setApplyNo(apply.getApplyNo());
        }
        List<XxgkProcOrder> procOrders = xxgkProcOrderService.selectXxgkProcOrderList(procOrderQuery);
        // 为每个办理单填充OA文书附件和操作日志
        for (XxgkProcOrder procOrder : procOrders)
        {
            String orderNo = procOrder.getOrderNo();
            if (StringUtils.isNotEmpty(orderNo))
            {
                // 查询办理单关联的附件（OA文书）
                XxgkAttach query = new XxgkAttach();
                query.setOrderNo(orderNo);
                procOrder.setOaDocs(xxgkAttachService.selectAttachList(query));
                // 查询办理单关联的操作日志（按操作时间倒序）
                procOrder.setOpLogs(xxgkBizOperService.selectByOrderNo(orderNo));
            }
        }
        result.put("procOrders", procOrders);
        // 查询附件列表
        List<XxgkAttach> attachs = null;
        if (apply != null && apply.getApplyNo() != null)
        {
            XxgkAttach query = new XxgkAttach();
            query.setApplyNo(apply.getApplyNo());
            attachs = xxgkAttachService.selectAttachList(query);
        }
        result.put("attachs", attachs);
        return result;
    }

    /**
     * 修改工作台（仅备注、答复方式等补充字段）
     *
     * @param xxgkApply 申请受理单
     * @return 结果
     */
    @Override
    public int updateWorkbench(XxgkApply xxgkApply)
    {
        return xxgkApplyService.updateXxgkApply(xxgkApply);
    }
}
