package com.ruoyi.gis.domain.bo;

import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.validate.AddGroup;
import com.ruoyi.common.core.validate.EditGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.locationtech.jts.geom.Geometry;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 算力中心规划业务对象 gis_compute_center_planning
 *
 * @author EternalDawnWorld
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GisComputeCenterPlanningBo extends BaseEntity {

    /**
     * 主键
     */
    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    /**
     * 任务名称
     */
    @NotBlank(message = "任务名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "任务名称不能超过100个字符")
    private String taskName;

    /**
     * 空间信息，前端以 WKT/EWKT 字符串提交，由 GeometryDeserializer 转换
     */
    @NotNull(message = "空间信息不能为空", groups = {AddGroup.class})
    private Geometry geom;

    /**
     * 压缩文件名
     */
    @Size(max = 255, message = "压缩文件名不能超过255个字符")
    private String fileName;

    /**
     * 分析状态（0待分析 1分析中 2分析成功 3分析失败）
     */
    @Size(max = 1, message = "分析状态不能超过1个字符")
    private String analysisStatus;

    /**
     * 结论
     */
    @Size(max = 500, message = "结论不能超过500个字符")
    private String conclusion;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
