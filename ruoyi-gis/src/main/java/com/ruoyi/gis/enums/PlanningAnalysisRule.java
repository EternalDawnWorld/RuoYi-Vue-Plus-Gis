package com.ruoyi.gis.enums;

import cn.hutool.core.util.NumberUtil;

/**
 * 算力中心规划空间分析规则
 * <p>
 * 一个枚举常量对应一张待比对的空间数据表。后续需要新增分析项时，只要在此追加一个常量即可，
 * 分析流程本身无需改动；要求目标表具备 {@code geom}（几何列）与 {@code name}（名称列）两个字段。
 *
 * @author EternalDawnWorld
 */
public enum PlanningAnalysisRule {

    /**
     * 铁路：规划范围与铁路直接相交
     */
    RAILWAY("gis_data_transport_railway", "铁路", 0D),

    /**
     * 水域：规划范围与水域 2.5 公里缓冲区相交
     */
    WATER_AREA("gis_data_hydro_water_area", "水域", 2500D);

    /**
     * 目标空间数据表名。取值完全由本枚举控制，不接受外部输入
     */
    private final String tableName;

    /**
     * 要素名称，用于拼装结论
     */
    private final String featureName;

    /**
     * 缓冲距离，单位米；0 表示不做缓冲，直接判断相交
     */
    private final double bufferMeter;

    PlanningAnalysisRule(String tableName, String featureName, double bufferMeter) {
        this.tableName = tableName;
        this.featureName = featureName;
        this.bufferMeter = bufferMeter;
    }

    public String getTableName() {
        return tableName;
    }

    public String getFeatureName() {
        return featureName;
    }

    public double getBufferMeter() {
        return bufferMeter;
    }

    /**
     * 是否需要按缓冲区判断
     *
     * @return true-按缓冲区判断，false-直接判断相交
     */
    public boolean hasBuffer() {
        return bufferMeter > 0D;
    }

    /**
     * 分析对象描述，例如「铁路」「水域2.5公里缓冲区」
     *
     * @return 分析对象描述
     */
    public String getTargetDesc() {
        if (!hasBuffer()) {
            return featureName;
        }
        return featureName + NumberUtil.decimalFormat("0.##", bufferMeter / 1000D) + "公里缓冲区";
    }
}
