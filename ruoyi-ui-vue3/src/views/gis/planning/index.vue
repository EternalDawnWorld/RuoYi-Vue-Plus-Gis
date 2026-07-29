<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="任务名称" prop="taskName">
        <el-input
          v-model="queryParams.taskName"
          placeholder="请输入任务名称"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="压缩文件名" prop="fileName">
        <el-input
          v-model="queryParams.fileName"
          placeholder="请输入压缩文件名"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="分析状态" prop="analysisStatus">
        <el-select v-model="queryParams.analysisStatus" placeholder="请选择分析状态" clearable style="width: 160px">
          <el-option
            v-for="item in analysisStatusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="创建时间">
        <el-date-picker
          v-model="daterangeCreateTime"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['gis:planning:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-alert
          v-if="pendingCount > 0"
          :title="`${pendingCount} 个任务分析中，列表将自动刷新`"
          type="info"
          :closable="false"
          show-icon
        />
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="planningList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="任务名称" align="center" prop="taskName" min-width="160" :show-overflow-tooltip="true" />
      <el-table-column label="压缩文件名" align="center" prop="fileName" min-width="180" :show-overflow-tooltip="true" />
      <el-table-column label="分析状态" align="center" prop="analysisStatus" width="110">
        <template #default="scope">
          <el-tag :type="statusTagType(scope.row.analysisStatus)">{{ statusLabel(scope.row.analysisStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="结论" align="left" prop="conclusion" min-width="280" :show-overflow-tooltip="true" />
      <el-table-column label="备注" align="left" prop="remark" min-width="140" :show-overflow-tooltip="true" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="250" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="Position"
            @click="handleLocate(scope.row)"
            v-hasPermi="['gis:planning:query']"
          >定位</el-button>
          <el-button
            link
            type="primary"
            icon="Refresh"
            :disabled="scope.row.analysisStatus === STATUS_ANALYZING"
            @click="handleReanalyze(scope.row)"
            v-hasPermi="['gis:planning:edit']"
          >重新分析</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['gis:planning:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script setup name="GisPlanning">
import { listPlanning, delPlanning, reanalyzePlanning } from "@/api/gis/planning";

const { proxy } = getCurrentInstance();
const router = useRouter();

/** 待分析 */
const STATUS_WAITING = "0";
/** 分析中 */
const STATUS_ANALYZING = "1";

const analysisStatusOptions = [
  { value: STATUS_WAITING, label: "待分析", tag: "info" },
  { value: STATUS_ANALYZING, label: "分析中", tag: "warning" },
  { value: "2", label: "分析成功", tag: "success" },
  { value: "3", label: "分析失败", tag: "danger" }
];

/** 未出结果的任务需要轮询刷新的间隔 */
const REFRESH_INTERVAL = 5000;

const planningList = ref([]);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const multiple = ref(true);
const total = ref(0);
const daterangeCreateTime = ref([]);
const pendingCount = ref(0);

let refreshTimer = null;

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    taskName: undefined,
    fileName: undefined,
    analysisStatus: undefined
  }
});

const { queryParams } = toRefs(data);

function statusOption(status) {
  return analysisStatusOptions.find(item => item.value === status);
}

function statusLabel(status) {
  const option = statusOption(status);
  return option ? option.label : "未知";
}

function statusTagType(status) {
  const option = statusOption(status);
  return option ? option.tag : "info";
}

/** 只要还有未出结果的任务，就定时刷新列表 */
function scheduleRefresh() {
  stopRefresh();
  if (pendingCount.value > 0) {
    refreshTimer = setTimeout(() => getList(true), REFRESH_INTERVAL);
  }
}

function stopRefresh() {
  if (refreshTimer) {
    clearTimeout(refreshTimer);
    refreshTimer = null;
  }
}

/** 查询算力中心规划任务列表 */
function getList(silent) {
  stopRefresh();
  // 分页/工具栏回调会带上事件参数，只有轮询显式传 true 时才静默刷新
  loading.value = silent !== true;
  listPlanning(proxy.addDateRange(queryParams.value, daterangeCreateTime.value, "CreateTime")).then(response => {
    planningList.value = response.rows;
    total.value = response.total;
    pendingCount.value = response.rows.filter(
      row => row.analysisStatus === STATUS_WAITING || row.analysisStatus === STATUS_ANALYZING
    ).length;
    scheduleRefresh();
  }).finally(() => {
    loading.value = false;
  });
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1;
  getList();
}

/** 重置按钮操作 */
function resetQuery() {
  daterangeCreateTime.value = [];
  proxy.resetForm("queryRef");
  handleQuery();
}

/** 选择条数 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id);
  multiple.value = !selection.length;
}

/** 定位按钮操作：跳转首页地图展示该规划范围 */
function handleLocate(row) {
  // 带上时间戳，保证连续定位同一个任务时首页也能感知到路由变化
  router.push({ path: "/index", query: { planningId: row.id, _t: Date.now() } });
}

/** 重新分析按钮操作 */
function handleReanalyze(row) {
  reanalyzePlanning(row.id).then(() => {
    proxy.$modal.msgSuccess("已重新发起分析");
    getList();
  });
}

/** 删除按钮操作 */
function handleDelete(row) {
  const deleteIds = row.id || ids.value;
  proxy.$modal.confirm('是否确认删除分析任务编号为"' + deleteIds + '"的数据项?').then(() => {
    loading.value = true;
    return delPlanning(deleteIds);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).finally(() => {
    loading.value = false;
  });
}

onBeforeUnmount(() => {
  stopRefresh();
});

getList();
</script>
