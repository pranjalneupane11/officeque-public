// Typed client for the OfficeQue REST API. Session cookie + CSRF header (XSRF-TOKEN cookie).

export type Role = 'STUDENT' | 'FACULTY' | 'ADMIN'
export type Me = { id: number; email: string; fullName: string; role: Role; facultyId: number | null; program: string | null; initials: string }
export type AuthConfig = {
  ssoEnabled: boolean
  demoMode: boolean
  otpEnabled: boolean
  studentDomain: string
  facultyDomain: string
}
export type QueueSummary = { active: boolean; sessionId: number; waiting: number; inMeeting: number; estimatedWaitMinutes: number; visitMinutes: number }
export type FacultyCard = {
  id: number; userId: number; name: string; title: string | null; department: string; email: string; phone: string | null
  office: string | null; availability: 'AVAILABLE' | 'BUSY' | 'AWAY'; statusMessage: string | null; avatarColor: string
  hoursToday: boolean; nextHours: string | null; queue: QueueSummary
}
export type Hour = { id: number; facultyId: number; dayOfWeek: string; startTime: string; endTime: string; mode: 'IN_PERSON' | 'VIRTUAL' | 'BY_APPOINTMENT'; location: string | null; note: string | null }
export type FacultyDetail = { card: FacultyCard; officeHoursNote: string | null; courses: string[]; hours: Hour[]; visitMinutes: number }
export type QueueReceipt = { entryId: number; status: string; position: number; estimatedWaitMinutes: number }
export type MyQueueEntry = { id: number; facultyId: number; facultyName: string; office: string | null; reason: string; status: string; position: number; estimatedWaitMinutes: number; joinedAt: string }
export type ConsoleEntry = { id: number; studentId: number; studentName: string; studentEmail: string; reason: string; status: string; position: number | null; joinedAt: string; startedAt: string | null }
export type QueueConsole = { summary: QueueSummary; availability: string; statusMessage: string | null; entries: ConsoleEntry[]; servedToday: number }
export type Slot = { start: string; end: string; available: boolean; mode: string; location: string | null }
export type Appointment = {
  id: number; studentId: number; studentName: string; studentEmail: string; facultyId: number; facultyName: string; office: string | null
  startTime: string; endTime: string; status: 'PENDING' | 'CONFIRMED' | 'REJECTED' | 'CANCELLED' | 'COMPLETED'; topic: string; mode: string; facultyNote: string | null; createdAt: string
}
export type FileView = { id: number; name: string; title: string; course: string | null; contentType: string; sizeBytes: number; scope: string; facultyId: number | null; facultyName: string | null; uploadedAt: string }
export type Announcement = {
  id: number; facultyId: number; facultyName: string; avatarColor: string; title: string; body: string
  category: 'GENERAL' | 'OFFICE_HOURS' | 'ASSIGNMENT' | 'EXAM' | 'CANCELLATION'; priority: 'NORMAL' | 'IMPORTANT' | 'URGENT'
  course: string | null; pinned: boolean; attachment: FileView | null; createdAt: string; updatedAt: string | null
}
export type Contact = { userId: number; name: string; email: string; role: Role; subtitle: string; avatarColor: string }
export type Conversation = { peer: Contact; lastMessage: string; lastAt: string; unread: number; lastFromMe: boolean }
export type Message = { id: number; senderId: number; recipientId: number; content: string; sentAt: string; readAt: string | null; mine: boolean; attachment: FileView | null }
export type Notice = { id: number; title: string; message: string; link: string; read: boolean; createdAt: string }
export type NoticeList = { unread: number; items: Notice[] }
export type HistoryItem = { id: number; source: string; studentId: number; studentName: string; facultyId: number; facultyName: string; reason: string; startedAt: string | null; endedAt: string | null }
export type Account = { id: number; email: string; fullName: string; role: Role; active: boolean; program: string | null; createdAt: string; lastLoginAt: string | null }
export type TempPassword = { userId: number; email: string; temporaryPassword: string }
export type Dashboard = {
  unreadMessages: number; unreadNotifications: number; announcements: Announcement[]; upcomingAppointments: Appointment[]
  queue?: MyQueueEntry[]; openQueues?: FacultyCard[]; console?: QueueConsole; pendingRequests?: number; todayAppointments?: number; profile?: FacultyDetail
}

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) { super(message); this.status = status }
}

function csrfToken(): string {
  const match = document.cookie.split('; ').find(c => c.startsWith('XSRF-TOKEN='))
  return match ? decodeURIComponent(match.split('=')[1]) : ''
}

type Options = { method?: string; json?: unknown; form?: FormData; quiet401?: boolean }

export async function api<T>(path: string, opts: Options = {}): Promise<T> {
  const method = opts.method ?? (opts.json !== undefined || opts.form ? 'POST' : 'GET')
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (method !== 'GET') headers['X-XSRF-TOKEN'] = csrfToken()
  if (opts.json !== undefined) headers['Content-Type'] = 'application/json'
  let response: Response
  try {
    response = await fetch(`/api${path}`, {
      method, headers, credentials: 'same-origin',
      body: opts.form ?? (opts.json !== undefined ? JSON.stringify(opts.json) : undefined),
    })
  } catch {
    throw new ApiError(0, 'OfficeQue could not reach the server. Check that it is running and try again.')
  }
  if (!response.ok) {
    const data = await response.json().catch(() => null) as { error?: string } | null
    if (response.status === 401 && !opts.quiet401) window.dispatchEvent(new Event('officeque:signed-out'))
    throw new ApiError(response.status, data?.error ?? `Request failed (${response.status})`)
  }
  if (response.status === 204) return undefined as T
  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export async function download(file: { id: number; name: string }) {
  const response = await fetch(`/api/files/${file.id}`, { credentials: 'same-origin' })
  if (!response.ok) {
    const data = await response.json().catch(() => null) as { error?: string } | null
    throw new ApiError(response.status, data?.error ?? 'The file could not be downloaded')
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = file.name
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 4000)
}
