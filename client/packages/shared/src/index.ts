export interface User { id: number; username: string; displayName: string; avatar?: string; signature?: string; roles: string[]; enabled: boolean }
export interface LoginResult { accessToken: string; user: User }
export interface ApiResponse<T> { success: boolean; data: T; message?: string }
export interface KnowledgeDocument { id: number; filename: string; size: number; status: string; errorMessage?: string; categoryId?: number }
export interface KnowledgeCategory { id: number; code: string; name: string; sortOrder: number; enabled: boolean }
export interface ChatSession { id: number; title: string }
export interface ChatMessage { id: number; role: 'USER' | 'ASSISTANT'; content: string; citations?: string; createdAt?: string }
export interface NameValueStatistic { name: string; value: number }
export interface DashboardStatistics {
  summary: { users: number; documents: number; completedDocuments: number; questions: number }
  activityTrend: { date: string; documents: number; questions: number }[]
  categoryDistribution: NameValueStatistic[]
  statusDistribution: NameValueStatistic[]
  hotWords: NameValueStatistic[]
  citationRanking: NameValueStatistic[]
}
export const API_BASE = import.meta.env.VITE_API_BASE ?? 'http://localhost:8080/api/v1'
export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = localStorage.getItem('accessToken')
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers: { ...(token ? { Authorization: `Bearer ${token}` } : {}), ...(options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }), ...options.headers } })
  if (response.status === 401) {
    localStorage.removeItem('accessToken')
    if (!location.pathname.endsWith('/login')) location.assign('/login')
    throw new Error('登录已失效，请重新登录')
  }
  const body: ApiResponse<T> = await response.json()
  if (!response.ok || !body.success) throw new Error(body.message ?? '请求失败')
  return body.data
}
