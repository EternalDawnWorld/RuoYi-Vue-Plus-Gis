package com.ruoyi.gis.service;

import com.ruoyi.common.core.domain.PageQuery;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.gis.domain.bo.GisComputeCenterPlanningBo;
import com.ruoyi.gis.domain.vo.GisComputeCenterPlanningVo;

import java.util.Collection;
import java.util.List;

/**
 * 算力中心规划 Service 接口
 *
 * @author EternalDawnWorld
 */
public interface IGisComputeCenterPlanningService {

    /**
     * 查询算力中心规划任务（含空间信息）
     *
     * @param id 主键
     * @return 算力中心规划任务
     */
    GisComputeCenterPlanningVo queryById(Long id);

    /**
     * 分页查询算力中心规划任务列表（不返回空间信息）
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 算力中心规划任务分页列表
     */
    TableDataInfo<GisComputeCenterPlanningVo> queryPageList(GisComputeCenterPlanningBo bo, PageQuery pageQuery);

    /**
     * 查询算力中心规划任务列表（不返回空间信息）
     *
     * @param bo 查询条件
     * @return 算力中心规划任务列表
     */
    List<GisComputeCenterPlanningVo> queryList(GisComputeCenterPlanningBo bo);

    /**
     * 创建算力中心规划分析任务
     * <p>
     * 任务落库后立即返回，实际的相交分析由异步线程继续执行。
     *
     * @param bo 算力中心规划任务
     * @return 新建任务主键
     */
    Long createAnalysisTask(GisComputeCenterPlanningBo bo);

    /**
     * 重新发起分析
     *
     * @param id 主键
     * @return 是否成功
     */
    Boolean reanalyze(Long id);

    /**
     * 修改算力中心规划任务
     *
     * @param bo 算力中心规划任务
     * @return 是否成功
     */
    Boolean updateByBo(GisComputeCenterPlanningBo bo);

    /**
     * 校验并批量删除算力中心规划任务
     *
     * @param ids     主键集合
     * @param isValid 是否校验
     * @return 是否成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
