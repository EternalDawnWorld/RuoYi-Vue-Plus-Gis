package com.ruoyi.gis.domain.vo;

import lombok.Data;

import java.util.Date;

/**
 * GIS 图层视图对象 gis_layer
 *
 * @author EternalDawnWorld
 */
@Data
public class GisLayerVo {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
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
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

}
