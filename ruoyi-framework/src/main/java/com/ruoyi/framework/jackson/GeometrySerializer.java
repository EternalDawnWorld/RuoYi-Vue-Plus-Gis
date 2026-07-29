package com.ruoyi.framework.jackson;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.ruoyi.common.constant.GisConstants;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.WKTWriter;

import java.io.IOException;

/**
 * Geometry 序列化器 - 将 Geometry 对象序列化为 WKT 字符串
 *
 * @author EternalDawnWorld
 */
public class GeometrySerializer extends JsonSerializer<Geometry> {

    private static final String EWKT_SRID_PREFIX = "SRID=";

    private static final ThreadLocal<WKTWriter> WKT_WRITER = ThreadLocal.withInitial(WKTWriter::new);

    @Override
    public void serialize(Geometry value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (value == null) {
            gen.writeNull();
        } else {
            gen.writeString(toEwkt(value));
        }
    }

    private String toEwkt(Geometry geometry) {
        int srid = geometry.getSRID() > 0 ? geometry.getSRID() : GisConstants.DEFAULT_SRID;
        return EWKT_SRID_PREFIX + srid + ";" + WKT_WRITER.get().write(geometry);
    }
}
