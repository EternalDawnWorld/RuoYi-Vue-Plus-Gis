package com.ruoyi.gis.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.common.core.domain.PageQuery;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.gis.domain.GisLayer;
import com.ruoyi.gis.domain.bo.GisLayerBo;
import com.ruoyi.gis.domain.vo.GisLayerVo;
import com.ruoyi.gis.mapper.GisLayerMapper;
import com.ruoyi.gis.service.IGisLayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS 图层 Service 业务层处理
 *
 * @author EternalDawnWorld
 */
@RequiredArgsConstructor
@Service
public class GisLayerServiceImpl implements IGisLayerService {

    private final GisLayerMapper baseMapper;

    @Override
    public GisLayerVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public TableDataInfo<GisLayerVo> queryPageList(GisLayerBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<GisLayer> lqw = buildQueryWrapper(bo);
        Page<GisLayerVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(result);
    }

    @Override
    public List<GisLayerVo> queryList(GisLayerBo bo) {
        return baseMapper.selectVoList(buildQueryWrapper(bo));
    }

    private LambdaQueryWrapper<GisLayer> buildQueryWrapper(GisLayerBo bo) {
        Map<String, Object> params = bo.getParams();
        LambdaQueryWrapper<GisLayer> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getLayerName()), GisLayer::getLayerName, bo.getLayerName());
        lqw.like(StringUtils.isNotBlank(bo.getLayerUrl()), GisLayer::getLayerUrl, bo.getLayerUrl());
        lqw.between(params.get("beginCreateTime") != null && params.get("endCreateTime") != null,
            GisLayer::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));
        lqw.orderByDesc(GisLayer::getCreateTime);
        return lqw;
    }

    @Override
    public Boolean insertByBo(GisLayerBo bo) {
        GisLayer add = BeanUtil.toBean(bo, GisLayer.class);
        validEntityBeforeSave(add);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setId(add.getId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(GisLayerBo bo) {
        GisLayer update = BeanUtil.toBean(bo, GisLayer.class);
        validEntityBeforeSave(update);
        return baseMapper.updateById(update) > 0;
    }

    private void validEntityBeforeSave(GisLayer entity) {
        //TODO 做一些数据校验,如唯一约束
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (isValid) {
            // 预留业务校验入口，例如后续判断图层是否被地图配置引用。
        }
        return baseMapper.deleteBatchIds(ids) > 0;
    }
}
