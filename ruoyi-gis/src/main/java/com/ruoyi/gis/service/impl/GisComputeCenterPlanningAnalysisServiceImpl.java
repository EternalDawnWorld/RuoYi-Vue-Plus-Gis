package com.ruoyi.gis.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.constant.GisConstants;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.gis.domain.GisComputeCenterPlanning;
import com.ruoyi.gis.enums.PlanningAnalysisRule;
import com.ruoyi.gis.enums.PlanningAnalysisStatus;
import com.ruoyi.gis.mapper.GisComputeCenterPlanningMapper;
import com.ruoyi.gis.mapper.GisSpatialAnalysisMapper;
import com.ruoyi.gis.service.IGisComputeCenterPlanningAnalysisService;
import com.ruoyi.gis.utils.GeometrySpatialUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.WKTWriter;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 算力中心规划分析 Service 业务层处理
 * <p>
 * 分析项由 {@link PlanningAnalysisRule} 枚举驱动，逐条执行后汇总结论；
 * 新增分析项只需给枚举加一个常量，本类不需要改动。
 *
 * @author EternalDawnWorld
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class GisComputeCenterPlanningAnalysisServiceImpl implements IGisComputeCenterPlanningAnalysisService {

    /**
     * 单条结论中最多展示的要素名称条数
     */
    private static final int MAX_FEATURE_NAME_SIZE = 5;

    /**
     * conclusion 字段长度上限，超出部分截断
     */
    private static final int MAX_CONCLUSION_LENGTH = 500;

    /**
     * 多条规则结论之间的分隔符
     */
    private static final String CONCLUSION_SEPARATOR = "；";

    private static final ThreadLocal<WKTWriter> WKT_WRITER = ThreadLocal.withInitial(WKTWriter::new);

    private final GisComputeCenterPlanningMapper baseMapper;

    private final GisSpatialAnalysisMapper spatialAnalysisMapper;

    @Async
    @Override
    public void analyzeAsync(Long planningId) {
        if (planningId == null) {
            return;
        }

        // 规划实体只查这一次，后续所有规则都用实体的 geom 属性传参，不再回查规划表
        GisComputeCenterPlanning planning = baseMapper.selectById(planningId);
        if (planning == null) {
            log.warn("算力中心规划任务[{}]不存在，跳过分析", planningId);
            return;
        }
        if (!markAnalyzing(planningId)) {
            log.info("算力中心规划任务[{}]已在分析中，跳过本次分析", planningId);
            return;
        }

        try {
            String conclusion = analyze(planning.getGeom());
            finish(planningId, PlanningAnalysisStatus.SUCCESS, conclusion);
            log.info("算力中心规划任务[{}]分析完成：{}", planningId, conclusion);
        } catch (Exception e) {
            log.error("算力中心规划任务[{}]分析失败", planningId, e);
            finish(planningId, PlanningAnalysisStatus.FAIL,
                "分析失败：" + StrUtil.blankToDefault(e.getMessage(), e.getClass().getSimpleName()));
        }
    }

    /**
     * 逐条执行分析规则并汇总结论
     *
     * @param geom 规划范围几何
     * @return 汇总结论
     */
    private String analyze(Geometry geom) {
        if (geom == null || geom.isEmpty()) {
            throw new ServiceException("规划范围空间信息为空，无法分析");
        }

        List<String> conclusions = new ArrayList<>();
        for (PlanningAnalysisRule rule : PlanningAnalysisRule.values()) {
            conclusions.add(analyzeByRule(rule, geom));
        }
        return String.join(CONCLUSION_SEPARATOR, conclusions);
    }

    /**
     * 执行单条分析规则
     * <p>
     * 带缓冲的规则语义是「规划范围落在目标要素的缓冲区内」，等价于「规划范围的同距离缓冲区与目标要素相交」。
     * 这里取后者：规划范围只有一个几何，缓冲一次即可；若缓冲目标表要素则每条记录都要算一次，且无法命中空间索引。
     *
     * @param rule 分析规则
     * @param geom 规划范围几何
     * @return 该规则的结论
     */
    private String analyzeByRule(PlanningAnalysisRule rule, Geometry geom) {
        Geometry compareGeom = rule.hasBuffer() ? GeometrySpatialUtil.getBuffer(geom, rule.getBufferMeter()) : geom;
        int srid = compareGeom.getSRID() > 0 ? compareGeom.getSRID() : GisConstants.DEFAULT_SRID;
        String wkt = WKT_WRITER.get().write(compareGeom);

        Long count = spatialAnalysisMapper.countIntersect(rule.getTableName(), wkt, srid);
        if (count == null || count <= 0L) {
            return "规划地区与" + rule.getTargetDesc() + "无相交";
        }

        StringBuilder conclusion = new StringBuilder("规划地区与")
            .append(rule.getTargetDesc()).append("相交")
            .append("，相交 ").append(count).append(" 处");
        List<String> names = spatialAnalysisMapper.selectIntersectNames(
            rule.getTableName(), wkt, srid, MAX_FEATURE_NAME_SIZE);
        if (CollUtil.isNotEmpty(names)) {
            conclusion.append("：").append(String.join("、", names));
            if (names.size() >= MAX_FEATURE_NAME_SIZE) {
                conclusion.append(" 等");
            }
        }
        return conclusion.toString();
    }

    /**
     * 抢占任务并置为「分析中」，已处于分析中的任务不会被重复执行
     *
     * @param planningId 规划任务主键
     * @return 是否抢占成功
     */
    private boolean markAnalyzing(Long planningId) {
        GisComputeCenterPlanning analyzing = new GisComputeCenterPlanning();
        analyzing.setAnalysisStatus(PlanningAnalysisStatus.ANALYZING.getCode());
        LambdaUpdateWrapper<GisComputeCenterPlanning> lqw = Wrappers.<GisComputeCenterPlanning>lambdaUpdate()
            .eq(GisComputeCenterPlanning::getId, planningId)
            .and(wrapper -> wrapper
                .isNull(GisComputeCenterPlanning::getAnalysisStatus)
                .or()
                .ne(GisComputeCenterPlanning::getAnalysisStatus, PlanningAnalysisStatus.ANALYZING.getCode()))
            .set(GisComputeCenterPlanning::getConclusion, null);
        return baseMapper.update(analyzing, lqw) > 0;
    }

    /**
     * 回写分析结果
     *
     * @param planningId 规划任务主键
     * @param status     分析状态
     * @param conclusion 结论
     */
    private void finish(Long planningId, PlanningAnalysisStatus status, String conclusion) {
        GisComputeCenterPlanning update = new GisComputeCenterPlanning();
        update.setId(planningId);
        update.setAnalysisStatus(status.getCode());
        update.setConclusion(truncateConclusion(conclusion));
        baseMapper.updateById(update);
    }

    /**
     * 结论超长时截断，避免超出字段长度导致更新失败
     *
     * @param conclusion 结论
     * @return 截断后的结论
     */
    private String truncateConclusion(String conclusion) {
        if (conclusion == null || conclusion.length() <= MAX_CONCLUSION_LENGTH) {
            return conclusion;
        }
        return conclusion.substring(0, MAX_CONCLUSION_LENGTH);
    }
}
