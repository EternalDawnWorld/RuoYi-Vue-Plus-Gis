DROP TABLE if EXISTS gis_layer;
create table if not exists gis_layer
(
    id          int8          not null,
    layer_name  varchar(100)  not null,
    layer_url   varchar(1000) not null,
    remark      varchar(500),
    create_time timestamp,
    create_by   varchar(64),
    update_time timestamp,
    update_by   varchar(64),
    del_flag    int4 default 0,
    constraint gis_layer_pk primary key (id)
);

comment on table gis_layer is 'GIS图层表';
comment on column gis_layer.id is '主键';
comment on column gis_layer.layer_name is '图层名称';
comment on column gis_layer.layer_url is 'WMS服务地址';
comment on column gis_layer.remark is '备注';
comment on column gis_layer.create_time is '创建时间';
comment on column gis_layer.create_by is '创建人';
comment on column gis_layer.update_time is '更新时间';
comment on column gis_layer.update_by is '更新人';
comment on column gis_layer.del_flag is '删除标志';

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1700, 'GIS功能', 0, 6, 'gis', NULL, 1, 0, 'M', '0', '0', NULL, 'gis-earth', 'admin', now(), NULL, NULL, 'GIS功能目录');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1701, '图层管理', 1700, 1, 'layer', 'gis/layer/index', 1, 0, 'C', '0', '0', 'gis:layer:list', '#', 'admin', now(), '', NULL, 'GIS图层管理菜单');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1702, '图层查询', 1701, 1, '#', '', 1, 0, 'F', '0', '0', 'gis:layer:query', '#', 'admin', now(), '', NULL, '');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1703, '图层新增', 1701, 2, '#', '', 1, 0, 'F', '0', '0', 'gis:layer:add', '#', 'admin', now(), '', NULL, '');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1704, '图层修改', 1701, 3, '#', '', 1, 0, 'F', '0', '0', 'gis:layer:edit', '#', 'admin', now(), '', NULL, '');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1705, '图层删除', 1701, 4, '#', '', 1, 0, 'F', '0', '0', 'gis:layer:remove', '#', 'admin', now(), '', NULL, '');

-- ----------------------------
-- Table structure for gis_data_transport_railway
-- ----------------------------
DROP TABLE IF EXISTS "public"."gis_data_transport_railway";
CREATE TABLE "public"."gis_data_transport_railway" (
  "id" int4 NOT NULL,
  "geom" geometry(MULTILINESTRING, 4326),
  "osm_id" varchar(10) COLLATE "pg_catalog"."default",
  "code" int4,
  "fclass" varchar(28) COLLATE "pg_catalog"."default",
  "name" varchar(100) COLLATE "pg_catalog"."default",
  "layer" int8,
  "bridge" varchar(1) COLLATE "pg_catalog"."default",
  "tunnel" varchar(1) COLLATE "pg_catalog"."default"
)
;
COMMENT ON TABLE "public"."gis_data_transport_railway" IS '铁路轨道表';

-- ----------------------------
-- Indexes structure for table gis_data_transport_railway
-- ----------------------------
CREATE INDEX "sidx_gis_data_transport_railway_geom" ON "public"."gis_data_transport_railway" USING gist (
  "geom" "public"."gist_geometry_ops_2d"
);

-- ----------------------------
-- Primary Key structure for table gis_data_transport_railway
-- ----------------------------
ALTER TABLE "public"."gis_data_transport_railway" ADD CONSTRAINT "gis_data_transport_railway_pkey" PRIMARY KEY ("id");

-- ----------------------------
-- Table structure for gis_data_hydro_water_area
-- ----------------------------
DROP TABLE IF EXISTS "public"."gis_data_hydro_water_area";
CREATE TABLE "public"."gis_data_hydro_water_area" (
  "id" int4 NOT NULL,
  "geom" geometry(MULTIPOLYGON, 4326),
  "osm_id" varchar(10) COLLATE "pg_catalog"."default",
  "code" int4,
  "fclass" varchar(28) COLLATE "pg_catalog"."default",
  "name" varchar(100) COLLATE "pg_catalog"."default"
)
;
COMMENT ON TABLE "public"."gis_data_hydro_water_area" IS '水域表';

-- ----------------------------
-- Indexes structure for table gis_data_hydro_water_area
-- ----------------------------
CREATE INDEX "sidx_gis_data_hydro_water_area_geom" ON "public"."gis_data_hydro_water_area" USING gist (
  "geom" "public"."gist_geometry_ops_2d"
);

-- ----------------------------
-- Primary Key structure for table gis_data_hydro_water_area
-- ----------------------------
ALTER TABLE "public"."gis_data_hydro_water_area" ADD CONSTRAINT "gis_data_hydro_water_area_pkey" PRIMARY KEY ("id");

DROP TABLE if EXISTS gis_compute_center_planning;
create table if not exists gis_compute_center_planning
(
    id              int8         not null,
    task_name       varchar(100) not null,
    geom            geometry(Geometry, 4326),
    file_name       varchar(255),
    analysis_status varchar(1) default '0',
    conclusion      varchar(500),
    remark          varchar(500),
    create_time     timestamp,
    create_by       varchar(64),
    update_time     timestamp,
    update_by       varchar(64),
    del_flag        int4       default 0,
    constraint gis_compute_center_planning_pk primary key (id)
);

comment on table gis_compute_center_planning is '算力中心规划表';
comment on column gis_compute_center_planning.id is '主键';
comment on column gis_compute_center_planning.task_name is '任务名称';
comment on column gis_compute_center_planning.geom is '空间信息';
comment on column gis_compute_center_planning.file_name is '压缩文件名';
comment on column gis_compute_center_planning.analysis_status is '分析状态（0待分析 1分析中 2分析成功 3分析失败）';
comment on column gis_compute_center_planning.conclusion is '结论';
comment on column gis_compute_center_planning.remark is '备注';
comment on column gis_compute_center_planning.create_time is '创建时间';
comment on column gis_compute_center_planning.create_by is '创建人';
comment on column gis_compute_center_planning.update_time is '更新时间';
comment on column gis_compute_center_planning.update_by is '更新人';
comment on column gis_compute_center_planning.del_flag is '删除标志';

-- 空间索引，配合 gis_data_transport_railway 的 GIST 索引加速相交分析
CREATE INDEX "sidx_gis_compute_center_planning_geom" ON gis_compute_center_planning USING gist ("geom");

-- 菜单：挂在 GIS功能(1700) 目录下
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1710, '算力中心规划', 1700, 2, 'planning', 'gis/planning/index', 1, 0, 'C', '0', '0', 'gis:planning:list', '#', 'admin', now(), '', NULL, '算力中心规划分析任务菜单');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1711, '规划查询', 1710, 1, '#', '', 1, 0, 'F', '0', '0', 'gis:planning:query', '#', 'admin', now(), '', NULL, '');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1712, '规划新增', 1710, 2, '#', '', 1, 0, 'F', '0', '0', 'gis:planning:add', '#', 'admin', now(), '', NULL, '');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1713, '规划修改', 1710, 3, '#', '', 1, 0, 'F', '0', '0', 'gis:planning:edit', '#', 'admin', now(), '', NULL, '');
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES (1714, '规划删除', 1710, 4, '#', '', 1, 0, 'F', '0', '0', 'gis:planning:remove', '#', 'admin', now(), '', NULL, '');
