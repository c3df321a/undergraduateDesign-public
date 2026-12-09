import request from '@/utils/request'

export const getDetectPage = (params) => {
  return request.get('/detect/page', { params })
}

export default { getDetectPage }
