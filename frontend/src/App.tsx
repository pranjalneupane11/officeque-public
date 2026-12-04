import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react'
import {
  Bell, BookOpen, CalendarDays, Clock3, GraduationCap, HelpCircle, History, LayoutDashboard, ListOrdered, LogOut,
  Megaphone, Menu, MessageSquare, Search, Settings, ShieldCheck, Users,
} from 'lucide-react'
import { api, type AuthConfig, type Me, type NoticeList } from './api'
import { ago, cx, go, useRoute } from './lib'
import { Avatar, Loading, ToastProvider, useToast } from './ui'
import { AuthPage } from './pages/Auth'
import { DashboardPage } from './pages/Dashboard'
import { DirectoryPage, FacultyProfilePage } from './pages/Directory'
import { QueuePage } from './pages/Queue'
import { AppointmentsPage } from './pages/Appointments'
import { AnnouncementsPage } from './pages/Announcements'
import { MessagesPage } from './pages/Messages'
import { ResourcesPage } from './pages/Resources'
import { OfficeHoursPage } from './pages/OfficeHours'
import { HistoryPage } from './pages/History'
import { AdminPage } from './pages/Admin'
import { SettingsPage } from './pages/Settings'
import { HelpPage } from './pages/Help'

export type Session = { me: Me; config: AuthConfig; signOut: () => Promise<void> }

export default function App() {
  return <ToastProvider><Root /></ToastProvider>
}

function Root() {
  const [config, setConfig] = useState<AuthConfig | null>(null)
  const [me, setMe] = useState<Me | null>(null)
  const [checked, setChecked] = useState(false)
  const route = useRoute()
  const toast = useToast()

  useEffect(() => {
    // Loading the config also sets the CSRF cookie used by every later POST.
    api<AuthConfig>('/auth/config')
  .then(setConfig)
  .catch(() => setConfig({
    ssoEnabled: false,
    demoMode: false,
    otpEnabled: false,
    studentDomain: 'student.ysu.edu',
    facultyDomain: 'ysu.edu'
  }))
    api<Me>('/auth/me', { quiet401: true }).then(setMe).catch(() => setMe(null)).finally(() => setChecked(true))
  }, [])

  useEffect(() => {
    const onSignedOut = () => {
      setMe(prev => {
        if (prev) toast('info', 'Your session ended. Please sign in again.')
        return null
      })
    }
    window.addEventListener('officeque:signed-out', onSignedOut)
    return () => window.removeEventListener('officeque:signed-out', onSignedOut)
  }, [toast])

  const signOut = useCallback(async () => {
    try { await api('/auth/logout', { method: 'POST', quiet401: true }) } catch { /* already signed out */ }
    await api('/auth/config').catch(() => null) // refresh CSRF cookie for the next sign-in
    setMe(null)
    go('/login')
    toast('success', 'You have signed out of OfficeQue.')
  }, [toast])

  const onAuthRoute = route.parts[0] === 'login' || route.parts[0] === 'register'
  useEffect(() => { if (me && onAuthRoute) go('/dashboard') }, [me, onAuthRoute])

  if (!checked || !config) return <div className="loading" style={{ justifyContent: 'center', height: '100vh' }}><Loading label="Opening OfficeQue" /></div>

  if (!me) {
    return <AuthPage config={config} mode={route.parts[0] === 'register' ? 'register' : 'login'}
      onSignedIn={m => setMe(m)} />
  }
  const session: Session = { me, config, signOut }
  return <Shell session={session} route={route} />
}

type NavItem = { to: string; label: string; icon: ReactNode; roles: Me['role'][]; count?: number }

