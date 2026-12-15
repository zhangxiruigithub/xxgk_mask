package com.samr.xxgk.dto.stat;

import java.io.Serializable;
import java.util.List;

/**
 * 饼图统一返回结构（申请主体类型、答复状态共用）
 *
 * @author samr
 */
public class StatPieResult implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 饼图数据条目 */
    private List<Item> series;

    /** 图例（取自 series.name） */
    private List<String> legend;

    /** 总数（series.value 求和） */
    private Integer total;

    public List<Item> getSeries() { return series; }
    public void setSeries(List<Item> series) { this.series = series; }

    public List<String> getLegend() { return legend; }
    public void setLegend(List<String> legend) { this.legend = legend; }

    public Integer getTotal() { return total; }
    public void setTotal(Integer total) { this.total = total; }

    /** 饼图单条 */
    public static class Item implements Serializable
    {
        private static final long serialVersionUID = 1L;

        /** 分类名称（中文，前端直接显示） */
        private String name;

        /** 数量 */
        private Integer value;

        public Item() {}

        public Item(String name, Integer value) {
            this.name = name;
            this.value = value;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public Integer getValue() { return value; }
        public void setValue(Integer value) { this.value = value; }
    }
}
