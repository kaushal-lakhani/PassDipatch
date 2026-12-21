import axios from 'axios'
import { getValidToken } from './auth/keycloak'

const apiClient = axios.create({
  headers: {
    'Content-Type': 'application/json'
  },
  // DELETE endpoints return 410 GONE as a success response in this backend
  validateStatus: (status) => (status >= 200 && status < 300) || status === 410
})

apiClient.interceptors.request.use(async (config) => {
  const token = await getValidToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const data = error.response?.data
    const status = error.response?.status
    const fieldErrors = data?.errors
    const firstFieldError =
      fieldErrors && typeof fieldErrors === 'object'
        ? Object.entries(fieldErrors)
            .map(([k, v]) => `${k}: ${v}`)
            .join(' · ')
        : null
    const msg = firstFieldError || data?.message || error.message || `Request failed with status ${status}`
    const err = new Error(msg)
    err.status = status
    err.payload = data
    err.fieldErrors = fieldErrors || null
    return Promise.reject(err)
  }
)

export const dispatcherApi = {
  list: (pageNo = 0, pageSize = 10) =>
    apiClient.get('/dispatcher', { params: { pageNo, pageSize } }),
  getById: (id) => apiClient.get(`/dispatcher/${id}`),
  create: (payload) => apiClient.post('/dispatcher', payload),
  remove: (id) => apiClient.delete(`/dispatcher/${id}`)
}

export const bankApi = {
  list: (pageNo = 0, pageSize = 10) =>
    apiClient.get('/bank', { params: { pageNo, pageSize } }),
  getById: (id) => apiClient.get(`/bank/${id}`),
  create: (payload) => apiClient.post('/bank', payload),
  generateApiKey: (id) => apiClient.post(`/bank/${id}/api-key`),
  remove: (id) => apiClient.delete(`/bank/${id}`)
}

export const ruleApi = {
  listAll: (pageNo = 0, pageSize = 10) =>
    apiClient.get('/dispatch-rule', { params: { pageNo, pageSize } }),
  listDefault: (pageNo = 0, pageSize = 10) =>
    apiClient.get('/dispatch-rule/default', { params: { pageNo, pageSize } }),
  listByBank: (bankId, pageNo = 0, pageSize = 10) =>
    apiClient.get(`/dispatch-rule/bank/${bankId}`, { params: { pageNo, pageSize } }),
  createDefault: (payload) => apiClient.post('/dispatch-rule/default', payload),
  createForBank: (bankId, payload) =>
    apiClient.post(`/dispatch-rule/bank/${bankId}`, payload),
  remove: (ruleId) => apiClient.delete(`/dispatch-rule/${ruleId}`)
}

export const productApi = {
  list: (pageNo = 0, pageSize = 10) =>
    apiClient.get('/product', { params: { pageNo, pageSize } }),
  getById: (id) => apiClient.get(`/product/${id}`),
  create: (payload) => apiClient.post('/product', payload),
  updateStock: (id, stockQuantity) =>
    apiClient.patch(`/product/${id}/stock`, { stockQuantity }),
  remove: (id) => apiClient.delete(`/product/${id}`)
}

export const orderApi = {
  list: (pageNo = 0, pageSize = 10) =>
    apiClient.get('/dispatch-order', { params: { pageNo, pageSize } }),
  getById: (id, apiKey) =>
    apiClient.get(`/dispatch-order/${id}`, {
      headers: apiKey ? { 'X-API-Key': apiKey } : {}
    }),
  create: (payload, apiKey) =>
    apiClient.post('/dispatch-order', payload, {
      headers: apiKey ? { 'X-API-Key': apiKey } : {}
    }),
  cancel: (id) => apiClient.post(`/dispatch-order/${id}/cancel`)
}
