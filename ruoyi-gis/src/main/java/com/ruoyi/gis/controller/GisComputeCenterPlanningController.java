package com.ruoyi.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.annotation.RepeatSubmit;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.PageQuery;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.validate.AddGroup;
import com.ruoyi.common.core.validate.EditGroup;
import com.ruoyi.common.core.validate.QueryGroup;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.gis.domain.bo.GisComputeCenterPlanningBo;
import com.ruoyi.gis.domain.vo.GisComputeCenterPlanningVo;
import com.ruoyi.gis.service.IGisComputeCenterPlanningService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.Arrays;

/**
 * 算力中心规划 Controller
 *
 * @author EternalDawnWorld
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/planning")
public class GisComputeCenterPlanningController extends BaseController {

    private final IGisComputeCenterPlanningService gisComputeCenterPlanningService;

    /**
     * 查询算力中心规划任务列表
     */
    @SaCheckPermission("gis:planning:list")
    @GetMapping("/list")
    public TableDataInfo<GisComputeCenterPlanningVo> list(@Validated(QueryGroup.class) GisComputeCenterPlanningBo bo, PageQuery pageQuery) {
        return gisComputeCenterPlanningService.queryPageList(bo, pageQuery);
    }

    /**
     * 获取算力中心规划任务详细信息（含空间信息 WKT）
     *
     * @param id 主键
     */
    @SaCheckPermission("gis:planning:query")
    @GetMapping("/{id}")
    public R<GisComputeCenterPlanningVo> getInfo(@NotNull(message = "主键不能为空")
                                                 @PathVariable("id") Long id) {
        return R.ok(gisComputeCenterPlanningService.queryById(id));
    }

    /**
     * 创建算力中心规划分析任务
     * <p>
     * 任务落库后立即返回创建成功，相交分析由后端异步继续处理。
     */
    @SaCheckPermission("gis:planning:add")
    @Log(title = "算力中心规划", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Long> add(@Validated(AddGroup.class) @RequestBody GisComputeCenterPlanningBo bo) {
        return R.ok("创建成功", gisComputeCenterPlanningService.createAnalysisTask(bo));
    }

    /**
     * 重新发起分析
     *
     * @param id 主键
     */
    @SaCheckPermission("gis:planning:edit")
    @Log(title = "算力中心规划", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/reanalyze/{id}")
    public R<Void> reanalyze(@NotNull(message = "主键不能为空")
                             @PathVariable("id") Long id) {
        gisComputeCenterPlanningService.reanalyze(id);
        return R.ok("已重新发起分析");
    }

    /**
     * 修改算力中心规划任务
     */
    @SaCheckPermission("gis:planning:edit")
    @Log(title = "算力中心规划", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisComputeCenterPlanningBo bo) {
        return toAjax(gisComputeCenterPlanningService.updateByBo(bo));
    }

    /**
     * 删除算力中心规划任务
     *
     * @param ids 主键串
     */
    @SaCheckPermission("gis:planning:remove")
    @Log(title = "算力中心规划", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空")
                          @PathVariable Long[] ids) {
        return toAjax(gisComputeCenterPlanningService.deleteWithValidByIds(Arrays.asList(ids), true));
    }
}
