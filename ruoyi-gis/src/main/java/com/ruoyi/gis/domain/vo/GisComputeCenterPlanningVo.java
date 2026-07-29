package com.ruoyi.gis.domain.vo;

import lombok.Data;
import org.locationtech.jts.geom.Geometry;

import java.io.Serializable;
import java.util.Date;

/**
 * 算力中心规划视图对象 gis_compute_center_planning
 *
 * @author EternalDawnWorld
 */
@Data
public class GisComputeCenterPlanningVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * 空间信息，序列化为 EWKT 字符串；列表查询不返回该字段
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
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;
}
