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
import com.ruoyi.gis.domain.bo.GisLayerBo;
import com.ruoyi.gis.domain.vo.GisLayerVo;
import com.ruoyi.gis.service.IGisLayerService;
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
 * GIS 图层 Controller
 *
 * @author EternalDawnWorld
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/layer")
public class GisLayerController extends BaseController {

    private final IGisLayerService gisLayerService;

    /**
     * 查询 GIS 图层列表
     */
    @SaCheckPermission("gis:layer:list")
    @GetMapping("/list")
    public TableDataInfo<GisLayerVo> list(@Validated(QueryGroup.class) GisLayerBo bo, PageQuery pageQuery) {
        return gisLayerService.queryPageList(bo, pageQuery);
    }

    /**
     * 获取 GIS 图层详细信息
     *
     * @param id 主键
     */
    @SaCheckPermission("gis:layer:query")
    @GetMapping("/{id}")
    public R<GisLayerVo> getInfo(@NotNull(message = "主键不能为空")
                                 @PathVariable("id") Long id) {
        return R.ok(gisLayerService.queryById(id));
    }

    /**
     * 新增 GIS 图层
     */
    @SaCheckPermission("gis:layer:add")
    @Log(title = "GIS图层", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisLayerBo bo) {
        return toAjax(gisLayerService.insertByBo(bo));
    }

    /**
     * 修改 GIS 图层
     */
    @SaCheckPermission("gis:layer:edit")
    @Log(title = "GIS图层", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisLayerBo bo) {
        return toAjax(gisLayerService.updateByBo(bo));
    }

    /**
     * 删除 GIS 图层
     *
     * @param ids 主键串
     */
    @SaCheckPermission("gis:layer:remove")
    @Log(title = "GIS图层", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空")
                          @PathVariable Long[] ids) {
        return toAjax(gisLayerService.deleteWithValidByIds(Arrays.asList(ids), true));
    }
}
