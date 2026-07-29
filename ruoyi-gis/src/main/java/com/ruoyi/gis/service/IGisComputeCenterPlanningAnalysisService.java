package com.ruoyi.gis.service;

/**
 * 算力中心规划分析 Service 接口
 *
 * @author EternalDawnWorld
 */
public interface IGisComputeCenterPlanningAnalysisService {

    /**
     * 异步执行规划范围与铁路的相交分析
     * <p>
     * 方法内部消化所有异常，分析失败时会把任务状态置为「分析失败」并记录失败原因。
     *
     * @param planningId 规划任务主键
     */
    void analyzeAsync(Long planningId);
}
