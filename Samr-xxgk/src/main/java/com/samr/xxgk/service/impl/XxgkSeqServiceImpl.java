package com.samr.xxgk.service.impl;

import java.util.Calendar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.samr.xxgk.domain.XxgkSeqCounter;
import com.samr.xxgk.domain.XxgkUserSeqCounter;
import com.samr.xxgk.domain.dto.SeqResult;
import com.samr.xxgk.mapper.XxgkSeqCounterMapper;
import com.samr.xxgk.mapper.XxgkUserSeqCounterMapper;
import com.samr.xxgk.service.IXxgkSeqService;
import com.samr.xxgk.utils.PinyinUtil;

/**
 * 业务编号生成 Service实现
 *
 * 使用独立计数表 + 行锁（FOR UPDATE）保证并发安全
 * 每年第一笔申请会自动初始化新年份计数记录，无需手动重置
 *
 * 编号格式：
 *   APPLY  -> YSQGK-{年}-{4位流水}  如 XXGK-2026-0001
 *   ORDER  -> BL-{年}-{4位流水}    如 BL-2026-0001
 *
 * @author samr
 */
@Service
public class XxgkSeqServiceImpl implements IXxgkSeqService
{
    private static final Logger log = LoggerFactory.getLogger(XxgkSeqServiceImpl.class);

    /** 业务类型：申请号 */
    private static final String SEQ_TYPE_APPLY = "APPLY";

    /** 业务类型：办理单号 */
    private static final String SEQ_TYPE_ORDER = "ORDER";

    /** 申请号前缀 */
    private static final String PREFIX_APPLY = "YSQGK";

    /** 办理单号前缀 */
    private static final String PREFIX_ORDER = "BL";

    @Autowired
    private XxgkSeqCounterMapper seqCounterMapper;

    /** ★ 用户年月流水计数器 Mapper */
    @Autowired
    private XxgkUserSeqCounterMapper userSeqMapper;

    /**
     * 生成下一个业务编号（线程安全）
     *
     * @param seqType 业务类型：APPLY-申请号 ORDER-办理单号
     * @return 编号生成结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SeqResult nextSeq(String seqType)
    {
        int year = Calendar.getInstance().get(Calendar.YEAR);

        // ★ MERGE INTO 原子确保计数器行存在（达梦原生支持）
        // 原来"先 select（null）再 insert"的两步操作在并发下会 UK 冲突，
        // 因为 FOR UPDATE 锁不住不存在的行，两个线程同时看到 null 同时 insert
        // 现在 MERGE INTO 让数据库保证：行不存在→原子插入，行已存在→只占锁
        seqCounterMapper.ensureCounterExists(seqType, year);

        // 1. 行锁查询当前流水号（MERGE 后行一定存在，FOR UPDATE 一定能锁住）
        XxgkSeqCounter counter = seqCounterMapper.selectForUpdate(seqType, year);
        // 防御性保留：MERGE 已保证不为 null，这里为逻辑完整性兜底
        if (counter == null)
        {
            seqCounterMapper.insertCounter(seqType, year, 0);
            counter = seqCounterMapper.selectForUpdate(seqType, year);
            log.info("初始化计数记录：seqType={}, year={}", seqType, year);
        }

        // 2. 流水号+1
        int nextSeq = counter.getCurrentSeq() + 1;
        seqCounterMapper.updateSeq(seqType, year, nextSeq);

        // 3. 拼装完整编号（按业务类型选择前缀）
        String prefix = SEQ_TYPE_APPLY.equals(seqType) ? PREFIX_APPLY : PREFIX_ORDER;
        String fullNo = String.format("%s-%d-%04d", prefix, year, nextSeq);

        log.info("生成业务编号：seqType={}, year={}, seq={}, fullNo={}", seqType, year, nextSeq, fullNo);

        return new SeqResult(year, nextSeq, fullNo);
    }

    /**
     * 推进计数器至指定序号（只进不退）
     *
     * 人工调整办理单文书序号后调用：将目标年份计数器推高到不低于 targetSeq，
     * 保证后续 nextSeq 自动取号不会与人工指定的序号撞号。
     * 小于当前值的 targetSeq 不动作（序号只进不退，不回填利用历史空号）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void advanceTo(String seqType, Integer seqYear, int targetSeq)
    {
        // MERGE 确保计数行存在（该年份从未取过号时 lazy 初始化），随后 FOR UPDATE 锁行
        seqCounterMapper.ensureCounterExists(seqType, seqYear);
        XxgkSeqCounter counter = seqCounterMapper.selectForUpdate(seqType, seqYear);

        int current = counter != null ? counter.getCurrentSeq() : 0;
        if (targetSeq > current)
        {
            seqCounterMapper.updateSeq(seqType, seqYear, targetSeq);
            log.info("计数器推进：seqType={}, year={}, {}→{}", seqType, seqYear, current, targetSeq);
        }
        else
        {
            log.info("计数器无需推进：seqType={}, year={}, 当前={}, 目标={}", seqType, seqYear, current, targetSeq);
        }
    }

    /**
     * 生成"用户年月编号"（姓名首字母缩写 + 年月 + 2位序号）
     *
     * 示例：userId=1001, displayName="王虹" → WH20260101
     *       同一用户同一月内序号递增（FOR UPDATE 行锁保证并发安全）
     *       跨月序号自动从 01 重新开始
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SeqResult nextUserMonthSeq(String seqType, String userName, String displayName)
    {
        // 1. 取当前年月
        Calendar cal = Calendar.getInstance();
        int year  = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1; // Calendar.MONTH 是 0-based

        // 2. 首字母缩写（兜底 XX）
        String initials = PinyinUtil.getInitials(displayName);

        // 3. 行锁查计数记录，不存在则初始化
        XxgkUserSeqCounter counter = userSeqMapper.selectForUpdate(seqType, userName, year, month);
        if (counter == null)
        {
            userSeqMapper.insertCounter(seqType, userName, year, month, 0);
            counter = userSeqMapper.selectForUpdate(seqType, userName, year, month);
            log.info("初始化用户年月计数：seqType={}, userId={}, year={}, month={}", seqType, userName, year, month);
        }

        // 4. 流水号+1
        int nextSeq = counter.getCurrentSeq() + 1;
        userSeqMapper.updateSeq(seqType, userName, year, month, nextSeq);

        // 5. 拼装完整编号：WH20260101（首字母+年+月+2位序号）
        String fullNo = String.format("%s%d%02d%02d", initials, year, month, nextSeq);

        log.info("生成用户年月编号：seqType={}, userName={}, displayName={}, fullNo={}", seqType, userName, displayName, fullNo);

        // SeqResult 的 year/seq 字段仍然返回年/流水号，fullNo 是最终编号
        return new SeqResult(year, nextSeq, fullNo);
    }
}