function Shell({ session, route }: { session: Session; route: ReturnType<typeof useRoute> }) {
  const { me } = session
  const [menuOpen, setMenuOpen] = useState(false)
  const [notices, setNotices] = useState<NoticeList>({ unread: 0, items: [] })
  const [unreadMessages, setUnreadMessages] = useState(0)

  const refreshCounts = useCallback(async () => {
    try {
      const [n, m] = await Promise.all([
        api<NoticeList>('/notifications'),
        me.role === 'ADMIN' ? Promise.resolve({ unread: 0 }) : api<{ unread: number }>('/messages/unread-count'),
      ])
      setNotices(n)
      setUnreadMessages(m.unread)
    } catch { /* handled globally */ }
  }, [me.role])

  useEffect(() => {
    void refreshCounts()
    const id = window.setInterval(() => { if (document.visibilityState === 'visible') void refreshCounts() }, 12000)
    return () => window.clearInterval(id)
  }, [refreshCounts])
  useEffect(() => { setMenuOpen(false); void refreshCounts() }, [route.path, refreshCounts])

  const nav: NavItem[] = [
    { to: '/dashboard', label: 'Home', icon: <LayoutDashboard size={18} />, roles: ['STUDENT', 'FACULTY', 'ADMIN'] },
    { to: '/faculty', label: 'Faculty directory', icon: <Users size={18} />, roles: ['STUDENT', 'FACULTY'] },
    { to: '/queue', label: me.role === 'FACULTY' ? 'Live queue' : 'My queue', icon: <ListOrdered size={18} />, roles: ['STUDENT', 'FACULTY'] },
    { to: '/appointments', label: 'Appointments', icon: <CalendarDays size={18} />, roles: ['STUDENT', 'FACULTY'] },
    { to: '/announcements', label: 'Announcements', icon: <Megaphone size={18} />, roles: ['STUDENT', 'FACULTY', 'ADMIN'] },
    { to: '/messages', label: 'Messages', icon: <MessageSquare size={18} />, roles: ['STUDENT', 'FACULTY'], count: unreadMessages },
    { to: '/resources', label: 'Course resources', icon: <BookOpen size={18} />, roles: ['STUDENT', 'FACULTY'] },
    { to: '/office-hours', label: 'My office hours', icon: <Clock3 size={18} />, roles: ['FACULTY'] },
    { to: '/history', label: 'Visit history', icon: <History size={18} />, roles: ['STUDENT', 'FACULTY'] },
    { to: '/admin', label: 'Accounts', icon: <ShieldCheck size={18} />, roles: ['ADMIN'] },
  ]
  const visible = nav.filter(n => n.roles.includes(me.role))
  const section = '/' + (route.parts[0] ?? 'dashboard')

  let page: ReactNode
  const allowed = (roles: Me['role'][]) => roles.includes(me.role)
  const denied = <Forbidden />
  switch (route.parts[0]) {
    case 'faculty': page = !allowed(['STUDENT', 'FACULTY']) ? denied : route.parts[1] ? <FacultyProfilePage session={session} id={Number(route.parts[1])} /> : <DirectoryPage session={session} initialSearch={route.query.get('q') ?? ''} />; break
    case 'queue': page = allowed(['STUDENT', 'FACULTY']) ? <QueuePage session={session} /> : denied; break
    case 'appointments': page = allowed(['STUDENT', 'FACULTY']) ? <AppointmentsPage session={session} bookFor={route.query.get('faculty')} /> : denied; break
    case 'announcements': page = <AnnouncementsPage session={session} />; break
    case 'messages': page = allowed(['STUDENT', 'FACULTY']) ? <MessagesPage session={session} peerId={route.parts[1] ? Number(route.parts[1]) : null} onRead={refreshCounts} /> : denied; break
    case 'resources': page = allowed(['STUDENT', 'FACULTY']) ? <ResourcesPage session={session} /> : denied; break
    case 'office-hours': page = allowed(['FACULTY']) ? <OfficeHoursPage session={session} /> : denied; break
    case 'history': page = allowed(['STUDENT', 'FACULTY']) ? <HistoryPage session={session} /> : denied; break
    case 'admin': page = allowed(['ADMIN']) ? <AdminPage session={session} /> : denied; break
    case 'settings': page = <SettingsPage session={session} />; break
    case 'help': page = <HelpPage />; break
    default: page = <DashboardPage session={session} />
  }

  return (
    <div className="shell">
      <aside className={cx('sidebar', menuOpen && 'open')} aria-label="Main navigation">
        <a className="brand" href="#/dashboard">
          <span className="brand-mark" aria-hidden />
          <span><span className="brand-name">OfficeQue</span><span className="brand-sub">YSU . Software Engineering Project</span></span>
        </a>
        <nav className="nav">
          {visible.map(n => (
            <a key={n.to} href={`#${n.to}`} className={cx(section === n.to && 'active')} aria-current={section === n.to ? 'page' : undefined}>
              {n.icon}<span>{n.label}</span>{!!n.count && <span className="nav-count" aria-label={`${n.count} unread`}>{n.count}</span>}
            </a>
          ))}
          <div className="nav-group">Account</div>
          <a href="#/settings" className={cx(section === '/settings' && 'active')}><Settings size={18} /><span>Settings</span></a>
          <a href="#/help" className={cx(section === '/help' && 'active')}><HelpCircle size={18} /><span>Help assistant</span></a>
        </nav>
        <div className="sidebar-foot">
  <strong>OfficeQue v2.0</strong>
  <p>CSCI 5801 · Fall 2026</p>
  <p>Academic group project</p>
  <p>Not an official YSU service.</p>
</div>
      </aside>

      <div className="main">
        <header className="topbar">
          <button className="icon-btn menu-btn" aria-label="Open menu" onClick={() => setMenuOpen(true)}><Menu size={20} /></button>
          {me.role !== 'ADMIN' && (
            <form className="topbar-search" role="search" onSubmit={e => { e.preventDefault(); const q = new FormData(e.currentTarget).get('q'); go(`/faculty?q=${encodeURIComponent(String(q ?? ''))}`) }}>
              <Search size={16} />
              <input className="input" name="q" placeholder="Search faculty, rooms or courses" aria-label="Search faculty" />
            </form>
          )}
          <div className="topbar-right">
            <NotificationsMenu notices={notices} refresh={refreshCounts} />
            <UserMenu session={session} />
          </div>
        </header>
        <main className="content" id="main">{page}</main>
      </div>
    </div>
  )
}

