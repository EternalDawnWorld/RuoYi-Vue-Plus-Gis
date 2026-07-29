package com.ruoyi.gis.service;

import com.ruoyi.common.core.domain.PageQuery;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.gis.domain.bo.GisLayerBo;
import com.ruoyi.gis.domain.vo.GisLayerVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS 图层 Service 接口
 *
 * @author EternalDawnWorld
 */
public interface IGisLayerService {

    /**
     * 查询 GIS 图层
     *
     * @param id 主键
     * @return GIS 图层
     */
    GisLayerVo queryById(Long id);

    /**
     * 分页查询 GIS 图层列表
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS 图层分页列表
     */
    TableDataInfo<GisLayerVo> queryPageList(GisLayerBo bo, PageQuery pageQuery);

    /**
     * 查询 GIS 图层列表
     *
     * @param bo 查询条件
     * @return GIS 图层列表
     */
    List<GisLayerVo> queryList(GisLayerBo bo);

    /**
     * 新增 GIS 图层
     *
     * @param bo GIS 图层
     * @return 是否成功
     */
    Boolean insertByBo(GisLayerBo bo);

    /**
     * 修改 GIS 图层
     *
     * @param bo GIS 图层
     * @return 是否成功
     */
    Boolean updateByBo(GisLayerBo bo);

    /**
     * 校验并批量删除 GIS 图层
     *
     * @param ids     主键集合
     * @param isValid 是否校验
     * @return 是否成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
