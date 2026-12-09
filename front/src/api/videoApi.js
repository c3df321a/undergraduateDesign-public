import axios from 'axios'
import request from '@/utils/request'

const PYTHON_BASE_URL = 'http://localhost:8888'
const JAVA_BASE_URL = 'http://localhost:8080'

const pythonRequest = axios.create({
  baseURL: PYTHON_BASE_URL,
  timeout: 30000,
  headers: { 'Content-Type': 'multipart/form-data' }
})

pythonRequest.interceptors.request.use(config => {
  console.log('🐍 正在请求Python检测：', config.baseURL + config.url)
  return config
}, error => Promise.reject(error))
pythonRequest.interceptors.response.use(response => {
  console.log('✅ Python检测响应：', response.data)
  return response
}, error => Promise.reject(error))

export const getLineList = () => {
  return request.post('/inv/getAll').catch(() => {
    return request.get('/inv/getAll')
  })
}

export const WS_CAMERA_URL = 'ws://localhost:8888/ws/camera'

export { PYTHON_BASE_URL, JAVA_BASE_URL }