function useOutside(onOutside: () => void) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const on = (e: MouseEvent) => { if (ref.current && !ref.current.contains(e.target as Node)) onOutside() }
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') onOutside() }
    document.addEventListener('mousedown', on)
    document.addEventListener('keydown', key)
    window.addEventListener('hashchange', onOutside)
    return () => { document.removeEventListener('mousedown', on); document.removeEventListener('keydown', key); window.removeEventListener('hashchange', onOutside) }
  }, [onOutside])
  return ref
}

function NotificationsMenu({ notices, refresh }: { notices: NoticeList; refresh: () => Promise<void> }) {
  const [open, setOpen] = useState(false)
  const close = useCallback(() => setOpen(false), [])
  const ref = useOutside(close)
  const openNotice = async (id: number, link: string, read: boolean) => {
    if (!read) await api(`/notifications/${id}/read`, { method: 'POST' }).catch(() => null)
    setOpen(false)
    go(`/${link || 'dashboard'}`)
    void refresh()
  }
  return (
    <div className="wrap-rel" ref={ref}>
      <button className="icon-btn" aria-label={`Notifications, ${notices.unread} unread`} aria-expanded={open} onClick={() => setOpen(o => !o)} data-testid="bell">
        <Bell size={19} />{notices.unread > 0 && <span className="dot-count">{notices.unread > 9 ? '9+' : notices.unread}</span>}
      </button>
      {open && (
        <div className="popover" role="dialog" aria-label="Notifications">
          <div className="popover-head">
            <strong>Notifications</strong>
            {notices.unread > 0 && <button className="btn btn-ghost btn-sm" onClick={async () => { await api('/notifications/read-all', { method: 'POST' }); void refresh() }}>Mark all read</button>}
          </div>
          <div className="popover-list">
            {notices.items.length === 0 && <div className="empty"><strong>You're all caught up</strong><p>Queue updates, appointment decisions, messages and announcements appear here.</p></div>}
            {notices.items.map(n => (
              <button key={n.id} className={cx('notice', !n.read && 'unread')} onClick={() => openNotice(n.id, n.link, n.read)}>
                <i aria-hidden />
                <div><strong>{n.title}</strong><span>{n.message}</span><small>{ago(n.createdAt)}</small></div>
              </button>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}

function UserMenu({ session }: { session: Session }) {
  const { me, signOut } = session
  const [open, setOpen] = useState(false)
  const close = useCallback(() => setOpen(false), [])
  const ref = useOutside(close)
  const roleLabel = me.role === 'FACULTY' ? 'Faculty' : me.role === 'ADMIN' ? 'Administrator' : 'Student'
  return (
    <div className="wrap-rel" ref={ref}>
      <button className="user-btn" onClick={() => setOpen(o => !o)} aria-expanded={open} aria-label="Account menu" data-testid="user-menu">
        <Avatar
  name={me.fullName}
  userId={me.id}
  color={me.role === 'FACULTY' ? '#A6192E' : me.role === 'ADMIN' ? '#2A3442' : '#2D5B8A'}
  size={32}
/>
        <span className="user-btn-text"><strong>{me.fullName}</strong><small>{roleLabel}</small></span>
      </button>
      {open && (
        <div className="popover" style={{ width: 280 }}>
          <div className="popover-head"><div><strong>{me.fullName}</strong><div className="small muted">{me.email}</div></div></div>
          <div className="menu-list">
            <a href="#/settings" onClick={close}><Settings size={16} /> Settings</a>
            {me.role === 'STUDENT' && <a href="#/history" onClick={close}><GraduationCap size={16} /> My visits</a>}
            <button onClick={() => { close(); void signOut() }} data-testid="sign-out"><LogOut size={16} /> Sign out</button>
          </div>
        </div>
      )}
    </div>
  )
}

function Forbidden() {
  return (
    <div className="panel"><div className="empty">
      <div className="empty-icon"><ShieldCheck size={22} /></div>
      <strong>This page isn't available for your account</strong>
      <p>Your role does not include this feature. Use the menu to return to your pages.</p>
      <a className="btn btn-secondary btn-md" href="#/dashboard">Go to home</a>
    </div></div>
  )
}
