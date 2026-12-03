import { http } from '@/utils/request'

export const scheduleApi = {
  create: (data) => http.post('/schedule', data),
  list: (query) => http.get('/schedule', query),
  get: (id) => http.get(`/schedule/${id}`),
  update: (id, data) => http.put(`/schedule/${id}`, data),
  remove: (id) => http.del(`/schedule/${id}`),
  complete: (id) => http.post(`/schedule/${id}/complete`),
  cancel: (id) => http.post(`/schedule/${id}/cancel`),
  /** AI 排程建议（不落库） */
  plan: (date) => http.post('/schedule/plan', { date }),
  /** 用户确认后批量落库 */
  confirm: (items) => http.post('/schedule/confirm', items),
  /** 冲突改期方案 */
  conflicts: (id) => http.get(`/schedule/${id}/conflicts`)
}
