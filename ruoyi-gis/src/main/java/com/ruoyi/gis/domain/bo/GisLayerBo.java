package com.ruoyi.gis.domain.bo;

import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.validate.AddGroup;
import com.ruoyi.common.core.validate.EditGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * GIS 图层业务对象 gis_layer
 *
 * @author EternalDawnWorld
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GisLayerBo extends BaseEntity {

    /**
     * 主键
     */
    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    /**
     * 图层名称
     */
    @NotBlank(message = "图层名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "图层名称不能超过100个字符")
    private String layerName;

    /**
     * WMS服务地址
     */
    @NotBlank(message = "地址不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 1000, message = "地址不能超过1000个字符")
    private String layerUrl;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
