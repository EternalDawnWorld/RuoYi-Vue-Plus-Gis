# RuoYi-Vue-Plus-Gis  AI算力中心规划

[![RuoYi-Vue-Plus](https://img.shields.io/badge/RuoYi_Vue_Plus-4.8.3-success.svg)](https://github.com/dromara/RuoYi-Vue-Plus)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.18-blue.svg)]()
[![JDK-8](https://img.shields.io/badge/JDK-8-green.svg)]()
[![PostGIS](https://img.shields.io/badge/PostgreSQL-PostGIS-336791.svg)]()
[![JTS](https://img.shields.io/badge/JTS-1.19.0-orange.svg)]()
[![GeoTools](https://img.shields.io/badge/GeoTools-28.6-orange.svg)]()
[![OpenLayers](https://img.shields.io/badge/OpenLayers-10-1f6b75.svg)]()
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)

在 [RuoYi-Vue-Plus](https://github.com/dromara/RuoYi-Vue-Plus) 4.8.3 基础上扩展的 **GIS 业务系统**。

后端把 PostGIS 的 `geometry` 类型打通到 JTS `Geometry` 对象，前端用 OpenLayers 搭了一套可交互的地图工作台，
并在其上实现了「AI算力中心规划」的空间分析业务：上传规划范围的 Shapefile，后台异步判断它与铁路、水域等
基础设施的空间关系并给出结论。

---

## 目录

- [GIS 功能一览](#gis-功能一览)
- [空间数据链路](#空间数据链路)
- [GIS 工具类](#gis-工具类)
- [算力中心规划分析](#算力中心规划分析)
- [技术栈](#技术栈)
- [模块结构](#模块结构)
- [数据表与菜单](#数据表与菜单)
- [快速开始](#快速开始)
- [Docker 部署](#docker-部署)
- [数据来源](#数据来源)
- [致谢](#致谢)

---

## GIS 功能一览

### 地图工作台（首页）

打开系统首页即是地图，默认视野落在深圳。

| 能力 | 说明 |
|---|---|
| 底图切换 | 卫星影像（Google）与矢量底图（OpenStreetMap）互切，卫星底图叠加 CARTO 注记层 |
| 地图工具 | 经纬度定位、距离量算、面积量算、标点 / 标线 / 标面、一键清除 |
| 业务图层 | 勾选加载 GeoServer 发布的 WMS 图层，可多图层叠加 |
| 要素属性 | 鼠标悬停业务图层触发 WMS `GetFeatureInfo`，气泡展示要素属性 |
| 状态栏 | 实时经纬度、当前层级、比例尺、全屏 |

### 算力中心规划

| 能力 | 说明 |
|---|---|
| SHP 上传 | 上传 Shapefile ZIP 压缩包，前端解析并渲染到地图，上传前校验压缩包完整性（.shp 与同名 .dbf） |
| 范围定位 | 一键缩放到规划范围 |
| 创建分析任务 | 输入任务名即可建任务，接口立即返回，空间分析在后端异步进行 |
| 任务管理 | 任务列表查看分析状态与结论，支持定位到地图、重新分析、删除；有未完成任务时列表自动轮询刷新 |

### 图层管理

GeoServer WMS 图层地址的增删改查，配置后即可在地图工作台的图层面板中勾选加载。

---

## 空间数据链路

Geometry 在系统中的流转是全自动的，业务代码里直接声明 `org.locationtech.jts.geom.Geometry` 字段即可。

```
                  GeometryTypeHandler                 GeometrySerializer
PostGIS geometry <────────────────────> JTS Geometry <──────────────────> JSON (EWKT 字符串)
  (EWKB / WKT / byte[])                                GeometryDeserializer
```

| 环节 | 实现 | 位置 |
|---|---|---|
| 数据库 ↔ Java | `GeometryTypeHandler`，兼容 PostGIS 返回的 EWKB 十六进制、WKT、`bytea` 三种形态，写入时输出 EWKT | `ruoyi-framework/handler/` |
| Java ↔ JSON | `GeometrySerializer` / `GeometryDeserializer`，JSON 中以 `SRID=4326;POLYGON((...))` 形式的 EWKT 字符串表示 | `ruoyi-framework/jackson/` |
| 全局注册 | `JacksonConfig` 注册序列化器，`MybatisPlusConfig` 以 Bean 形式注册 TypeHandler | `ruoyi-framework/config/` |

实体写法：

```java
@TableName("gis_compute_center_planning")
public class GisComputeCenterPlanning extends BaseEntity {
    @TableId(value = "id")
    private Long id;
    /** 直接声明 JTS 类型，存取与序列化都不用额外处理 */
    private Geometry geom;
}
```

**SRID 约定**：全库统一 `EPSG:4326`（`GisConstants.DEFAULT_SRID`）。数据库中未携带 SRID 的几何，
读取时会自动补上 4326；米制计算统一在 `EPSG:4546`（CGCS2000 3 度带，中央经线 114°E）下进行。

---

## GIS 工具类

位于 `ruoyi-gis/src/main/java/com/ruoyi/gis/utils/`。

### CoordinateTransformUtil —— WGS84 ↔ GCJ02

处理坐标系转换。支持坐标对、`Geometry`、GeoJSON 字符串三种入参，以及批量转换。

```java
double[] gcj = CoordinateTransformUtil.wgs84ToGcj02(114.0579, 22.5431);
Geometry wgs = CoordinateTransformUtil.gcj02ToWgs84Exact(gcjGeometry);  // 迭代逼近，精度更高
```

### GeometryFormatUtil —— GeoJSON / WKT / JTS 互转

支持 Geometry、Feature、FeatureCollection 三种 GeoJSON 结构，可指定输出小数位。

```java
Geometry geom = GeometryFormatUtil.wktToGeometry("POINT (114.0579 22.5431)", 4326);
String geoJson = GeometryFormatUtil.geometryToGeoJson(geom, 7);
```

### GeometrySpatialUtil —— 米制空间计算

先投影到 `EPSG:4546` 再计算，避免直接在经纬度上算面积/缓冲导致的量纲错误。

```java
double squareMeters = GeometrySpatialUtil.getArea(geom);           // 面积（平方米）
Geometry buffer = GeometrySpatialUtil.getBuffer(geom, 2500D);      // 2.5 公里缓冲区，返回原 SRID
```

### TiandituZoomUtil —— 天地图层级与比例尺

给定几何范围，反推能完整显示它的最高天地图层级（1–18）及对应比例尺、分辨率。

```java
TiandituZoomUtil.ScaleLevel level = TiandituZoomUtil.calculateScaleLevel(geom);
```

---

## 算力中心规划分析

### 业务流程

```
前端上传 SHP ZIP ──解析渲染──> 地图
        │
        └─点击「分析」，输入任务名
                  │
                  ▼
   POST /gis/planning  ──落库(状态=待分析)──> 立即返回「创建成功」
                  │
                  └─@Async 异步线程
                        │
                        ├─ 状态置为「分析中」（带抢占，避免重复执行）
                        ├─ 逐条执行分析规则
                        └─ 回写「分析成功」+ 结论 / 「分析失败」+ 原因
```

前端提交的 `geom` 是 WKT 字符串：图层内多个要素会先合并（同类型合成 `Multi*`，混合类型退化为
`GeometryCollection`），统一降为二维并压缩坐标精度后再上传。

### 分析规则：加一张表只改一行

分析项由 `PlanningAnalysisRule` 枚举驱动，一个常量对应一张待比对的空间数据表：

```java
public enum PlanningAnalysisRule {
    /** 铁路：规划范围与铁路直接相交 */
    RAILWAY("gis_data_transport_railway", "铁路", 0D),
    /** 水域：规划范围与水域 2.5 公里缓冲区相交 */
    WATER_AREA("gis_data_hydro_water_area", "水域", 2500D);
    // 表名、要素名、缓冲距离(米，0 表示不缓冲)
}
```

后续要加「与高速公路 1 公里范围内是否相交」，只需追加一行：

```java
HIGHWAY("gis_data_transport_highway", "高速公路", 1000D);
```

分析流程、Mapper、Service 都不用动。唯一约定：目标表需具备 `geom`（几何列）与 `name`（名称列）。

配套的 `GisSpatialAnalysisMapper` 是通用的，表名由枚举注入：

```sql
SELECT count(1) FROM ${tableName} t
WHERE t.geom IS NOT NULL AND ST_Intersects(t.geom, ST_GeomFromText(#{wkt}, #{srid}))
```

---

## 技术栈

### 后端

| 分类 | 选型 |
|---|---|
| 基础框架 | Spring Boot 2.7.18 / JDK 8 |
| 空间数据库 | PostgreSQL + PostGIS |
| 空间计算 | JTS 1.19.0、GeoTools 28.6（含 `gt-epsg-hsql`、`gt-shapefile`、`gt-geojson`、`gt-jdbc-postgis`） |
| ORM | MyBatis-Plus 3.5.4 + dynamic-datasource，雪花 ID，逻辑删除 |
| 认证授权 | Sa-Token 1.37.0 + JWT |
| Web 容器 | Undertow |
| 缓存 | Redis + Redisson 3.20.1 |
| 工具库 | Hutool 5.8.44 |
| 接口文档 | SpringDoc OpenAPI |

### 前端

| 分类 | 选型 |
|---|---|
| 框架 | Vue 3.2.45 + Vite 3.2.3 + Pinia |
| UI | Element Plus 2.2.27 |
| 地图引擎 | OpenLayers 10 |
| Shapefile 解析 | shpjs 6.2（浏览器端直接解析 ZIP） |

---
## 快速开始

### 环境要求

- JDK 8+
- Maven 3.6+
- PostgreSQL 12+，需安装 **PostGIS 扩展**
- Redis 5+
- Node.js 16+（前端）
- GeoServer（可选，业务 WMS 图层需要）

### 1. 初始化数据库

```bash
# 建库后先启用 PostGIS
psql -d ruoyi-gis -c "CREATE EXTENSION IF NOT EXISTS postgis;"

# 框架基础表
psql -d ruoyi-gis -f script/sql/postgres/postgres_ry_vue_4.X.sql
# GIS 业务表与菜单
psql -d ruoyi-gis -f script/sql/postgres/GIS_business_table.sql
```

铁路、水域两张表的数据需自行导入，来源见 [数据来源](#数据来源)。推荐用 `shp2pgsql` 或 QGIS 导入：

```bash
shp2pgsql -s 4326 -I railway.shp public.gis_data_transport_railway | psql -d ruoyi-gis
```

### 2. 修改配置

编辑 `ruoyi-admin/src/main/resources/application-dev.yml`，改数据源与 Redis 连接信息。

### 3. 启动后端

```bash
mvn clean install
cd ruoyi-admin && mvn spring-boot:run
```

### 4. 启动前端

```bash
cd ruoyi-ui-vue3
npm install
npm run dev
```

### 访问地址

| 服务 | 地址 |
|---|---|
| 后端 | http://localhost:8080 |
| 接口文档 | http://localhost:8080/doc.html |
| 前端 | http://localhost:80 |

---

## Docker 部署

`docker/` 目录提供了挂载式部署方案：jar 包与配置都在宿主机上，换 jar 或改配置都**不需要重新构建镜像**。

```
docker/
├── docker-compose.yml
├── jar/ruoyi-admin.jar          程序包（部署时放进来）
├── config/application-prod.yml  部署环境配置，覆盖 jar 内同名文件
└── logs/                        日志输出
```

```bash
# 打包
mvn clean package -P prod -DskipTests
cp ruoyi-admin/target/ruoyi-admin.jar docker/jar/

# 改连接信息
vi docker/config/application-prod.yml

# 启动
cd docker && docker compose up -d
```

之后换 jar 或改配置，`docker compose restart` 即可。

外置配置走 `-Dspring.config.additional-location`，是**叠加**而非替换，
所以 `application-prod.yml` 里只写数据源、Redis 这类环境相关项，其余继续沿用 jar 内的默认配置。

---

## 数据来源

项目中的基础地理数据来自以下公开数据源：

- **[POI86](https://www.poi86.com/)** —— 全国行政区划边界与 POI 数据
- **[OpenInfraMap](https://openinframap.org/)** —— 基于 OpenStreetMap 的基础设施数据

---

## 致谢

本项目基于 **[RuoYi-Vue-Plus](https://github.com/dromara/RuoYi-Vue-Plus)** 二次开发。

- 原项目地址：https://github.com/dromara/RuoYi-Vue-Plus

---

## 开源协议

[MIT License](./LICENSE)
