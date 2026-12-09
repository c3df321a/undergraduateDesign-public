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

export const detectImage = (formData) => {
  return pythonRequest.post('/detect', formData)
}

export const analyzeWithLLM = (detectionResult) => {
  return pythonRequest.post('/analyze', detectionResult)
}

export const insertDetectRecord = (detectDTO) => {
  return request.post('/detect/insert', detectDTO)
}

export const incInventory = (inventoryDTO) => {
  return request.post('/inv/inc', inventoryDTO)
}

export const uploadToOss = (formData) => {
  return request.post('/user/common/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export const getLineList = () => {
  return request.post('/inv/getAll')
}

export { PYTHON_BASE_URL, JAVA_BASE_URL }
