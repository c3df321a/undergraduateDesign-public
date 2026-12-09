import request from '@/utils/request'

export const uploadToOss = (formData) => {
  return request.post('/user/common/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
