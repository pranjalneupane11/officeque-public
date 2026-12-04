import { useCallback, useEffect, useRef, useState } from 'react'

// Server sends LocalDateTime as "2026-12-01T14:00:00" (campus time) and Instants as ISO with Z.
export function parse(value: string): Date { return new Date(value) }

const dayFmt = new Intl.DateTimeFormat('en-US', { weekday: 'short', month: 'short', day: 'numeric' })
const timeFmt = new Intl.DateTimeFormat('en-US', { hour: 'numeric', minute: '2-digit' })
const fullFmt = new Intl.DateTimeFormat('en-US', { weekday: 'long', month: 'long', day: 'numeric' })

export const formatDay = (v: string) => dayFmt.format(parse(v))
export const formatFullDay = (v: string) => fullFmt.format(parse(v))
export const formatTime = (v: string) => timeFmt.format(parse(v))
export const formatRange = (a: string, b: string) => `${formatTime(a)} – ${formatTime(b)}`

export function clock(time: string): string {
  const [h, m] = time.split(':').map(Number)
  const suffix = h >= 12 ? 'PM' : 'AM'
  const hour = h % 12 === 0 ? 12 : h % 12
  return m === 0 ? `${hour} ${suffix}` : `${hour}:${String(m).padStart(2, '0')} ${suffix}`
}

export function ago(value: string): string {
  const diff = (Date.now() - parse(value).getTime()) / 1000
  if (diff < 45) return 'just now'
  if (diff < 3600) return `${Math.round(diff / 60)} min ago`
  if (diff < 86400) return `${Math.round(diff / 3600)} h ago`
  if (diff < 86400 * 6) return `${Math.round(diff / 86400)} d ago`
  return formatDay(value)
}

export const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']
export const dayName = (d: string) => d.charAt(0) + d.slice(1).toLowerCase()
export const dayShort = (d: string) => d.charAt(0) + d.slice(1, 3).toLowerCase()

export const modeLabel: Record<string, string> = { IN_PERSON: 'In person', VIRTUAL: 'Virtual', BY_APPOINTMENT: 'By appointment' }
export const categoryLabel: Record<string, string> = { GENERAL: 'General', OFFICE_HOURS: 'Office hours', ASSIGNMENT: 'Assignment', EXAM: 'Exam', CANCELLATION: 'Cancellation' }

export function bytes(n: number): string {
  if (n < 1024) return `${n} B`
  if (n < 1024 * 1024) return `${Math.round(n / 1024)} KB`
  return `${(n / 1024 / 1024).toFixed(1)} MB`
}

export function initials(name: string): string {
  return name.replace(/^(Dr\.|Prof\.)\s*/, '').split(/\s+/).filter(Boolean).slice(0, 2).map(w => w[0]!.toUpperCase()).join('')
}

export function isoDate(d: Date): string {
  const local = new Date(d.getTime() - d.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 10)
}

export function cx(...parts: (string | false | null | undefined)[]) { return parts.filter(Boolean).join(' ') }

/** Load data, re-run on deps change and optionally poll. */
export function useLoad<T>(loader: () => Promise<T>, deps: unknown[], pollMs?: number) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const ref = useRef(loader)
  ref.current = loader
  const seq = useRef(0)
  const reload = useCallback(async () => {
    const id = ++seq.current // ignore responses that arrive after a newer request started
    try {
      const value = await ref.current()
      if (id !== seq.current) return
      setData(value)
      setError(null)
    } catch (e) {
      if (id !== seq.current) return
      setError(e instanceof Error ? e.message : 'Something went wrong')
    } finally {
      if (id === seq.current) setLoading(false)
    }
  }, [])
  useEffect(() => {
    setLoading(true)
    void reload()
    if (!pollMs) return
    const id = window.setInterval(() => { if (document.visibilityState === 'visible') void reload() }, pollMs)
    return () => window.clearInterval(id)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)
  return { data, error, loading, reload, setData }
}

/** Minimal hash router: #/path/segments?query */
export function useRoute() {
  const read = () => {
    const raw = window.location.hash.replace(/^#/, '') || '/dashboard'
    const [path, query = ''] = raw.split('?')
    return { path: path || '/dashboard', parts: (path || '/dashboard').split('/').filter(Boolean), query: new URLSearchParams(query) }
  }
  const [route, setRoute] = useState(read)
  useEffect(() => {
    const on = () => { setRoute(read()); window.scrollTo({ top: 0 }) }
    window.addEventListener('hashchange', on)
    return () => window.removeEventListener('hashchange', on)
  }, [])
  return route
}

export function go(path: string) { window.location.hash = path.startsWith('/') ? path : `/${path}` }
