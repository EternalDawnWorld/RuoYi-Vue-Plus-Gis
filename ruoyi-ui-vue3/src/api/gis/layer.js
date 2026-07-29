import request from '@/utils/request'

// 查询GIS图层列表
export function listLayer(query) {
  return request({
    url: '/gis/layer/list',
    method: 'get',
    params: query
  })
}

// 查询GIS图层详细
export function getLayer(id) {
  return request({
    url: '/gis/layer/' + id,
    method: 'get'
  })
}

// 新增GIS图层
export function addLayer(data) {
  return request({
    url: '/gis/layer',
    method: 'post',
    data: data
  })
}

// 修改GIS图层
export function updateLayer(data) {
  return request({
    url: '/gis/layer',
    method: 'put',
    data: data
  })
}

// 删除GIS图层
export function delLayer(id) {
  return request({
    url: '/gis/layer/' + id,
    method: 'delete'
  })
}
