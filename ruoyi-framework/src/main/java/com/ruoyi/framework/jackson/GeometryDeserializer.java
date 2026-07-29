package com.ruoyi.framework.jackson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.ruoyi.common.constant.GisConstants;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryCollection;
import org.locationtech.jts.io.ParseException;
import org.locationtech.jts.io.WKTReader;

import java.io.IOException;

/**
 * Geometry 反序列化器 - 将 WKT 字符串反序列化为 Geometry 对象
 *
 * @author EternalDawnWorld
 */
public class GeometryDeserializer extends JsonDeserializer<Geometry> {

    private static final String EWKT_SRID_PREFIX = "SRID=";

    private static final ThreadLocal<WKTReader> WKT_READER = ThreadLocal.withInitial(WKTReader::new);

    @Override
    public Geometry deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String wkt = p.getText();
        if (wkt == null || wkt.trim().isEmpty()) {
            return null;
        }
        try {
            WktParseResult parseResult = parseWktText(wkt.trim());
            Geometry geometry = WKT_READER.get().read(parseResult.wkt);
            setSrid(geometry, parseResult.srid > 0 ? parseResult.srid : GisConstants.DEFAULT_SRID);
            return geometry;
        } catch (ParseException e) {
            throw new IOException("Invalid WKT/EWKT format: " + wkt, e);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid WKT/EWKT format: " + wkt, e);
        }
    }

    private static WktParseResult parseWktText(String wkt) {
        if (!startsWithIgnoreCase(wkt, EWKT_SRID_PREFIX)) {
            return new WktParseResult(wkt, GisConstants.DEFAULT_SRID);
        }

        int separatorIndex = wkt.indexOf(';');
        if (separatorIndex <= EWKT_SRID_PREFIX.length()) {
            throw new IllegalArgumentException("EWKT 缺少有效 SRID 或 WKT 内容");
        }

        int srid;
        try {
            srid = Integer.parseInt(wkt.substring(EWKT_SRID_PREFIX.length(), separatorIndex).trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("EWKT SRID 不是有效数字", e);
        }
        if (srid < 0) {
            throw new IllegalArgumentException("EWKT SRID 不能小于 0");
        }

        String geometryText = wkt.substring(separatorIndex + 1).trim();
        if (geometryText.isEmpty()) {
            throw new IllegalArgumentException("EWKT 缺少 WKT 内容");
        }
        return new WktParseResult(geometryText, srid);
    }

    private static boolean startsWithIgnoreCase(String value, String prefix) {
        return value.regionMatches(true, 0, prefix, 0, prefix.length());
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
