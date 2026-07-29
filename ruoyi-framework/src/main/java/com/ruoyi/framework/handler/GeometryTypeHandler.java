package com.ruoyi.framework.handler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;
import com.ruoyi.common.constant.GisConstants;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryCollection;
import org.locationtech.jts.io.ParseException;
import org.locationtech.jts.io.WKBReader;
import org.locationtech.jts.io.WKTReader;
import org.locationtech.jts.io.WKTWriter;
import org.postgresql.util.PGobject;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * MyBatis TypeHandler for PostgreSQL Geometry type to JTS Geometry
 * 处理 PostgreSQL 的 geometry 类型与 JTS Geometry 对象之间的转换
 *
 * @author EternalDawnWorld
 */
@MappedTypes({Geometry.class})
@MappedJdbcTypes(value = JdbcType.OTHER, includeNullJdbcType = true)
public class GeometryTypeHandler extends BaseTypeHandler<Geometry> {

    private static final String GEOMETRY_TYPE = "geometry";

    private static final String EWKT_SRID_PREFIX = "SRID=";

    private static final String BYTEA_HEX_PREFIX = "\\x";

    private static final String HEX_PREFIX = "0x";

    private static final int MAX_VALUE_LENGTH_IN_ERROR = 128;

    private static final ThreadLocal<WKBReader> WKB_READER = ThreadLocal.withInitial(WKBReader::new);

    private static final ThreadLocal<WKTReader> WKT_READER = ThreadLocal.withInitial(WKTReader::new);

    private static final ThreadLocal<WKTWriter> WKT_WRITER = ThreadLocal.withInitial(WKTWriter::new);

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, Geometry parameter, JdbcType jdbcType) throws SQLException {
        try {
            PGobject pgObject = new PGobject();
            pgObject.setType(GEOMETRY_TYPE);
            pgObject.setValue(toDatabaseValue(parameter));
            ps.setObject(i, pgObject);
        } catch (Exception e) {
            throw new SQLException("Geometry 转 PostgreSQL geometry 失败", e);
        }
    }

    @Override
    public Geometry getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toGeometry(rs.getObject(columnName));
    }

    @Override
    public Geometry getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toGeometry(rs.getObject(columnIndex));
    }

    @Override
    public Geometry getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toGeometry(cs.getObject(columnIndex));
    }

    /**
     * 将数据库对象转换为 JTS Geometry
     *
     * @param object 数据库对象
     * @return JTS Geometry 对象
     * @throws SQLException SQL异常
     */
    private Geometry toGeometry(Object object) throws SQLException {
        if (object == null) {
            return null;
        }

        if (object instanceof PGobject) {
            return toGeometry(((PGobject) object).getValue());
        }
        if (object instanceof String) {
            return readGeometryText((String) object);
        }
        if (object instanceof byte[]) {
            return readWkb((byte[]) object);
        }

        throw new SQLException("不支持的 geometry 数据类型: " + object.getClass().getName());
    }

    /**
     * 转换为 PostGIS 可识别的 EWKT。Geometry 设置了 SRID 时保留 SRID，未设置时使用普通 WKT。
     *
     * @param geometry JTS Geometry 对象
     * @return EWKT 或 WKT 字符串
     */
    private String toDatabaseValue(Geometry geometry) {
        String wkt = WKT_WRITER.get().write(geometry);
        int srid = geometry.getSRID();
        if (srid > 0) {
            return EWKT_SRID_PREFIX + srid + ";" + wkt;
        }
        return wkt;
    }

    private Geometry readGeometryText(String value) throws SQLException {
        if (value == null) {
            return null;
        }

        String text = value.trim();
        if (text.isEmpty()) {
            return null;
        }

        try {
            if (startsWithIgnoreCase(text, EWKT_SRID_PREFIX)) {
                return readEwkt(text);
            }

            String hex = normalizeHexValue(text);
            if (isHexWkb(hex)) {
                return readWkb(WKBReader.hexToBytes(hex));
            }

            return readWkt(text);
        } catch (ParseException e) {
            throw new SQLException("geometry 数据解析失败: " + abbreviate(text), e);
        } catch (IllegalArgumentException e) {
            throw new SQLException("geometry 数据格式无效: " + abbreviate(text), e);
        }
    }

    private Geometry readEwkt(String ewkt) throws ParseException, SQLException {
        int separatorIndex = ewkt.indexOf(';');
        if (separatorIndex <= EWKT_SRID_PREFIX.length()) {
            throw new SQLException("EWKT 缺少有效 SRID 或 WKT 内容: " + abbreviate(ewkt));
        }

        int srid;
        try {
            srid = Integer.parseInt(ewkt.substring(EWKT_SRID_PREFIX.length(), separatorIndex));
        } catch (NumberFormatException e) {
            throw new SQLException("EWKT SRID 不是有效数字: " + abbreviate(ewkt), e);
        }
        if (srid < 0) {
            throw new SQLException("EWKT SRID 不能小于 0: " + srid);
        }

        String wkt = ewkt.substring(separatorIndex + 1).trim();
        if (wkt.isEmpty()) {
            throw new SQLException("EWKT 缺少 WKT 内容: " + abbreviate(ewkt));
        }

        return setSridIfAbsent(readWkt(wkt), srid);
    }

    private Geometry readWkt(String wkt) throws ParseException {
        return setSridIfAbsent(WKT_READER.get().read(wkt));
    }

    private Geometry readWkb(byte[] wkb) throws SQLException {
        try {
            return setSridIfAbsent(WKB_READER.get().read(wkb));
        } catch (ParseException e) {
            throw new SQLException("WKB/EWKB geometry 数据解析失败", e);
        }
    }

    private static String normalizeHexValue(String value) {
        if (startsWithIgnoreCase(value, BYTEA_HEX_PREFIX) || startsWithIgnoreCase(value, HEX_PREFIX)) {
            return value.substring(2);
        }
        return value;
    }

    private static boolean isHexWkb(String value) {
        if (value.length() < 2 || value.length() % 2 != 0) {
            return false;
        }
        String byteOrder = value.substring(0, 2);
        if (!"00".equals(byteOrder) && !"01".equals(byteOrder)) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.digit(value.charAt(i), 16) < 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean startsWithIgnoreCase(String value, String prefix) {
        return value.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private static String abbreviate(String value) {
        if (value == null || value.length() <= MAX_VALUE_LENGTH_IN_ERROR) {
            return value;
        }
        return value.substring(0, MAX_VALUE_LENGTH_IN_ERROR) + "...";
    }

    private static Geometry setSridIfAbsent(Geometry geometry) {
        return setSridIfAbsent(geometry, geometry.getSRID());
    }

    private static Geometry setSridIfAbsent(Geometry geometry, int srid) {
        setSrid(geometry, srid > 0 ? srid : GisConstants.DEFAULT_SRID);
        return geometry;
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
