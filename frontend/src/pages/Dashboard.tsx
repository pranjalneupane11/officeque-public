import { CalendarDays, ListOrdered, Megaphone, MessageSquare, Users } from 'lucide-react'
import { api, type Account, type Dashboard } from '../api'
import type { Session } from '../App'
import { formatFullDay, formatRange, useLoad } from '../lib'
import { Avatar, Empty, Loading, PageHeader, Panel, Status } from '../ui'
import { AnnouncementItem } from './Announcements'
import { FacultyCardView } from './Directory'
import { QueueTicket } from './Queue'
import { WeekSchedule } from './OfficeHours'

function greeting() {
  const h = new Date().getHours()
  return h < 12 ? 'Good morning' : h < 17 ? 'Good afternoon' : 'Good evening'
}

export function DashboardPage({ session }: { session: Session }) {
  if (session.me.role === 'ADMIN') return <AdminHome session={session} />
  return <Home session={session} />
}

function Home({ session }: { session: Session }) {
  const { me } = session
  const { data, loading } = useLoad(() => api<Dashboard>('/dashboard'), [], 10000)
  const first = me.fullName.replace(/^(Dr\.|Prof\.)\s*/, '').split(' ')[0]
  if (loading && !data) return <Loading />
  if (!data) return null
  const isFaculty = me.role === 'FACULTY'
  const c = data.console

  return (
    <>
      <PageHeader title={`${greeting()}, ${isFaculty ? me.fullName : first}`}
        lead={isFaculty ? (c?.summary.active ? `Your queue is open with ${c.summary.waiting} waiting.` : 'Your queue is closed. Open it when your office hours begin.')
          : data.queue?.length ? 'You are in a queue. Your place is below.' : 'Here is what is happening with your professors today.'}
        actions={isFaculty ? <a className="btn btn-primary btn-md" href="#/queue">{c?.summary.active ? 'Go to live queue' : 'Open my queue'}</a> : <a className="btn btn-primary btn-md" href="#/faculty">Find a professor</a>} />

      <div className="welcome-banner">
  <div className="welcome-banner-content">
    <span className="welcome-tag">
      OFFICEQUE · CAMPUS CONNECTION
    </span>

    <h2>
      {isFaculty
        ? 'Connect with your students.'
        : 'Your professors. Your time.'}
    </h2>

    <p>
      {isFaculty
        ? 'Manage office hours, appointments and student requests in one place.'
        : 'Find faculty, join virtual queues and schedule appointments from anywhere.'}
    </p>

    <a
      className="welcome-button"
      href={isFaculty ? '#/queue' : '#/faculty'}
    >
      {isFaculty ? 'Manage my queue' : 'Explore faculty'} →
    </a>
  </div>

  <div className="welcome-decoration" aria-hidden="true">
    <span>OQ</span>
  </div>
</div>


<div className="stat-strip">
  {isFaculty ? <>
    <a className="stat" href="#/queue">
      <div className="stat-icon stat-red">
        <ListOrdered size={22} />
      </div>
      <div className="stat-value">{c?.summary.waiting ?? 0}</div>
      <div className="stat-label">Waiting in your queue</div>
    </a>

    <a className="stat" href="#/appointments">
      <div className="stat-icon stat-blue">
        <CalendarDays size={22} />
      </div>
      <div className="stat-value">{data.pendingRequests ?? 0}</div>
      <div className="stat-label">Requests to review</div>
    </a>

    <a className="stat" href="#/appointments">
      <div className="stat-icon stat-green">
        <CalendarDays size={22} />
      </div>
      <div className="stat-value">{data.todayAppointments ?? 0}</div>
      <div className="stat-label">Confirmed today</div>
    </a>

    <a className="stat" href="#/messages">
      <div className="stat-icon stat-amber">
        <MessageSquare size={22} />
      </div>
      <div className="stat-value">{data.unreadMessages}</div>
      <div className="stat-label">Unread messages</div>
    </a>
  </> : <>
    <a className="stat" href="#/queue">
      <div className="stat-icon stat-red">
        <ListOrdered size={22} />
      </div>
      <div className="stat-value">
        {data.queue?.length ? `#${data.queue[0].position || '—'}` : '—'}
      </div>
      <div className="stat-label">Your queue position</div>
    </a>

    <a className="stat" href="#/appointments">
      <div className="stat-icon stat-blue">
        <CalendarDays size={22} />
      </div>
      <div className="stat-value">{data.upcomingAppointments.length}</div>
      <div className="stat-label">Upcoming appointments</div>
    </a>

    <a className="stat" href="#/faculty">
      <div className="stat-icon stat-green">
        <Users size={22} />
      </div>
      <div className="stat-value">{data.openQueues?.length ?? 0}</div>
      <div className="stat-label">Queues open now</div>
    </a>

    <a className="stat" href="#/messages">
      <div className="stat-icon stat-amber">
        <MessageSquare size={22} />
      </div>
      <div className="stat-value">{data.unreadMessages}</div>
      <div className="stat-label">Unread messages</div>
    </a>
  </>}
</div>


      <div className="split">
        <div className="stack">
          {!isFaculty && data.queue && data.queue.length > 0 && data.queue.map(e => <QueueTicket key={e.id} e={e} />)}
          {isFaculty && data.profile && (
            <Panel title="Your weekly hours" action={<a className="small" href="#/office-hours">Edit hours</a>}>
              {data.profile.hours.length ? <WeekSchedule hours={data.profile.hours} /> : <Empty title="No hours posted" action={<a className="btn btn-secondary btn-md" href="#/office-hours">Post office hours</a>} />}
            </Panel>
          )}
          {!isFaculty && (
            <Panel title="Queues open now" pad={!(data.openQueues?.length)} action={<a className="small" href="#/faculty">Full directory</a>}>
              {data.openQueues?.length ? <div className="faculty-grid" style={{ padding: 18 }}>{data.openQueues.map(f => <FacultyCardView key={f.id} f={f} />)}</div>
                : <Empty icon={<Users size={22} />} title="No queue is open right now">Book an appointment or message a professor instead.</Empty>}
            </Panel>
          )}
          <Panel title="Latest announcements" pad={false} action={<a className="small" href="#/announcements">See all</a>}>
            {data.announcements.length ? data.announcements.slice(0, 3).map(a => <AnnouncementItem key={a.id} a={a} />) : <Empty icon={<Megaphone size={22} />} title="No announcements yet" />}
          </Panel>
        </div>
        <div className="stack">
          <Panel title="Upcoming appointments" pad={false} action={<a className="small" href="#/appointments">{isFaculty ? 'Manage' : 'Book'}</a>}>
            {data.upcomingAppointments.length ? data.upcomingAppointments.map(a => (
              <div className="list-item" key={a.id}>
                <Avatar name={isFaculty ? a.studentName : a.facultyName} size={34} />
                <div className="grow"><div className="strong small truncate">{isFaculty ? a.studentName : a.facultyName}</div>
                  <div className="tiny muted">{formatFullDay(a.startTime)} · {formatRange(a.startTime, a.endTime)}</div></div>
                <Status value={a.status} />
              </div>
            )) : <Empty icon={<CalendarDays size={22} />} title="Nothing scheduled">{isFaculty ? 'Requests from students appear here.' : 'Request a time with any professor.'}</Empty>}
          </Panel>
          {isFaculty && c && c.entries.filter(e => e.status === 'WAITING').length > 0 && (
            <Panel title="Next in line" pad={false}>
              {c.entries.filter(e => e.status === 'WAITING').slice(0, 4).map(e => (
                <div className="list-item" key={e.id}><span className="qpos" style={{ fontSize: '1.4rem', width: 34 }}>#{e.position}</span>
                  <div className="grow"><div className="strong small">{e.studentName}</div><div className="tiny muted truncate">{e.reason}</div></div></div>
              ))}
            </Panel>
          )}
          <Panel title="Quick actions">
            <div className="grid" style={{ gap: 8 }}>
              {isFaculty ? <>
                <a className="btn btn-secondary btn-md" href="#/announcements"><Megaphone size={16} /> Post an announcement</a>
                <a className="btn btn-secondary btn-md" href="#/resources">Share a course file</a>
                <a className="btn btn-secondary btn-md" href="#/messages"><MessageSquare size={16} /> Open messages</a>
              </> : <>
                <a className="btn btn-secondary btn-md" href="#/appointments"><CalendarDays size={16} /> Book an appointment</a>
                <a className="btn btn-secondary btn-md" href="#/messages"><MessageSquare size={16} /> Message a professor</a>
                <a className="btn btn-secondary btn-md" href="#/queue"><ListOrdered size={16} /> Check my queue</a>
              </>}
            </div>
          </Panel>
        </div>
      </div>
    </>
  )
}

