package com.ruoyi.gis.utils;

import org.locationtech.jts.geom.CoordinateSequence;
import org.locationtech.jts.geom.CoordinateSequenceFilter;
import org.locationtech.jts.geom.Geometry;

/**
 * WGS84 与 GCJ02 坐标系转换工具类
 * <p>
 * WGS84: GPS原始坐标系，国际通用
 * GCJ02: 火星坐标系，高德地图使用
 *
 * @author EternalDawnWorld
 */
public class CoordinateTransformUtil {

    /**
     * 圆周率
     */
    private static final double PI = Math.PI;

    /**
     * 长半轴 (WGS84椭球体)
     */
    private static final double SEMI_MAJOR_AXIS = 6378245.0;

    /**
     * 扁率 (WGS84椭球体)
     */
    private static final double FLATTENING = 0.00669342162296594323;

    /**
     * 中国经度范围最小值
     */
    private static final double CHINA_LON_MIN = 72.004;

    /**
     * 中国经度范围最大值
     */
    private static final double CHINA_LON_MAX = 137.8347;

    /**
     * 中国纬度范围最小值
     */
    private static final double CHINA_LAT_MIN = 0.8293;

    /**
     * 中国纬度范围最大值
     */
    private static final double CHINA_LAT_MAX = 55.8271;

    private CoordinateTransformUtil() {
        // 私有构造函数，防止实例化
    }

    /**
     * WGS84 转 GCJ02
     *
     * @param wgsLon WGS84经度
     * @param wgsLat WGS84纬度
     * @return GCJ02坐标数组 [经度, 纬度]
     */
    public static double[] wgs84ToGcj02(double wgsLon, double wgsLat) {
        if (isOutOfChina(wgsLon, wgsLat)) {
            return new double[]{wgsLon, wgsLat};
        }
        double[] offset = calculateOffset(wgsLon, wgsLat);
        return new double[]{wgsLon + offset[0], wgsLat + offset[1]};
    }

    /**
     * WGS84 转 GCJ02
     *
     * @param geometry JTS Geometry 对象，坐标顺序为 [经度, 纬度]
     * @return 转换后的 JTS Geometry 副本
     */
    public static Geometry wgs84ToGcj02(Geometry geometry) {
        return transformGeometry(geometry, CoordinateTransformUtil::wgs84ToGcj02);
    }

    /**
     * WGS84 转 GCJ02
     *
     * @param geoJson GeoJSON 几何、Feature 或 FeatureCollection 字符串
     * @return 转换后的 GeoJSON 几何字符串
     */
    public static String wgs84ToGcj02(String geoJson) {
        return GeometryFormatUtil.geometryToGeoJson(wgs84ToGcj02(GeometryFormatUtil.geoJsonToGeometry(geoJson)));
    }

    /**
     * GCJ02 转 WGS84
     *
     * @param gcjLon GCJ02经度
     * @param gcjLat GCJ02纬度
     * @return WGS84坐标数组 [经度, 纬度]
     */
    public static double[] gcj02ToWgs84(double gcjLon, double gcjLat) {
        if (isOutOfChina(gcjLon, gcjLat)) {
            return new double[]{gcjLon, gcjLat};
        }
        // 迭代2次
        double[] offset1 = calculateOffset(gcjLon, gcjLat);
        double wgsLon = gcjLon - offset1[0];
        double wgsLat = gcjLat - offset1[1];
        double[] offset2 = calculateOffset(wgsLon, wgsLat);
        wgsLon = gcjLon - offset2[0];
        wgsLat = gcjLat - offset2[1];
        return new double[]{wgsLon, wgsLat};
    }

    /**
     * GCJ02 转 WGS84
     *
     * @param geometry JTS Geometry 对象，坐标顺序为 [经度, 纬度]
     * @return 转换后的 JTS Geometry 副本
     */
    public static Geometry gcj02ToWgs84(Geometry geometry) {
        return transformGeometry(geometry, CoordinateTransformUtil::gcj02ToWgs84);
    }

    /**
     * GCJ02 转 WGS84
     *
     * @param geoJson GeoJSON 几何、Feature 或 FeatureCollection 字符串
     * @return 转换后的 GeoJSON 几何字符串
     */
    public static String gcj02ToWgs84(String geoJson) {
        return GeometryFormatUtil.geometryToGeoJson(gcj02ToWgs84(GeometryFormatUtil.geoJsonToGeometry(geoJson)));
    }

