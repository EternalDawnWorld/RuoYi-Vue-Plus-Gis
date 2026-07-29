package com.ruoyi.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * GIS 图层对象 gis_layer
 *
 * @author EternalDawnWorld
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_layer")
public class GisLayer extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 图层名称
     */
    private String layerName;

    /**
     * WMS服务地址
     */
    private String layerUrl;

    /**
     * 备注
     */
    private String remark;

    /**
     * 删除标志
     */
    @TableLogic
    private Long delFlag;
}