function AdminHome({ session }: { session: Session }) {
  const stats = useLoad(() => api<Record<string, number>>('/admin/stats'), [])
  const users = useLoad(() => api<Account[]>('/admin/users'), [])
  const s = stats.data
  return (
    <>
      <PageHeader title={`${greeting()}, administrator`} lead="Manage who can sign in. Administrators see usage counts, never message content." actions={<a className="btn btn-primary btn-md" href="#/admin">Manage accounts</a>} />
      {s && (
        <div className="stat-strip">
          <div className="stat"><div className="stat-value">{s.students}</div><div className="stat-label">Student accounts</div></div>
          <div className="stat"><div className="stat-value">{s.faculty}</div><div className="stat-label">Faculty accounts</div></div>
          <div className="stat"><div className="stat-value">{s.appointments}</div><div className="stat-label">Appointments</div></div>
          <div className="stat"><div className="stat-value">{s.queueVisits}</div><div className="stat-label">Queue visits</div></div>
        </div>
      )}
      <Panel title="Recently active accounts" pad={false}>
        {users.data?.filter(u => u.lastLoginAt).sort((a, b) => (b.lastLoginAt ?? '').localeCompare(a.lastLoginAt ?? '')).slice(0, 6).map(u => (
          <div className="list-item" key={u.id}><Avatar name={u.fullName} size={32} /><div className="grow"><div className="strong small">{u.fullName}</div><div className="tiny muted">{u.email}</div></div><span className="small muted">{u.role.toLowerCase()}</span></div>
        )) ?? <Loading />}
      </Panel>
      <p className="tiny muted" style={{ marginTop: 12 }}>Signed in as {session.me.email}</p>
    </>
  )
}
