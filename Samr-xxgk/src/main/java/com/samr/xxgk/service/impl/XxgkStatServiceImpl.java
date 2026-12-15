package com.samr.xxgk.service.impl;

import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.samr.xxgk.dto.stat.StatMonthlyTrendResult;
import com.samr.xxgk.dto.stat.StatMonthlyUsageResult;
import com.samr.xxgk.dto.stat.StatPieResult;
import com.samr.xxgk.dto.stat.StatSubjectResult;
import com.samr.xxgk.mapper.XxgkStatMapper;
import com.samr.xxgk.service.IXxgkStatService;

/**
 * 统计报表 Service业务层处理
 *
 * @author samr
 */
@Service
public class XxgkStatServiceImpl implements IXxgkStatService
{
    @Autowired
    private XxgkStatMapper xxgkStatMapper;

    /* ====================== 饼图 ====================== */

    @Override
    public StatPieResult statApplicantType(Integer statYear, Integer statMonth) {
        List<Map<String, Object>> raw = xxgkStatMapper.statApplicantType(statYear, statMonth);
        return buildPieResult(raw);
    }

    @Override
    public StatPieResult statAnswerStatus(Integer statYear, Integer statMonth) {
        List<Map<String, Object>> raw = xxgkStatMapper.statAnswerStatus(statYear, statMonth);
        return buildPieResult(raw);
    }

    /** 从 List<Map{NAME/STATUS, COUNT}> 构造饼图返回结构 */
    private StatPieResult buildPieResult(List<Map<String, Object>> raw) {
        StatPieResult result = new StatPieResult();
        List<StatPieResult.Item> series = new ArrayList<>();
        int total = 0;
        for (Map<String, Object> row : raw) {
            String name = String.valueOf(row.getOrDefault("NAME", row.getOrDefault("STATUS", "")));
            int count = toInt(row.get("COUNT"));
            series.add(new StatPieResult.Item(name, count));
            total += count;
        }
        result.setSeries(series);
        result.setLegend(series.stream().map(StatPieResult.Item::getName).collect(Collectors.toList()));
        result.setTotal(total);
        return result;
    }

    /* ====================== 月度趋势 ====================== */

    @Override
    public StatMonthlyTrendResult statMonthlyApply(String startMonth, String endMonth) {
        // 1. 生成区间内所有月份的标签列表（如 2025-10, 2025-11, ..., 2026-10）
        List<String> allMonths = generateMonthSequence(startMonth, endMonth);

        // 2. 查数据库（只返回有数据的月份）
        List<Map<String, Object>> raw = xxgkStatMapper.statMonthlyApply(startMonth, endMonth);

        // 3. 转 Map 方便查询
        Map<String, Map<String, Object>> rawMap = new HashMap<>();
        for (Map<String, Object> row : raw) {
            rawMap.put(String.valueOf(row.get("MONTH")), row);
        }

        // 4. 按 allMonths 顺序填充，缺数据的月份补 0
        StatMonthlyTrendResult result = new StatMonthlyTrendResult();
        List<Integer> months = new ArrayList<>(allMonths.size());
        List<Integer> total  = new ArrayList<>(allMonths.size());
        List<Integer> answered = new ArrayList<>(allMonths.size());
        List<Integer> unanswered = new ArrayList<>(allMonths.size());

        int yearTotal = 0, yearAnswered = 0;
        for (String ym : allMonths) {
            Map<String, Object> row = rawMap.get(ym);
            int t  = row != null ? toInt(row.get("TOTAL"))     : 0;
            int a  = row != null ? toInt(row.get("ANSWERED"))   : 0;
            int ua = row != null ? toInt(row.get("UNANSWERED")) : 0;
            months.add(Integer.parseInt(ym.substring(5)));
            total.add(t);
            answered.add(a);
            unanswered.add(ua);
            yearTotal  += t;
            yearAnswered += a;
        }

        result.setMonths(months);
        result.setTotal(total);
        result.setAnswered(answered);
        result.setUnanswered(unanswered);
        result.setYearTotal(yearTotal);
        result.setYearAnswered(yearAnswered);
        return result;
    }

    /**
     * 统一月份序列生成器（两个统计共用）
     * 入参兼容 "YYYY-MM" 或 "YYYY-MM-DD"，返回 ["YYYY-MM", ...]
     *   "2025-10" ~ "2026-03" → ["2025-10", "2025-11", ..., "2026-03"]
     * 用 java.time 自动处理跨年进位，比手动 split/while 安全
     */
    private List<String> generateMonthSequence(String start, String end) {
        // 取前 7 位："2025-10" 或 "2025-10-01" → "2025-10"
        String s = start.length() >= 7 ? start.substring(0, 7) : start;
        String e = end.length()   >= 7 ? end.substring(0, 7)   : end;
        java.time.LocalDate cur = java.time.LocalDate.parse(s + "-01");
        java.time.LocalDate last = java.time.LocalDate.parse(e + "-01");
        List<String> result = new ArrayList<>();
        while (!cur.isAfter(last)) {
            result.add(String.format("%04d-%02d", cur.getYear(), cur.getMonthValue()));
            cur = cur.plusMonths(1);
        }
        return result;
    }

