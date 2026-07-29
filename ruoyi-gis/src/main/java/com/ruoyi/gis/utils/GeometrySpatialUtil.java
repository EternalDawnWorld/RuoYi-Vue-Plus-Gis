package com.ruoyi.gis.utils;

import org.geotools.geometry.jts.JTS;
import org.geotools.referencing.CRS;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryCollection;
import org.opengis.referencing.FactoryException;
import org.opengis.referencing.crs.CoordinateReferenceSystem;
import org.opengis.referencing.operation.MathTransform;
import org.opengis.referencing.operation.TransformException;

/**
 * Geometry 空间计算工具类。
 * <p>
 * 本工具固定使用 EPSG:4546 作为米制计算坐标系：
 * <ul>
 *     <li>面积：先转 EPSG:4546，再调用 {@link Geometry#getArea()}</li>
 *     <li>缓冲区：先转 EPSG:4546，再调用 {@link Geometry#buffer(double)}</li>
 * </ul>
 *
 * @author EternalDawnWorld
 */
public class GeometrySpatialUtil {

    /**
     * 默认源坐标系：WGS84。
     */
    public static final int WGS84_SRID = 4326;

    /**
     * 固定米制计算坐标系。
     */
    public static final int CALCULATION_SRID = 4546;

    private static final String EPSG_PREFIX = "EPSG:";

    private GeometrySpatialUtil() {
        // 私有构造函数，防止实例化
    }

    /**
     * 将 Geometry 从自身 SRID 转换到 EPSG:4546。
     *
     * @param geometry JTS Geometry 对象，需设置 SRID
     * @return EPSG:4546 坐标系下的 Geometry 副本
     */
    public static Geometry to4546(Geometry geometry) {
        return to4546(geometry, resolveGeometrySrid(geometry));
    }

    /**
     * 将 Geometry 从指定源 SRID 转换到 EPSG:4546。
     *
     * @param geometry   JTS Geometry 对象
     * @param sourceSrid 源 SRID，例如 4326
     * @return EPSG:4546 坐标系下的 Geometry 副本
     */
    public static Geometry to4546(Geometry geometry, int sourceSrid) {
        return transform(geometry, sourceSrid, CALCULATION_SRID);
    }

    /**
     * 将 EPSG:4546 Geometry 转换回指定目标 SRID。
     *
     * @param geometry   EPSG:4546 坐标系下的 Geometry 对象
     * @param targetSrid 目标 SRID，例如 4326
     * @return 目标坐标系下的 Geometry 副本
     */
    public static Geometry from4546(Geometry geometry, int targetSrid) {
        return transform(geometry, CALCULATION_SRID, targetSrid);
    }

    /**
     * 将 EPSG:4546 Geometry 转换回 WGS84(EPSG:4326)。
     *
     * @param geometry EPSG:4546 坐标系下的 Geometry 对象
     * @return EPSG:4326 坐标系下的 Geometry 副本
     */
    public static Geometry to4326(Geometry geometry) {
        return from4546(geometry, WGS84_SRID);
    }

    /**
     * 获取 Geometry 面积，单位平方米。
     * <p>
     * 方法会先按 Geometry 自身 SRID 转换到 EPSG:4546，再直接调用 {@link Geometry#getArea()}。
     *
     * @param geometry JTS Geometry 对象，需设置 SRID
     * @return 面积，单位平方米
     */
    public static double getArea(Geometry geometry) {
        return getArea(geometry, resolveGeometrySrid(geometry));
    }

    /**
     * 获取 Geometry 面积，单位平方米。
     * <p>
     * 方法会先按 sourceSrid 转换到 EPSG:4546，再直接调用 {@link Geometry#getArea()}。
     *
     * @param geometry   JTS Geometry 对象
     * @param sourceSrid 源 SRID，例如 4326
     * @return 面积，单位平方米
     */
    public static double getArea(Geometry geometry, int sourceSrid) {
        validateGeometry(geometry);
        if (geometry.isEmpty()) {
            return 0D;
        }
        return to4546(geometry, sourceSrid).getArea();
    }

    /**
     * 获取 Geometry 缓冲区。
     * <p>
     * 方法会先按 Geometry 自身 SRID 转换到 EPSG:4546，再直接调用 {@link Geometry#buffer(double)}，
     * 最后转换回输入 Geometry 的源 SRID。
     *
     * @param geometry JTS Geometry 对象，需设置 SRID
     * @param meter    缓冲距离，单位米
     * @return 缓冲区 Geometry，SRID 与输入 Geometry 保持一致
     */
    public static Geometry getBuffer(Geometry geometry, double meter) {
        int sourceSrid = resolveGeometrySrid(geometry);
        return getBuffer(geometry, sourceSrid, meter);
    }

