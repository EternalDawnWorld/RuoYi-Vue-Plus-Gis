package com.ruoyi.gis.utils;

import lombok.Getter;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.geom.Geometry;

/**
 * 天地图比例尺与层级计算工具类。
 * <p>
 * 输入 GeoJSON 使用经纬度坐标，默认按 1024x1024 地图视口计算可完整显示范围的最高层级。
 *
 * @author EternalDawnWorld
 */
public class TiandituZoomUtil {

    /**
     * 默认地图视口宽度，单位：像素
     */
    public static final int DEFAULT_VIEWPORT_WIDTH = 1024;

    /**
     * 默认地图视口高度，单位：像素
     */
    public static final int DEFAULT_VIEWPORT_HEIGHT = 1024;

    /**
     * 天地图常用层级范围
     */
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 18;

    /**
     * Web Mercator 投影使用的地球半径，单位：米
     */
    private static final double EARTH_RADIUS = 6378137.0;

    /**
     * Web Mercator 投影支持的最大纬度，避免极区投影结果无限大
     */
    private static final double MAX_MERCATOR_LAT = 85.05112877980659;

    /**
     * 天地图 1 级赤道处分辨率，单位：米/像素
     */
    private static final double LEVEL_ONE_RESOLUTION = 78271.51696402048;

    /**
     * 天地图 1 级比例尺分母
     */
    private static final double LEVEL_ONE_SCALE = 295829355.45453244;

    private TiandituZoomUtil() {
        // 私有构造函数，防止实例化
    }

    /**
     * 按默认 1024x1024 视口计算天地图比例尺与层级。
     *
     * @param geoJson GeoJSON 几何、Feature 或 FeatureCollection 字符串
     * @return 比例尺与层级
     */
    public static ScaleLevel calculateScaleLevel(String geoJson) {
        return calculateScaleLevel(geoJson, DEFAULT_VIEWPORT_WIDTH, DEFAULT_VIEWPORT_HEIGHT);
    }

    /**
     * 按指定视口计算天地图比例尺与层级。
     *
     * @param geoJson        GeoJSON 几何、Feature 或 FeatureCollection 字符串
     * @param viewportWidth   地图视口宽度，单位：像素
     * @param viewportHeight  地图视口高度，单位：像素
     * @return 比例尺与层级
     */
    public static ScaleLevel calculateScaleLevel(String geoJson, int viewportWidth, int viewportHeight) {
        return calculateScaleLevel(GeometryFormatUtil.geoJsonToGeometry(geoJson), viewportWidth, viewportHeight);
    }

    /**
     * 按默认 1024x1024 视口计算 JTS Geometry 对应的天地图比例尺与层级。
     *
     * @param geometry JTS Geometry 对象，经纬度坐标
     * @return 比例尺与层级
     */
    public static ScaleLevel calculateScaleLevel(Geometry geometry) {
        return calculateScaleLevel(geometry, DEFAULT_VIEWPORT_WIDTH, DEFAULT_VIEWPORT_HEIGHT);
    }

    /**
     * 按指定视口计算 JTS Geometry 对应的天地图比例尺与层级。
     *
     * @param geometry        JTS Geometry 对象，经纬度坐标
     * @param viewportWidth   地图视口宽度，单位：像素
     * @param viewportHeight  地图视口高度，单位：像素
     * @return 比例尺与层级
     */
    public static ScaleLevel calculateScaleLevel(Geometry geometry, int viewportWidth, int viewportHeight) {
        if (geometry == null || geometry.isEmpty()) {
            throw new IllegalArgumentException("geometry 不能为空");
        }
        Envelope envelope = geometry.getEnvelopeInternal();
        if (viewportWidth <= 0 || viewportHeight <= 0) {
            throw new IllegalArgumentException("地图视口宽高必须大于 0");
        }

        int level = calculateLevel(envelope, viewportWidth, viewportHeight);
        long scale = Math.round(calculateScale(level));
        return new ScaleLevel(scale, level);
    }

    /**
     * 根据天地图层级计算比例尺分母。
     *
     * @param level 天地图层级
     * @return 比例尺分母
     */
    public static double calculateScale(int level) {
        checkLevel(level);
        return LEVEL_ONE_SCALE / Math.pow(2.0, level - 1);
    }

    /**
     * 根据天地图层级计算赤道处分辨率。
     *
     * @param level 天地图层级
     * @return 分辨率，单位：米/像素
     */
    public static double calculateResolution(int level) {
        checkLevel(level);
        return LEVEL_ONE_RESOLUTION / Math.pow(2.0, level - 1);
    }

    private static int calculateLevel(Envelope envelope, int viewportWidth, int viewportHeight) {
        double width = calculateMercatorWidth(envelope.getMinX(), envelope.getMaxX());
        double height = Math.abs(toMercatorY(envelope.getMaxY()) - toMercatorY(envelope.getMinY()));

        if (width <= 0 && height <= 0) {
            return MAX_LEVEL;
        }

        double requiredResolution = Math.max(width / viewportWidth, height / viewportHeight);
        for (int level = MAX_LEVEL; level >= MIN_LEVEL; level--) {
            if (calculateResolution(level) >= requiredResolution) {
                return level;
            }
        }
        return MIN_LEVEL;
    }

    private static double calculateMercatorWidth(double minLon, double maxLon) {
        double lonSpan = maxLon - minLon;
        if (lonSpan > 180.0) {
            lonSpan = 360.0 - lonSpan;
        }
        return EARTH_RADIUS * Math.toRadians(Math.max(lonSpan, 0.0));
    }

    private static double toMercatorY(double lat) {
        double limitedLat = Math.max(-MAX_MERCATOR_LAT, Math.min(MAX_MERCATOR_LAT, lat));
        double radLat = Math.toRadians(limitedLat);
        return EARTH_RADIUS * Math.log(Math.tan(Math.PI / 4.0 + radLat / 2.0));
    }

    private static void checkLevel(int level) {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException("天地图层级必须在 " + MIN_LEVEL + " 到 " + MAX_LEVEL + " 之间");
        }
    }

    /**
     * 天地图比例尺与层级结果。
     */
    @Getter
    public static class ScaleLevel {

        /**
         * 比例尺分母，例如返回 2257 表示 1:2257
         */
        private final long scale;

        /**
         * 天地图层级
         */
        private final int level;

        public ScaleLevel(long scale, int level) {
            this.scale = scale;
            this.level = level;
        }

        @Override
        public String toString() {
            return "ScaleLevel{" +
                "scale=" + scale +
                ", level=" + level +
                '}';
        }
    }
}