    /* ====================== 主体 × 完成状态 ====================== */

    @Override
    public StatSubjectResult statSubjectCompletion(String startDate, String endDate) {
        List<Map<String, Object>> raw = xxgkStatMapper.statSubjectCompletion(startDate, endDate);

        // 默认值：全部 0
        int natTotal = 0, natComp = 0, natUncomp = 0;
        int entTotal = 0, entComp = 0, entUncomp = 0;
        int otherTotal = 0, otherComp = 0, otherUncomp = 0;

        for (Map<String, Object> row : raw) {
            String type = String.valueOf(row.getOrDefault("APPLICANT_TYPE", ""));
            int total  = toInt(row.get("TOTAL"));
            int comp   = toInt(row.get("COMPLETED"));
            int uncomp = toInt(row.get("UNCOMPLETED"));
            switch (type) {
                case "NATURAL":
                    natTotal = total; natComp = comp; natUncomp = uncomp; break;
                case "CORP":
                    entTotal = total; entComp = comp; entUncomp = uncomp; break;
                default:
                    otherTotal += total; otherComp += comp; otherUncomp += uncomp;
            }
        }

        StatSubjectResult r = new StatSubjectResult();
        r.setSubjects(Arrays.asList("个人", "企业"));
        r.setCompleted(Arrays.asList(natComp, entComp));
        r.setUncompleted(Arrays.asList(natUncomp, entUncomp));
        r.setPersonalTotal(natTotal);
        r.setPersonalCompleted(natComp);
        r.setPersonalUncompleted(natUncomp);
        r.setEnterpriseTotal(entTotal);
        r.setEnterpriseCompleted(entComp);
        r.setEnterpriseUncompleted(entUncomp);
        // 未知类型（非 NATURAL/CORP）合并进汇总
        r.setTotal(natTotal + entTotal + otherTotal);
        r.setCompletedSum(natComp + entComp + otherComp);
        r.setUncompletedSum(natUncomp + entUncomp + otherUncomp);
        return r;
    }

    /* ====================== 用途月度堆叠 ====================== */

    /**
     * 固定顺序（跟 FORMAT_ORDER 一致：series[0] 在最底）
     *   series[0] 底 → 科研需要
     *   series[1]    → 生活需要
     *   series[2]    → 生产需要
     *   series[3] 顶 → 自身信息
     * 字典实际只有 4 个值：PRODUCTION / LIVING / RESEARCH / SELF_INFO（无 OTHER）
     */
    private static final String[][] USAGE_ORDER = {
        { "科研需要",   "RESEARCH"     },
        { "生活需要",   "LIVING"       },
        { "生产需要",   "PRODUCTION"   },
        { "自身信息",   "SELF_INFO"    }
    };

    @Override
    public StatMonthlyUsageResult statMonthlyUsage(String startDate, String endDate) {
        // 默认当年 1/1 ~ 今天
        if (startDate == null || startDate.isEmpty()) {
            int year = Calendar.getInstance().get(Calendar.YEAR);
            startDate = year + "-01-01";
        }
        if (endDate == null || endDate.isEmpty()) {
            Calendar c = Calendar.getInstance();
            String y = String.valueOf(c.get(Calendar.YEAR));
            String m = String.format("%02d", c.get(Calendar.MONTH) + 1);
            String d = String.format("%02d", c.get(Calendar.DAY_OF_MONTH));
            endDate = y + "-" + m + "-" + d;
        }
        List<Map<String, Object>> raw = xxgkStatMapper.statMonthlyUsage(startDate, endDate);

        // 1. 根据区间生成实际月份序列
        List<String> ymList = generateMonthSequence(startDate, endDate);
        List<Integer> months = new ArrayList<>(ymList.size());
        Map<Integer, Integer> monthToIdx = new HashMap<>();
        for (int i = 0; i < ymList.size(); i++) {
            int m = Integer.parseInt(ymList.get(i).substring(5));
            months.add(m);
            monthToIdx.put(m, i);
        }
        int monthCount = months.size();

        // 2. 初始化 USAGE_ORDER.length × monthCount 零矩阵
        int[][] matrix = new int[USAGE_ORDER.length][monthCount];

        // 3. 填充（跳过 USAGE_CODE 为 NULL 的行）
        for (Map<String, Object> row : raw) {
            String code = row.get("USAGE_CODE") != null ? String.valueOf(row.get("USAGE_CODE")) : null;
            if (code == null || code.isEmpty()) continue;
            int month = toInt(row.get("MONTH_NUM"));
            int count = toInt(row.get("COUNT"));
            Integer monthIdx = monthToIdx.get(month);
            if (monthIdx == null) continue;
            // 在 USAGE_ORDER 里找匹配的字典码
            for (int i = 0; i < USAGE_ORDER.length; i++) {
                if (USAGE_ORDER[i][1].equals(code)) {
                    matrix[i][monthIdx] += count;
                    break;
                }
            }
        }

        // 4. 构造 series
        List<StatMonthlyUsageResult.Series> seriesList = new ArrayList<>();
        List<String> legend = new ArrayList<>();
        int yearTotal = 0;
        for (int i = 0; i < USAGE_ORDER.length; i++) {
            StatMonthlyUsageResult.Series s = new StatMonthlyUsageResult.Series();
            s.setName(USAGE_ORDER[i][0]);
            List<Integer> data = new ArrayList<>(monthCount);
            for (int j = 0; j < monthCount; j++) {
                data.add(matrix[i][j]);
                yearTotal += matrix[i][j];
            }
            s.setData(data);
            seriesList.add(s);
            legend.add(USAGE_ORDER[i][0]);
        }

        StatMonthlyUsageResult result = new StatMonthlyUsageResult();
        result.setMonths(months);
        result.setLegend(legend);
        result.setSeries(seriesList);
        result.setYearTotal(yearTotal);
        return result;
    }

