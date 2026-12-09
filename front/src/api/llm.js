import axios from 'axios'

const request = axios.create({
  baseURL: 'http://localhost:8080/api',
  timeout: 60000
})

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['token'] = token
  }
  return config
}, error => Promise.reject(error))

export const chatWithLLM = (messages) => {
  return request.post('/llm/chat', { messages })
}

export const generateReport = (detectionData) => {
  return request.post('/llm/generate-report', detectionData)
}

export const batchAnalyze = (historyData) => {
  return request.post('/llm/batch-analyze', historyData)
}

export default { chatWithLLM, generateReport, batchAnalyze }
