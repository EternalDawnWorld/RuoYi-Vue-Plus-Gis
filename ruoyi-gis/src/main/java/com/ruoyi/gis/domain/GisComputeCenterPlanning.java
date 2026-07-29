package com.ruoyi.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.locationtech.jts.geom.Geometry;

/**
 * 算力中心规划对象 gis_compute_center_planning
 *
 * @author EternalDawnWorld
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_compute_center_planning")
public class GisComputeCenterPlanning extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * 空间信息
     */
    private Geometry geom;

    /**
     * 压缩文件名
     */
    private String fileName;

    /**
     * 分析状态（0待分析 1分析中 2分析成功 3分析失败）
     */
    private String analysisStatus;

    /**
     * 结论
     */
    private String conclusion;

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