    /* ====================== 获取信息方式月度堆叠 ====================== */

    /**
     * 固定顺序：从上到下（series 顺序相反，堆叠图 series[0] 在最底）
     *   series[0] 底 → 现场查阅(EMAIL)
     *   series[1]    → 当面领取(SELF_PICKUP)
     *   series[2]    → 在线平台(ONLINE_REPLY)
     *   series[3] 顶 → 邮寄(MAIL)
     */
    private static final String[][] FORMAT_ORDER = {
        { "电子邮件",   "EMAIL"         },
        { "当面领取",   "SELF_PICKUP"   },
        { "在线平台",   "ONLINE_REPLY"  },
        { "邮寄",       "MAIL"          }
    };

    @Override
    public StatMonthlyUsageResult statMonthlyInfoFormat(String startDate, String endDate) {
        // 默认当年 1/1 ~ 今天
        if (startDate == null || startDate.isEmpty()) {
            int year = Calendar.getInstance().get(Calendar.YEAR);
            startDate = year + "-01-01";
        }
        if (endDate == null || endDate.isEmpty()) {
            Calendar c = Calendar.getInstance();
            String y = String.valueOf(c.get(Calendar.YEAR));
            String m = String.format("%02d", c.get(Calendar.MONTH) + 1);
            String d = String.format("%02d", c.get(Calendar.DAY_OF_MONTH));
            endDate = y + "-" + m + "-" + d;
        }
        List<Map<String, Object>> raw = xxgkStatMapper.statMonthlyInfoFormat(startDate, endDate);

        // 1. 根据区间生成实际月份序列（统一方法返回 "YYYY-MM"，转成 Integer 月份数字）
        List<String> ymList = generateMonthSequence(startDate, endDate);
        List<Integer> months = new ArrayList<>(ymList.size());
        // 同时维护 ym → idx 的 Map，方便后面按月份查索引
        Map<Integer, Integer> monthToIdx = new HashMap<>();
        for (int i = 0; i < ymList.size(); i++) {
            int m = Integer.parseInt(ymList.get(i).substring(5));
            months.add(m);
            monthToIdx.put(m, i);
        }
        int monthCount = months.size();

        // 2. 初始化 FORMAT_ORDER.length × monthCount 零矩阵
        int[][] matrix = new int[FORMAT_ORDER.length][monthCount];

        // 3. 填充（跳过 FORMAT_CODE 为 NULL 的行）
        for (Map<String, Object> row : raw) {
            String code = row.get("FORMAT_CODE") != null ? String.valueOf(row.get("FORMAT_CODE")) : null;
            if (code == null || code.isEmpty()) continue;
            int month = toInt(row.get("MONTH_NUM"));
            int count = toInt(row.get("COUNT"));
            Integer monthIdx = monthToIdx.get(month);
            if (monthIdx == null) continue; // 不在区间内，跳过
            for (int i = 0; i < FORMAT_ORDER.length; i++) {
                if (FORMAT_ORDER[i][1].equals(code)) {
                    matrix[i][monthIdx] += count;
                    break;
                }
            }
        }

        // 4. 构造 series
        List<StatMonthlyUsageResult.Series> seriesList = new ArrayList<>();
        List<String> legend = new ArrayList<>();
        int yearTotal = 0;
        for (int i = 0; i < FORMAT_ORDER.length; i++) {
            StatMonthlyUsageResult.Series s = new StatMonthlyUsageResult.Series();
            s.setName(FORMAT_ORDER[i][0]);
            List<Integer> data = new ArrayList<>(monthCount);
            for (int j = 0; j < monthCount; j++) {
                data.add(matrix[i][j]);
                yearTotal += matrix[i][j];
            }
            s.setData(data);
            seriesList.add(s);
            legend.add(FORMAT_ORDER[i][0]);
        }

        StatMonthlyUsageResult result = new StatMonthlyUsageResult();
        result.setMonths(months);
        result.setLegend(legend);
        result.setSeries(seriesList);
        result.setYearTotal(yearTotal);
        return result;
    }

    /* ====================== 工具 ====================== */

    private int toInt(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Number) return ((Number) obj).intValue();
        return Integer.parseInt(String.valueOf(obj));
    }
}
