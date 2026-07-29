package com.ruoyi.gis.enums;

/**
 * 算力中心规划分析状态
 *
 * @author EternalDawnWorld
 */
public enum PlanningAnalysisStatus {

    /**
     * 待分析
     */
    WAITING("0", "待分析"),

    /**
     * 分析中
     */
    ANALYZING("1", "分析中"),

    /**
     * 分析成功
     */
    SUCCESS("2", "分析成功"),

    /**
     * 分析失败
     */
    FAIL("3", "分析失败");

    private final String code;

    private final String info;

    PlanningAnalysisStatus(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }
}
