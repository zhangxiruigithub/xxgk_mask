package com.samr.xxgk.dto.stat;

import java.io.Serializable;
import java.util.List;

/**
 * 用途类型按月统计（堆叠柱状）返回结构
 *
 * @author samr
 */
public class StatMonthlyUsageResult implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 月份标签 [1..12] */
    private List<Integer> months;

    /** 图例（用途中文名称） */
    private List<String> legend;

    /** 各用途的 12 个月数据（长度与 months 对齐） */
    private List<Series> series;

    /** 年度申请总数 */
    private Integer yearTotal;

    public List<Integer> getMonths() { return months; }
    public void setMonths(List<Integer> months) { this.months = months; }

    public List<String> getLegend() { return legend; }
    public void setLegend(List<String> legend) { this.legend = legend; }

    public List<Series> getSeries() { return series; }
    public void setSeries(List<Series> series) { this.series = series; }

    public Integer getYearTotal() { return yearTotal; }
    public void setYearTotal(Integer yearTotal) { this.yearTotal = yearTotal; }

    /** 单条用途系列 */
    public static class Series implements Serializable
    {
        private static final long serialVersionUID = 1L;

        /** 用途名称（中文） */
        private String name;

        /** 12 个月数据 */
        private List<Integer> data;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public List<Integer> getData() { return data; }
        public void setData(List<Integer> data) { this.data = data; }
    }
}
