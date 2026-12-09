import request from '@/utils/request'

export function userLogin(data) {
  return request.post('/user/login', data)
}

export function userLogout() {
  return request.post('/user/logout')
}

export function addUser(data) {
  return request.post('/user/insert', data)
}

export function getUserPage(params) {
  return request.get('/user/page', { params })
}

export function getUserById(id) {
  return request.get(`/user/${id}`)
}

export function changeUserStatus(status, id) {
  return request.post(`/user/status/${status}`, null, { params: { id } })
}

export function updateUser(data) {
  return request.put('/user/update', data)
}