    /**
     * 获取 Geometry 缓冲区。
     * <p>
     * 方法会先按 sourceSrid 转换到 EPSG:4546，再直接调用 {@link Geometry#buffer(double)}，
     * 最后转换回 sourceSrid。
     *
     * @param geometry   JTS Geometry 对象
     * @param sourceSrid 源 SRID，例如 4326
     * @param meter      缓冲距离，单位米
     * @return 缓冲区 Geometry，SRID 设置为 sourceSrid
     */
    public static Geometry getBuffer(Geometry geometry, int sourceSrid, double meter) {
        Geometry buffer4546 = getBuffer4546(geometry, sourceSrid, meter);
        return sourceSrid == CALCULATION_SRID ? buffer4546 : from4546(buffer4546, sourceSrid);
    }

    /**
     * 获取 EPSG:4546 坐标系下的 Geometry 缓冲区。
     * <p>
     * 方法会先按 Geometry 自身 SRID 转换到 EPSG:4546，再直接调用 {@link Geometry#buffer(double)}。
     *
     * @param geometry JTS Geometry 对象，需设置 SRID
     * @param meter    缓冲距离，单位米
     * @return EPSG:4546 坐标系下的缓冲区 Geometry
     */
    public static Geometry getBuffer4546(Geometry geometry, double meter) {
        return getBuffer4546(geometry, resolveGeometrySrid(geometry), meter);
    }

    /**
     * 获取 EPSG:4546 坐标系下的 Geometry 缓冲区。
     * <p>
     * 方法会先按 sourceSrid 转换到 EPSG:4546，再直接调用 {@link Geometry#buffer(double)}。
     *
     * @param geometry   JTS Geometry 对象
     * @param sourceSrid 源 SRID，例如 4326
     * @param meter      缓冲距离，单位米
     * @return EPSG:4546 坐标系下的缓冲区 Geometry
     */
    public static Geometry getBuffer4546(Geometry geometry, int sourceSrid, double meter) {
        validateDistance(meter);
        Geometry geometry4546 = to4546(geometry, sourceSrid);
        Geometry buffer = geometry4546.buffer(meter);
        setSrid(buffer, CALCULATION_SRID);
        return buffer;
    }

    private static Geometry transform(Geometry geometry, int sourceSrid, int targetSrid) {
        validateGeometry(geometry);
        validateSrid(sourceSrid, "sourceSrid");
        validateSrid(targetSrid, "targetSrid");

        if (sourceSrid == targetSrid) {
            Geometry result = geometry.copy();
            setSrid(result, targetSrid);
            return result;
        }

        try {
            CoordinateReferenceSystem sourceCrs = CRS.decode(EPSG_PREFIX + sourceSrid, true);
            CoordinateReferenceSystem targetCrs = CRS.decode(EPSG_PREFIX + targetSrid, true);
            MathTransform transform = CRS.findMathTransform(sourceCrs, targetCrs, true);
            Geometry result = JTS.transform(geometry, transform);
            setSrid(result, targetSrid);
            return result;
        } catch (FactoryException e) {
            throw new IllegalArgumentException("EPSG 坐标系解析或转换参数创建失败", e);
        } catch (TransformException e) {
            throw new IllegalArgumentException("Geometry 坐标转换失败", e);
        }
    }

    private static int resolveGeometrySrid(Geometry geometry) {
        validateGeometry(geometry);
        int srid = geometry.getSRID();
        if (srid <= 0) {
            throw new IllegalArgumentException("geometry SRID 未设置，无法自动确定源坐标系");
        }
        return srid;
    }

    private static void validateGeometry(Geometry geometry) {
        if (geometry == null) {
            throw new IllegalArgumentException("geometry 不能为空");
        }
    }

    private static void validateSrid(int srid, String name) {
        if (srid <= 0) {
            throw new IllegalArgumentException(name + " 必须大于 0");
        }
    }

    private static void validateDistance(double meter) {
        if (Double.isNaN(meter) || Double.isInfinite(meter)) {
            throw new IllegalArgumentException("meter 必须是有效数字");
        }
    }

    private static void setSrid(Geometry geometry, int srid) {
        geometry.setSRID(srid);
        if (geometry instanceof GeometryCollection) {
            for (int i = 0; i < geometry.getNumGeometries(); i++) {
                setSrid(geometry.getGeometryN(i), srid);
            }
        }
    }
}
