import { useMemo, useState } from 'react'
import { CalendarPlus, Clock3, FileText, Mail, MapPin, MessageSquare, Phone, Search, UserRoundX, Users } from 'lucide-react'
import { api, download, type Announcement, type FacultyCard, type FacultyDetail, type FileView, type QueueReceipt } from '../api'
import type { Session } from '../App'
import { ago, bytes, categoryLabel, go, useLoad } from '../lib'
import { Avatar, Badge, Button, Empty, ErrorNote, Field, Loading, PageHeader, Panel, Segmented, Status, useAction, useToast } from '../ui'
import { WeekSchedule } from './OfficeHours'
import { facultyReference } from '../facultyReference'

function roomParts(office: string | null) {
  if (!office) return { building: 'Office', room: '—' }
  const first = office.split(/[/&]/)[0].trim()
  const m = first.match(/^(.*?)(?:,?\s*Room)?\s+(\S+)$/i)
  return m ? { building: m[1].replace(/,\s*$/, ''), room: m[2] } : { building: 'Office', room: first }
}

function course(line: string) {
  const parts = line.split('|').map(x => x.trim())
  const tokens = parts[0].split(/\s+/)
  return { code: tokens.slice(0, 2).join(' '), rest: [tokens.slice(2).join(' '), ...parts.slice(1)].filter(Boolean).join(' · ') }
}


export function FacultyCardView({ f }: { f: FacultyCard }) {
  const { building, room } = roomParts(f.office)

  return (
    <a
      className="fcard"
      href={`#/faculty/${f.id}`}
      style={{ ['--card-color' as string]: f.avatarColor }}
      data-testid="faculty-card"
    >
      <div className="fcard-top">
        <div className="faculty-identity">
          <Avatar
            name={f.name}
            userId={f.userId}
            color={f.avatarColor}
            size={52}
          />

          <div>
            <h3>{f.name}</h3>
            <div className="fcard-title">{f.title}</div>
            <div className="tiny muted">{f.department}</div>
          </div>
        </div>
      </div>

      <div className="fcard-body">
        <span>
          <MapPin size={16} /> {building} · Room {room}
        </span>

        <span>
          <Clock3 size={16} /> {f.nextHours ?? 'By appointment'}
        </span>

        {f.statusMessage && (
          <span className="truncate" title={f.statusMessage}>
            “{f.statusMessage}”
          </span>
        )}
      </div>

      <div className="fcard-foot">
        <Status value={f.availability} />

        {f.queue.active ? (
          <span className="live">
            <i />Queue open · {f.queue.waiting} waiting
          </span>
        ) : (
          <span className="muted">Queue closed</span>
        )}
      </div>

      <div className="faculty-profile-link">
        View faculty profile →
      </div>
    </a>
  )
}


