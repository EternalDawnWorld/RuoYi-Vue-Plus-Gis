package com.ruoyi.gis.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.constant.GisConstants;
import org.geotools.feature.FeatureIterator;
import org.geotools.geojson.feature.FeatureJSON;
import org.geotools.geojson.geom.GeometryJSON;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryCollection;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.locationtech.jts.io.ParseException;
import org.locationtech.jts.io.WKTReader;
import org.opengis.feature.simple.SimpleFeature;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * GeoJSON 字符串转 JTS Geometry 工具类。
 * <p>
 * 基于 GeoTools 的 GeometryJSON / FeatureJSON，支持 Geometry、Feature、FeatureCollection。
 *
 * @author EternalDawnWorld
 */
public class GeometryFormatUtil {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String EWKT_SRID_PREFIX = "SRID=";

    /**
     * Geometry 转 GeoJSON 时默认保留的小数位数。
     */
    private static final int DEFAULT_DECIMALS = 15;

    private GeometryFormatUtil() {
        // 私有构造函数，防止实例化
    }

    /**
     * 将 GeoJSON 字符串转换为 JTS Geometry，SRID 默认为 4326。
     *
     * @param geoJson GeoJSON 字符串
     * @return JTS Geometry 对象
     */
    public static Geometry geoJsonToGeometry(String geoJson) {
        return geoJsonToGeometry(geoJson, GisConstants.DEFAULT_SRID);
    }

    /**
     * 将 GeoJSON 字符串转换为 JTS Geometry，并设置指定 SRID。
     *
     * @param geoJson GeoJSON 字符串
     * @param srid     坐标系 SRID
     * @return JTS Geometry 对象
     */
    public static Geometry geoJsonToGeometry(String geoJson, int srid) {
        if (geoJson == null || geoJson.trim().isEmpty()) {
            throw new IllegalArgumentException("geoJson 不能为空");
        }
        if (srid < 0) {
            throw new IllegalArgumentException("srid 不能小于 0");
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(geoJson);
            Geometry geometry = parseGeometry(geoJson, root, srid);
            if (geometry == null) {
                throw new IllegalArgumentException("geoJson 未包含有效 Geometry");
            }
            setSrid(geometry, srid);
            return geometry;
        } catch (IOException e) {
            throw new IllegalArgumentException("geoJson 不是有效的 JSON", e);
        }
    }

    /**
     * 将 JTS Geometry 对象转换为 GeoJSON 字符串，默认保留 15 位小数。
     *
     * @param geometry JTS Geometry 对象
     * @return GeoJSON 字符串
     */
    public static String geometryToGeoJson(Geometry geometry) {
        return geometryToGeoJson(geometry, DEFAULT_DECIMALS);
    }

    /**
     * 将 JTS Geometry 对象转换为 GeoJSON 字符串。
     *
     * @param geometry JTS Geometry 对象
     * @param decimals 坐标小数位数
     * @return GeoJSON 字符串
     */
    public static String geometryToGeoJson(Geometry geometry, int decimals) {
        if (geometry == null) {
            throw new IllegalArgumentException("geometry 不能为空");
        }
        if (decimals < 0) {
            throw new IllegalArgumentException("decimals 不能小于 0");
        }
        try {
            StringWriter writer = new StringWriter();
            new GeometryJSON(decimals).write(geometry, writer);
            return writer.toString();
        } catch (IOException e) {
            throw new IllegalArgumentException("geometry 转换 GeoJSON 失败", e);
        }
    }

    /**
     * 将 WKT/EWKT 字符串转换为 JTS Geometry，SRID 默认为 4326。
     * <p>
     * 输入 EWKT 时优先使用 EWKT 中声明的 SRID，例如：SRID=3857;POINT(0 0)。
     *
     * @param wkt WKT/EWKT 字符串
     * @return JTS Geometry 对象
     */
    public static Geometry wktToGeometry(String wkt) {
        return wktToGeometry(wkt, GisConstants.DEFAULT_SRID);
    }

    /**
     * 将 WKT/EWKT 字符串转换为 JTS Geometry，并设置指定 SRID。
     * <p>
     * 输入 EWKT 时优先使用 EWKT 中声明的 SRID，例如：SRID=3857;POINT(0 0)。
     *
     * @param wkt  WKT/EWKT 字符串
     * @param srid 坐标系 SRID
     * @return JTS Geometry 对象
     */
    public static Geometry wktToGeometry(String wkt, int srid) {
        if (wkt == null || wkt.trim().isEmpty()) {
            throw new IllegalArgumentException("wkt 不能为空");
        }
        if (srid < 0) {
            throw new IllegalArgumentException("srid 不能小于 0");
        }
        try {
            WktParseResult parseResult = parseWktText(wkt.trim(), srid);
            Geometry geometry = new WKTReader().read(parseResult.wkt);
            setSrid(geometry, parseResult.srid);
            return geometry;
        } catch (ParseException e) {
            throw new IllegalArgumentException("wkt 不是有效的 WKT/EWKT", e);
        }
    }

