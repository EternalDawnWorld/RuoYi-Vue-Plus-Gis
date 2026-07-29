package com.ruoyi.gis.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.common.core.domain.PageQuery;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.gis.domain.GisComputeCenterPlanning;
import com.ruoyi.gis.domain.bo.GisComputeCenterPlanningBo;
import com.ruoyi.gis.domain.vo.GisComputeCenterPlanningVo;
import com.ruoyi.gis.enums.PlanningAnalysisStatus;
import com.ruoyi.gis.mapper.GisComputeCenterPlanningMapper;
import com.ruoyi.gis.service.IGisComputeCenterPlanningAnalysisService;
import com.ruoyi.gis.service.IGisComputeCenterPlanningService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 算力中心规划 Service 业务层处理
 *
 * @author EternalDawnWorld
 */
@RequiredArgsConstructor
@Service
public class GisComputeCenterPlanningServiceImpl implements IGisComputeCenterPlanningService {

    /**
     * 列表查询不返回的重量级字段
     */
    private static final String GEOM_COLUMN = "geom";

    private final GisComputeCenterPlanningMapper baseMapper;

    private final IGisComputeCenterPlanningAnalysisService analysisService;

    @Override
    public GisComputeCenterPlanningVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public TableDataInfo<GisComputeCenterPlanningVo> queryPageList(GisComputeCenterPlanningBo bo, PageQuery pageQuery) {
        Page<GisComputeCenterPlanningVo> result = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return TableDataInfo.build(result);
    }

    @Override
    public List<GisComputeCenterPlanningVo> queryList(GisComputeCenterPlanningBo bo) {
        return baseMapper.selectVoList(buildQueryWrapper(bo));
    }

    private LambdaQueryWrapper<GisComputeCenterPlanning> buildQueryWrapper(GisComputeCenterPlanningBo bo) {
        Map<String, Object> params = bo.getParams();
        LambdaQueryWrapper<GisComputeCenterPlanning> lqw = Wrappers.lambdaQuery();
        // geom 数据量大且列表不展示，查询时直接排除
        lqw.select(GisComputeCenterPlanning.class, info -> !GEOM_COLUMN.equals(info.getColumn()));
        lqw.like(StringUtils.isNotBlank(bo.getTaskName()), GisComputeCenterPlanning::getTaskName, bo.getTaskName());
        lqw.like(StringUtils.isNotBlank(bo.getFileName()), GisComputeCenterPlanning::getFileName, bo.getFileName());
        lqw.eq(StringUtils.isNotBlank(bo.getAnalysisStatus()), GisComputeCenterPlanning::getAnalysisStatus, bo.getAnalysisStatus());
        lqw.like(StringUtils.isNotBlank(bo.getConclusion()), GisComputeCenterPlanning::getConclusion, bo.getConclusion());
        lqw.between(params.get("beginCreateTime") != null && params.get("endCreateTime") != null,
            GisComputeCenterPlanning::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));
        lqw.orderByDesc(GisComputeCenterPlanning::getCreateTime);
        return lqw;
    }

    @Override
    public Long createAnalysisTask(GisComputeCenterPlanningBo bo) {
        GisComputeCenterPlanning add = BeanUtil.toBean(bo, GisComputeCenterPlanning.class);
        // 新建任务一律以「待分析」入库，状态只允许由分析流程推进
        add.setAnalysisStatus(PlanningAnalysisStatus.WAITING.getCode());
        add.setConclusion(null);
        if (baseMapper.insert(add) <= 0) {
            throw new ServiceException("创建分析任务失败");
        }
        bo.setId(add.getId());
        // 任务已落库并提交，剩余分析交由异步线程处理，接口立即返回
        analysisService.analyzeAsync(add.getId());
        return add.getId();
    }

    @Override
    public Boolean reanalyze(Long id) {
        GisComputeCenterPlanning planning = baseMapper.selectById(id);
        if (planning == null) {
            throw new ServiceException("分析任务不存在");
        }
        if (PlanningAnalysisStatus.ANALYZING.getCode().equals(planning.getAnalysisStatus())) {
            throw new ServiceException("该任务正在分析中，请稍后再试");
        }
        analysisService.analyzeAsync(id);
        return true;
    }

    @Override
    public Boolean updateByBo(GisComputeCenterPlanningBo bo) {
        GisComputeCenterPlanning update = BeanUtil.toBean(bo, GisComputeCenterPlanning.class);
        // 分析状态与结论由分析流程维护，不允许通过修改接口覆盖
        update.setAnalysisStatus(null);
        update.setConclusion(null);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (isValid) {
            // 预留业务校验入口
        }
        return baseMapper.deleteBatchIds(ids) > 0;
    }
}
