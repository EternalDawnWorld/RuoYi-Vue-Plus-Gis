package com.ruoyi.gis.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * GIS 空间分析 Mapper 接口
 * <p>
 * 面向所有空间数据表的通用相交查询：表名由 {@link com.ruoyi.gis.enums.PlanningAnalysisRule} 给出，
 * 虽以 ${} 拼接但取值不来自外部输入，无注入风险；对比几何以 WKT 入参，由调用方从规划实体一次性取出，
 * 因此这里不需要反查 gis_compute_center_planning 表。
 *
 * @author EternalDawnWorld
 */
public interface GisSpatialAnalysisMapper {

    /**
     * 统计目标表中与给定几何相交的要素数量
     *
     * @param tableName 目标空间数据表名
     * @param wkt       对比几何的 WKT
     * @param srid      对比几何的 SRID
     * @return 相交要素数量
     */
    @Select("SELECT count(1) FROM ${tableName} t "
        + "WHERE t.geom IS NOT NULL AND ST_Intersects(t.geom, ST_GeomFromText(#{wkt}, #{srid}))")
    Long countIntersect(@Param("tableName") String tableName, @Param("wkt") String wkt, @Param("srid") int srid);

    /**
     * 查询目标表中与给定几何相交的要素名称（去重，按名称升序）
     *
     * @param tableName 目标空间数据表名
     * @param wkt       对比几何的 WKT
     * @param srid      对比几何的 SRID
     * @param limit     最多返回条数
     * @return 要素名称列表
     */
    @Select("SELECT DISTINCT t.name FROM ${tableName} t "
        + "WHERE t.geom IS NOT NULL AND t.name IS NOT NULL AND t.name <> '' "
        + "AND ST_Intersects(t.geom, ST_GeomFromText(#{wkt}, #{srid})) "
        + "ORDER BY t.name LIMIT #{limit}")
    List<String> selectIntersectNames(@Param("tableName") String tableName, @Param("wkt") String wkt,
                                      @Param("srid") int srid, @Param("limit") int limit);
}