    /**
     * GCJ02 转 WGS84 (精确算法，迭代逼近)
     *
     * @param gcjLon GCJ02经度
     * @param gcjLat GCJ02纬度
     * @return WGS84坐标数组 [经度, 纬度]
     */
    public static double[] gcj02ToWgs84Exact(double gcjLon, double gcjLat) {
        if (isOutOfChina(gcjLon, gcjLat)) {
            return new double[]{gcjLon, gcjLat};
        }

        // 初始值
        double wgsLon = gcjLon;
        double wgsLat = gcjLat;

        // 迭代精度阈值
        double threshold = 1e-9;
        int maxIterations = 10;

        for (int i = 0; i < maxIterations; i++) {
            double[] gcjTemp = wgs84ToGcj02(wgsLon, wgsLat);
            double dLon = gcjLon - gcjTemp[0];
            double dLat = gcjLat - gcjTemp[1];

            wgsLon += dLon;
            wgsLat += dLat;

            if (Math.abs(dLon) < threshold && Math.abs(dLat) < threshold) {
                break;
            }
        }

        return new double[]{wgsLon, wgsLat};
    }

    /**
     * GCJ02 转 WGS84 (精确算法，迭代逼近)
     *
     * @param geometry JTS Geometry 对象，坐标顺序为 [经度, 纬度]
     * @return 转换后的 JTS Geometry 副本
     */
    public static Geometry gcj02ToWgs84Exact(Geometry geometry) {
        return transformGeometry(geometry, CoordinateTransformUtil::gcj02ToWgs84Exact);
    }

    /**
     * GCJ02 转 WGS84 (精确算法，迭代逼近)
     *
     * @param geoJson GeoJSON 几何、Feature 或 FeatureCollection 字符串
     * @return 转换后的 GeoJSON 几何字符串
     */
    public static String gcj02ToWgs84Exact(String geoJson) {
        return GeometryFormatUtil.geometryToGeoJson(gcj02ToWgs84Exact(GeometryFormatUtil.geoJsonToGeometry(geoJson)));
    }

    /**
     * 批量转换 WGS84 转 GCJ02
     *
     * @param coordinates 坐标数组，每个元素为 [经度, 纬度]
     * @return 转换后的坐标数组
     */
    public static double[][] batchWgs84ToGcj02(double[][] coordinates) {
        if (coordinates == null || coordinates.length == 0) {
            return new double[0][];
        }
        double[][] result = new double[coordinates.length][];
        for (int i = 0; i < coordinates.length; i++) {
            result[i] = wgs84ToGcj02(coordinates[i][0], coordinates[i][1]);
        }
        return result;
    }

    /**
     * 批量转换 GCJ02 转 WGS84
     *
     * @param coordinates 坐标数组，每个元素为 [经度, 纬度]
     * @return 转换后的坐标数组
     */
    public static double[][] batchGcj02ToWgs84(double[][] coordinates) {
        if (coordinates == null || coordinates.length == 0) {
            return new double[0][];
        }
        double[][] result = new double[coordinates.length][];
        for (int i = 0; i < coordinates.length; i++) {
            result[i] = gcj02ToWgs84(coordinates[i][0], coordinates[i][1]);
        }
        return result;
    }

    /**
     * 批量转换 GCJ02 转 WGS84 (精确算法)
     *
     * @param coordinates 坐标数组，每个元素为 [经度, 纬度]
     * @return 转换后的坐标数组
     */
    public static double[][] batchGcj02ToWgs84Exact(double[][] coordinates) {
        if (coordinates == null || coordinates.length == 0) {
            return new double[0][];
        }
        double[][] result = new double[coordinates.length][];
        for (int i = 0; i < coordinates.length; i++) {
            result[i] = gcj02ToWgs84Exact(coordinates[i][0], coordinates[i][1]);
        }
        return result;
    }

    /**
     * 判断坐标是否在中国境外
     *
     * @param lon 经度
     * @param lat 纬度
     * @return true-在中国境外，false-在中国境内
     */
    public static boolean isOutOfChina(double lon, double lat) {
        return lon < CHINA_LON_MIN || lon > CHINA_LON_MAX
            || lat < CHINA_LAT_MIN || lat > CHINA_LAT_MAX;
    }

    /**
     * 转换 JTS Geometry 中的所有二维坐标。
     * 方法会先复制传入的 Geometry，再对副本坐标进行转换，避免修改调用方持有的原始对象。
     * 转换过程只修改 X/Y 坐标，Z 值等其它维度保持不变。
     *
     * @param geometry    JTS Geometry 对象
     * @param transformer 单点坐标转换函数
     * @return 转换后的 JTS Geometry 副本
     */
    private static Geometry transformGeometry(Geometry geometry, CoordinateTransformer transformer) {
        if (geometry == null) {
            throw new IllegalArgumentException("geometry 不能为空");
        }
        Geometry result = geometry.copy();
        result.apply(new CoordinateTransformFilter(transformer));
        return result;
    }

