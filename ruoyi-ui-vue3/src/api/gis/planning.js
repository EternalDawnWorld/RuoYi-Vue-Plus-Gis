import request from '@/utils/request'

// 查询算力中心规划任务列表
export function listPlanning(query) {
  return request({
    url: '/gis/planning/list',
    method: 'get',
    params: query
  })
}

// 查询算力中心规划任务详细（含空间信息 WKT）
export function getPlanning(id) {
  return request({
    url: '/gis/planning/' + id,
    method: 'get'
  })
}

// 创建算力中心规划分析任务
export function addPlanning(data) {
  return request({
    url: '/gis/planning',
    method: 'post',
    data: data
  })
}

// 修改算力中心规划任务
export function updatePlanning(data) {
  return request({
    url: '/gis/planning',
    method: 'put',
    data: data
  })
}

// 重新发起分析
export function reanalyzePlanning(id) {
  return request({
    url: '/gis/planning/reanalyze/' + id,
    method: 'put'
  })
}

// 删除算力中心规划任务
export function delPlanning(id) {
  return request({
    url: '/gis/planning/' + id,
    method: 'delete'
  })
}