    /**
     * 将 WKT/EWKT 字符串转换为 GeoJSON 字符串，默认保留 15 位小数。
     *
     * @param wkt WKT/EWKT 字符串
     * @return GeoJSON 字符串
     */
    public static String wktToGeoJson(String wkt) {
        return wktToGeoJson(wkt, DEFAULT_DECIMALS);
    }

    /**
     * 将 WKT/EWKT 字符串转换为 GeoJSON 字符串。
     *
     * @param wkt      WKT/EWKT 字符串
     * @param decimals 坐标小数位数
     * @return GeoJSON 字符串
     */
    public static String wktToGeoJson(String wkt, int decimals) {
        return geometryToGeoJson(wktToGeometry(wkt), decimals);
    }

    private static WktParseResult parseWktText(String wkt, int defaultSrid) {
        if (!startsWithIgnoreCase(wkt, EWKT_SRID_PREFIX)) {
            return new WktParseResult(wkt, defaultSrid);
        }

        int separatorIndex = wkt.indexOf(';');
        if (separatorIndex <= EWKT_SRID_PREFIX.length()) {
            throw new IllegalArgumentException("ewkt 缺少有效 SRID 或 WKT 内容");
        }

        int srid;
        try {
            srid = Integer.parseInt(wkt.substring(EWKT_SRID_PREFIX.length(), separatorIndex).trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ewkt SRID 不是有效数字", e);
        }
        if (srid < 0) {
            throw new IllegalArgumentException("ewkt SRID 不能小于 0");
        }

        String geometryText = wkt.substring(separatorIndex + 1).trim();
        if (geometryText.isEmpty()) {
            throw new IllegalArgumentException("ewkt 缺少 WKT 内容");
        }
        return new WktParseResult(geometryText, srid);
    }

    private static boolean startsWithIgnoreCase(String value, String prefix) {
        return value.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private static Geometry parseGeometry(String geoJson, JsonNode root, int srid) throws IOException {
        String type = root.path("type").asText("");
        if ("Feature".equalsIgnoreCase(type)) {
            return readFeatureGeometry(geoJson);
        }
        if ("FeatureCollection".equalsIgnoreCase(type)) {
            return readFeatureCollectionGeometry(geoJson, srid);
        }
        return new GeometryJSON().read(new StringReader(geoJson));
    }

    private static Geometry readFeatureGeometry(String geoJson) throws IOException {
        SimpleFeature feature = new FeatureJSON(new GeometryJSON()).readFeature(new StringReader(geoJson));
        Object geometry = feature == null ? null : feature.getDefaultGeometry();
        if (geometry instanceof Geometry) {
            return (Geometry) geometry;
        }
        throw new IllegalArgumentException("Feature 未包含有效 Geometry");
    }

    private static Geometry readFeatureCollectionGeometry(String geoJson, int srid) throws IOException {
        List<Geometry> geometries = new ArrayList<>();
        FeatureIterator<SimpleFeature> features =
            new FeatureJSON(new GeometryJSON()).streamFeatureCollection(new StringReader(geoJson));
        try {
            while (features.hasNext()) {
                Object geometry = features.next().getDefaultGeometry();
                if (geometry instanceof Geometry && !((Geometry) geometry).isEmpty()) {
                    geometries.add((Geometry) geometry);
                }
            }
        } finally {
            features.close();
        }

        GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), srid);
        if (geometries.isEmpty()) {
            return geometryFactory.createGeometryCollection(new Geometry[0]);
        }
        if (geometries.size() == 1) {
            return geometries.get(0);
        }
        return geometryFactory.createGeometryCollection(geometries.toArray(new Geometry[0]));
    }

    private static void setSrid(Geometry geometry, int srid) {
        geometry.setSRID(srid);
        if (geometry instanceof GeometryCollection) {
            for (int i = 0; i < geometry.getNumGeometries(); i++) {
                setSrid(geometry.getGeometryN(i), srid);
            }
        }
    }

    private static class WktParseResult {

        private final String wkt;

        private final int srid;

        private WktParseResult(String wkt, int srid) {
            this.wkt = wkt;
            this.srid = srid;
        }
    }
}