export function DirectoryPage({ initialSearch }: { session: Session; initialSearch: string }) {
  const [search, setSearch] = useState(initialSearch)
  const [availability, setAvailability] = useState<'' | 'AVAILABLE' | 'BUSY' | 'AWAY'>('')

  const { data, loading, error } = useLoad(
    () => api<FacultyCard[]>(`/faculty?search=${encodeURIComponent(search)}&availability=${availability}`),
    [search, availability],
    15000
  )

  const open = useMemo(
    () => data?.filter(f => f.queue.active).length ?? 0,
    [data]
  )

  const referenceFaculty = facultyReference.filter(f => {
    const query = search.trim().toLowerCase()

    const registered = data?.some(
      active => active.name.trim().toLowerCase() === f.name.trim().toLowerCase()
    )

    const matches = `${f.name} ${f.title} ${f.office}`
      .toLowerCase()
      .includes(query)

    return !registered && matches && availability === ''
  })

  return (
    <>
      <PageHeader
        title="Faculty directory"
        lead={`Computer Science and Information Technology, Fall 2026. ${open} ${open === 1 ? 'queue is' : 'queues are'} open right now.`}
      />

      <div className="filters">
        <div className="topbar-search" style={{ display: 'block', maxWidth: 380, flex: 1 }}>
          <Search size={16} />
          <input
            className="input"
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Name, room or course"
            aria-label="Search faculty"
          />
        </div>

        <Segmented
          label="Availability"
          value={availability}
          onChange={setAvailability}
          options={[
            { value: '', label: 'Everyone' },
            { value: 'AVAILABLE', label: 'Available' },
            { value: 'BUSY', label: 'Busy' },
            { value: 'AWAY', label: 'Away' }
          ]}
        />
      </div>

      {error && <ErrorNote>{error}</ErrorNote>}

      {loading && !data ? <Loading /> : (
        <>
          <h2 style={{ marginTop: 20 }}>Registered faculty</h2>

          {data?.length ? (
            <div className="faculty-grid">
              {data.map(f => <FacultyCardView key={f.id} f={f} />)}
            </div>
          ) : !error && (
            <Panel>
              <Empty icon={<Users size={22} />} title="No registered faculty match">
                Faculty can request an account through the OfficeQue administrator.
              </Empty>
            </Panel>
          )}

          {!error && data && referenceFaculty.length > 0 && (
            <section style={{ marginTop: 28 }}>
              <h2>Department faculty listings</h2>

              <p className="small muted" style={{ marginBottom: 16 }}>
                Illustrative reference information for fictional faculty.
                Demo locations and hours are fictional. For real services, confirm directly
                with faculty before visiting. These listings do not
                represent active OfficeQue accounts.
              </p>

              <div className="faculty-grid">
                {referenceFaculty.map(f => (
                  <div
                    key={f.name}
                    className="fcard"
                    style={{
                      ['--card-color' as string]: f.color,
                      cursor: 'default'
                    }}
                    data-testid="faculty-reference-card"
                  >
                    <div className="fcard-top">
                      <div className="faculty-identity">
                        <div style={{
                          width: 52,
                          height: 52,
                          borderRadius: '50%',
                          background: f.color,
                          color: '#fff',
                          display: 'grid',
                          placeItems: 'center',
                          flexShrink: 0,
                          fontWeight: 700
                        }}>
                          {f.name
                            .replace(/^(Dr\.|Prof\.)\s*/, '')
                            .split(' ')
                            .filter(Boolean)
                            .slice(0, 2)
                            .map(n => n[0])
                            .join('')}
                        </div>

                        <div>
                          <h3>{f.name}</h3>
                          <div className="fcard-title">{f.title}</div>
                          <div className="tiny muted">
                            Computer Science and Information Technology
                          </div>
                        </div>
                      </div>
                    </div>

                    <div className="fcard-body">
                      <span>
                        <MapPin size={16} /> {f.office}
                      </span>
                      <span>
                        <Clock3 size={16} /> {f.hours}
                      </span>
                    </div>

                    <div className="fcard-foot">
                      <Badge tone="neutral">Reference listing</Badge>
                    </div>

                    <div className="tiny muted" style={{ padding: '12px 20px', lineHeight: 1.5 }}>
                      Live queues, appointments and messaging
                      are not available for this listing.
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}
        </>
      )}
    </>
  )
}


export function DoorSign({ f }: { f: FacultyCard }) {
  const { building, room } = roomParts(f.office)
  return (
    <div className="door">
      <div className="door-band" style={{ background: f.avatarColor }}>
        <div><h1>{f.name}</h1><p>{f.title ? `${f.title} · ` : ''}{f.department}</p></div>
        <div className="door-room"><small>{building}</small><strong>{room}</strong></div>
      </div>
      <div className="door-slide" aria-label={`Status: ${f.availability.toLowerCase()}`}>
        <span className={f.availability === 'AVAILABLE' ? 'on-available' : ''}>AVAILABLE</span>
        <span className={f.availability === 'BUSY' ? 'on-busy' : ''}>BUSY</span>
        <span className={f.availability === 'AWAY' ? 'on-away' : ''}>AWAY</span>
      </div>
      <div className="door-body">
        <div className="door-meta">
          <span><MapPin size={16} /> {f.office ?? 'Office not listed'}</span>
          <span><Mail size={16} /> <a href={`mailto:${f.email}`}>{f.email}</a></span>
          {f.phone && <span><Phone size={16} /> {f.phone}</span>}
          {f.statusMessage && <span>“{f.statusMessage}”</span>}
        </div>
      </div>
    </div>
  )
}

export function FacultyProfilePage({ session, id }: { session: Session; id: number }) {
  const { data, loading, error, reload } = useLoad(() => api<FacultyDetail>(`/faculty/${id}`), [id], 8000)
  const materials = useLoad(() => api<FileView[]>(`/files/materials?facultyId=${id}`), [id])
  const notices = useLoad(() => api<Announcement[]>(`/announcements?facultyId=${id}`), [id])
  const isStudent = session.me.role === 'STUDENT'
  const toast = useToast()

  if (loading && !data) return <Loading />
  if (error || !data) return <Panel><Empty icon={<UserRoundX size={22} />} title="Faculty member not found">{error}</Empty></Panel>
  const f = data.card

  return (
    <div className="stack">
      <DoorSign f={f} />
      <div className="split">
        <div className="stack">
          <Panel title="Weekly office hours" action={<span className="legend"><span><i />In person</span><span><i className="virtual" />Virtual</span><span><i className="byappt" />By appointment</span></span>}>
            {data.hours.length ? <WeekSchedule hours={data.hours} /> : <p className="muted">No weekly hours are posted.</p>}
            {data.officeHoursNote && <p className="small" style={{ marginTop: 12 }}><b>Note:</b> {data.officeHoursNote}</p>}
          </Panel>
          <Panel title="Announcements" action={<a href="#/announcements" className="small">All announcements</a>} pad={false}>
            {notices.data?.length ? notices.data.slice(0, 3).map(a => (
              <div className="ann" key={a.id}>
                <div className="ann-meta"><Badge tone={a.priority === 'URGENT' ? 'red' : a.priority === 'IMPORTANT' ? 'amber' : 'neutral'}>{categoryLabel[a.category]}</Badge>{a.course && <span>{a.course}</span>}<span>{ago(a.createdAt)}</span></div>
                <h3>{a.title}</h3><p className="ann-body">{a.body}</p>
              </div>
            )) : <Empty title="No announcements yet" />}
          </Panel>
          {data.courses.length > 0 && (
            <Panel title="Illustrative courses">
              <div className="courses">{data.courses.map(c => { const { code, rest } = course(c); return <div key={c}><b>{code}</b><span className="muted">{rest}</span></div> })}</div>
            </Panel>
          )}
        </div>
        <div className="stack">
          {isStudent && <JoinQueuePanel f={f} onJoined={reload} />}
          <Panel title="Other ways to connect">
            <div className="grid" style={{ gap: 10 }}>
              {isStudent && <Button variant="secondary" icon={<CalendarPlus size={17} />} onClick={() => go(`/appointments?faculty=${f.id}`)}>Book an appointment</Button>}
              {isStudent && <Button variant="secondary" icon={<MessageSquare size={17} />} onClick={() => go(`/messages/${f.userId}`)}>Send a message</Button>}
              {!isStudent && <p className="small muted">Students see Join queue, Book an appointment and Send a message here.</p>}
            </div>
          </Panel>
          <Panel title="Shared resources" pad={false}>
            {materials.data?.length ? materials.data.slice(0, 5).map(m => (
              <div className="list-item" key={m.id}>
                <FileText size={18} className="muted" />
                <div className="grow"><div className="truncate strong small">{m.title}</div><div className="tiny muted">{m.course ?? 'General'} · {bytes(m.sizeBytes)}</div></div>
                <Button size="sm" variant="ghost" onClick={() => download(m).catch(e => toast('error', e.message))}>Download</Button>
              </div>
            )) : <Empty title="Nothing shared yet" />}
          </Panel>
        </div>
      </div>
    </div>
  )
}

function JoinQueuePanel({ f, onJoined }: { f: FacultyCard; onJoined: () => void }) {
  const [reason, setReason] = useState('')
  const { busy, run } = useAction()
  const q = f.queue
  const join = async () => {
    const r = await run(() => api<QueueReceipt>('/queue', { json: { facultyId: f.id, reason } }))
    if (r) { setReason(''); onJoined(); go('/queue') }
  }
  return (
    <Panel title="Live office-hour queue" action={q.active ? <Status value="OPEN" /> : <Status value="CLOSED" />}>
      {q.active ? (
        <div className="form-grid">
          <div className="ticket-facts">
            <div><small>Waiting now</small><strong>{q.waiting}</strong></div>
            <div><small>In meeting</small><strong>{q.inMeeting}</strong></div>
            <div><small>Estimated wait</small><strong>~{q.estimatedWaitMinutes} min</strong></div>
          </div>
          <Field label="Reason for your visit" htmlFor="reason" hint={`${reason.length}/500 · Visible only to ${f.name}`}>
            <textarea id="reason" className="textarea" maxLength={500} value={reason} onChange={e => setReason(e.target.value)} placeholder="For example: questions about the Assignment 5 test tables" />
          </Field>
          <Button size="lg" onClick={join} busy={busy} disabled={!reason.trim()}>Join queue</Button>
          <p className="tiny muted">Estimate = students ahead × {q.visitMinutes} min average visit.</p>
        </div>
      ) : (
        <Empty title="The queue is closed right now">{f.nextHours ? `Next walk-in hours: ${f.nextHours}.` : 'This professor meets by appointment.'} You can book a time or send a message instead.</Empty>
      )}
    </Panel>
  )
}
