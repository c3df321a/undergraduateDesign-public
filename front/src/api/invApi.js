import request from '@/utils/request'

export const invApi = {
  insert: (data) => {
    const payload = {
      pillName: data.pillName,
      remark: data.remark,
      status: data.status || 1
    }
    return request.post('/inv/insert', payload)
  },

  update: (data) => {
    const payload = {
      id: data.id,
      pillName: data.pillName,
      remark: data.remark,
      status: data.status
    }
    return request.post('/inv/update', payload)
  },

  getPage: (params) => {
    return request.get('/inv/page', {
      params: {
        pillName: params.pillName || '',
        page: Number(params.page) || 1,
        pageSize: Number(params.pageSize) || 10
      }
    })
  },

  delete: (id) => request.post('/inv/delete', null, { params: { id: Number(id) } }),

  getAll: () => {
    return request.post('/inv/getAll')
  }
}