    /**
     * 计算偏移量
     *
     * @param lon 经度
     * @param lat 纬度
     * @return 偏移量数组 [经度偏移, 纬度偏移]
     */
    private static double[] calculateOffset(double lon, double lat) {
        double dLon = transformLon(lon - 105.0, lat - 35.0);
        double dLat = transformLat(lon - 105.0, lat - 35.0);

        double radLat = lat / 180.0 * PI;
        double magic = Math.sin(radLat);
        magic = 1 - FLATTENING * magic * magic;
        double sqrtMagic = Math.sqrt(magic);

        dLon = (dLon * 180.0) / (SEMI_MAJOR_AXIS / sqrtMagic * Math.cos(radLat) * PI);
        dLat = (dLat * 180.0) / ((SEMI_MAJOR_AXIS * (1 - FLATTENING)) / (magic * sqrtMagic) * PI);

        return new double[]{dLon, dLat};
    }

    /**
     * 经度转换
     *
     * @param x 经度偏移
     * @param y 纬度偏移
     * @return 转换后的经度偏移
     */
    private static double transformLon(double x, double y) {
        double result = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x));
        result += (20.0 * Math.sin(6.0 * x * PI) + 20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        result += (20.0 * Math.sin(x * PI) + 40.0 * Math.sin(x / 3.0 * PI)) * 2.0 / 3.0;
        result += (150.0 * Math.sin(x / 12.0 * PI) + 300.0 * Math.sin(x / 30.0 * PI)) * 2.0 / 3.0;
        return result;
    }

    /**
     * 纬度转换
     *
     * @param x 经度偏移
     * @param y 纬度偏移
     * @return 转换后的纬度偏移
     */
    private static double transformLat(double x, double y) {
        double result = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x));
        result += (20.0 * Math.sin(6.0 * x * PI) + 20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        result += (20.0 * Math.sin(y * PI) + 40.0 * Math.sin(y / 3.0 * PI)) * 2.0 / 3.0;
        result += (160.0 * Math.sin(y / 12.0 * PI) + 320.0 * Math.sin(y * PI / 30.0)) * 2.0 / 3.0;
        return result;
    }

    /**
     * 单点坐标转换函数。
     * <p>
     * 用于将不同的单点转换算法传入 Geometry 坐标遍历逻辑，例如 WGS84 转 GCJ02、GCJ02 转 WGS84。
     */
    private interface CoordinateTransformer {

        /**
         * 转换单个经纬度坐标。
         *
         * @param lon 经度
         * @param lat 纬度
         * @return 转换后的坐标数组 [经度, 纬度]
         */
        double[] transform(double lon, double lat);
    }

    /**
     * JTS 坐标序列过滤器。
     * <p>
     * JTS 会对 Geometry 中的每个 CoordinateSequence 调用该过滤器，实现 Point、LineString、Polygon、
     * MultiPolygon、GeometryCollection 等几何对象的统一坐标转换。
     */
    private static class CoordinateTransformFilter implements CoordinateSequenceFilter {

        /**
         * 单点坐标转换函数。
         */
        private final CoordinateTransformer transformer;

        /**
         * 构造坐标转换过滤器。
         *
         * @param transformer 单点坐标转换函数
         */
        private CoordinateTransformFilter(CoordinateTransformer transformer) {
            this.transformer = transformer;
        }

        /**
         * 转换坐标序列中的第 i 个坐标。
         *
         * @param seq 坐标序列
         * @param i   坐标索引
         */
        @Override
        public void filter(CoordinateSequence seq, int i) {
            double[] coordinate = transformer.transform(seq.getX(i), seq.getY(i));
            seq.setOrdinate(i, 0, coordinate[0]);
            seq.setOrdinate(i, 1, coordinate[1]);
        }

        /**
         * 是否提前结束过滤。
         * <p>
         * 坐标转换需要处理 Geometry 中的全部坐标，因此始终返回 false。
         *
         * @return false-继续遍历全部坐标
         */
        @Override
        public boolean isDone() {
            return false;
        }

        /**
         * 是否修改了 Geometry 坐标。
         * <p>
         * 返回 true 后，JTS 会在过滤结束后刷新 Geometry 内部缓存状态。
         *
         * @return true-坐标已被修改
         */
        @Override
        public boolean isGeometryChanged() {
            return true;
        }
    }
}
