import { useEffect, useMemo, useState } from 'react'
import { CalendarDays, CalendarPlus, Check, X } from 'lucide-react'
import { api, type Appointment, type FacultyCard, type FacultyDetail, type Slot } from '../api'
import type { Session } from '../App'
import { DAYS, formatDay, formatFullDay, formatRange, isoDate, modeLabel, parse, useLoad } from '../lib'
import { Button, Empty, Field, Loading, Modal, PageHeader, Panel, Segmented, Status, useAction, useToast } from '../ui'

export function AppointmentsPage({ session, bookFor }: { session: Session; bookFor: string | null }) {
  return session.me.role === 'FACULTY' ? <FacultyAppointments /> : <StudentAppointments bookFor={bookFor ? Number(bookFor) : null} />
}

function Cal({ value }: { value: string }) {
  const d = parse(value)
  return <div className="cal"><small>{d.toLocaleDateString('en-US', { month: 'short' })}</small><strong>{d.getDate()}</strong></div>
}

function AppointmentRow({ a, viewer, actions }: { a: Appointment; viewer: 'STUDENT' | 'FACULTY'; actions?: React.ReactNode }) {
  return (
    <div className="appt" data-testid="appointment-row">
      <Cal value={a.startTime} />
      <div>
        <div className="row wrap"><strong>{viewer === 'STUDENT' ? a.facultyName : a.studentName}</strong><Status value={a.status} /></div>
        <div className="small">{formatFullDay(a.startTime)} · {formatRange(a.startTime, a.endTime)} · {modeLabel[a.mode] ?? a.mode}{viewer === 'STUDENT' && a.office && a.mode === 'IN_PERSON' ? ` · ${a.office}` : ''}</div>
        <div className="appt-note">{a.topic}</div>
        {a.facultyNote && <div className="appt-note"><b>Note from {viewer === 'STUDENT' ? 'professor' : 'you'}:</b> {a.facultyNote}</div>}
      </div>
      <div className="qactions">{actions}</div>
    </div>
  )
}

function splitAppointments(list: Appointment[]) {
  const now = Date.now()
  const upcoming = list.filter(a => ['PENDING', 'CONFIRMED'].includes(a.status) && parse(a.endTime).getTime() > now).sort((a, b) => a.startTime.localeCompare(b.startTime))
  const past = list.filter(a => !upcoming.includes(a))
  return { upcoming, past }
}

function StudentAppointments({ bookFor }: { bookFor: number | null }) {
  const { data, loading, reload } = useLoad(() => api<Appointment[]>('/appointments'), [], 15000)
  const { busy, run } = useAction()
  const [cancelling, setCancelling] = useState<Appointment | null>(null)
  const { upcoming, past } = splitAppointments(data ?? [])
  const cancel = async () => {
    if (!cancelling) return
    if (await run(() => api(`/appointments/${cancelling.id}/status`, { method: 'PATCH', json: { status: 'CANCELLED' } }), 'Appointment cancelled. The professor was notified.')) { setCancelling(null); void reload() }
  }
  return (
    <>
      <PageHeader title="Appointments" lead="Request a time inside a professor's posted hours. Requests stay pending until the professor confirms them." />
      <div className="split">
        <BookingPanel initialFaculty={bookFor} onBooked={reload} />
        <div className="stack">
          <Panel title={`Upcoming (${upcoming.length})`} pad={false}>
            {loading && !data ? <Loading /> : upcoming.length ? upcoming.map(a => (
              <AppointmentRow key={a.id} a={a} viewer="STUDENT" actions={<Button size="sm" variant="danger" onClick={() => setCancelling(a)}>Cancel</Button>} />
            )) : <Empty icon={<CalendarDays size={22} />} title="No upcoming appointments">Choose a professor and a free time on the left.</Empty>}
          </Panel>
          {past.length > 0 && <Panel title="Past and closed" pad={false}>{past.slice(0, 8).map(a => <AppointmentRow key={a.id} a={a} viewer="STUDENT" />)}</Panel>}
        </div>
      </div>
      {cancelling && (
        <Modal title="Cancel this appointment?" onClose={() => setCancelling(null)}
          footer={<><Button variant="secondary" onClick={() => setCancelling(null)}>Keep it</Button><Button variant="danger" onClick={cancel} busy={busy}>Cancel appointment</Button></>}>
          <p>{cancelling.facultyName} · {formatFullDay(cancelling.startTime)}, {formatRange(cancelling.startTime, cancelling.endTime)}</p>
        </Modal>
      )}
    </>
  )
}

export function BookingPanel({ initialFaculty, onBooked }: { initialFaculty: number | null; onBooked: () => void }) {
  const faculty = useLoad(() => api<FacultyCard[]>('/faculty'), [])
  const [facultyId, setFacultyId] = useState<number | null>(initialFaculty)
  const [minutes, setMinutes] = useState<'15' | '30'>('30')
  const [date, setDate] = useState(isoDate(new Date()))
  const [slot, setSlot] = useState<Slot | null>(null)
  const [topic, setTopic] = useState('')
  const [mode, setMode] = useState<'IN_PERSON' | 'VIRTUAL'>('IN_PERSON')
  const { busy, run } = useAction()
  const toast = useToast()
  useEffect(() => { if (initialFaculty) setFacultyId(initialFaculty) }, [initialFaculty])
  useEffect(() => { if (!facultyId && faculty.data?.length) setFacultyId(faculty.data[0].id) }, [faculty.data, facultyId])

  const detail = useLoad(() => facultyId ? api<FacultyDetail>(`/faculty/${facultyId}`) : Promise.resolve(null), [facultyId])
  const slots = useLoad(() => facultyId ? api<Slot[]>(`/faculty/${facultyId}/slots?date=${date}&minutes=${minutes}`) : Promise.resolve([]), [facultyId, date, minutes])
  useEffect(() => setSlot(null), [facultyId, date, minutes])

  const days = useMemo(() => {
    const out: Date[] = []
    const d = new Date()
    for (let i = 0; i < 21; i++) { const x = new Date(d); x.setDate(d.getDate() + i); if (x.getDay() !== 0 && x.getDay() !== 6) out.push(x) }
    return out.slice(0, 14)
  }, [])
  const hourDays = new Set(detail.data?.hours.map(h => h.dayOfWeek) ?? [])

  const book = async () => {
    if (!facultyId || !slot) return
    const r = await run(() => api<{ message: string }>('/appointments', { json: { facultyId, startTime: slot.start, endTime: slot.end, topic, mode } }))
    if (r) { setSlot(null); setTopic(''); onBooked(); toast('success', r.message) } else { setSlot(null) }
    void slots.reload()
  }
  const free = slots.data?.filter(s => s.available).length ?? 0

  return (
    <Panel title="Request an appointment" action={<CalendarPlus size={18} className="muted" />}>
      <div className="form-grid">
        <Field label="Professor" htmlFor="bfac">
          <select id="bfac" className="select" value={facultyId ?? ''} onChange={e => setFacultyId(Number(e.target.value))}>
            {faculty.data?.map(f => <option key={f.id} value={f.id}>{f.name}{f.office ? ` · ${f.office}` : ''}</option>)}
          </select>
        </Field>
        {detail.data?.officeHoursNote && <p className="small muted">{detail.data.officeHoursNote}</p>}
        <Field label="Date">
          <div className="dates" role="listbox" aria-label="Choose a date">
            {days.map(d => { const iso = isoDate(d); const has = hourDays.has(DAYS[(d.getDay() + 6) % 7]); return (
              <button key={iso} type="button" role="option" aria-selected={iso === date} className={`date ${iso === date ? 'on' : ''} ${has ? 'has' : ''}`} onClick={() => setDate(iso)} data-testid={`date-${iso}`}>
                <small>{d.toLocaleDateString('en-US', { weekday: 'short' })}</small><strong>{d.getDate()}</strong>
              </button>) })}
          </div>
        </Field>
        <div className="row-between wrap">
          <span className="strong small">{formatFullDay(`${date}T12:00:00`)} · {free} free</span>
          <Segmented label="Length" value={minutes} onChange={setMinutes} options={[{ value: '15', label: '15 min' }, { value: '30', label: '30 min' }]} />
        </div>
        {slots.loading && !slots.data ? <Loading label="Finding times" /> : slots.data && slots.data.length ? (
          <div className="slots">
            {slots.data.map(s => (
              <button key={s.start} type="button" className={`slot ${slot?.start === s.start ? 'on' : ''}`} disabled={!s.available} onClick={() => setSlot(s)} data-testid="slot"
                aria-label={`${formatRange(s.start, s.end)}${s.available ? '' : ' unavailable'}`}>
                {formatRange(s.start, s.end).split(' – ')[0]}<small>{modeLabel[s.mode] ?? s.mode}</small>
              </button>
            ))}
          </div>
        ) : <Empty title="No posted hours on this day">Pick a date with a green underline, or send the professor a message to arrange another time.</Empty>}
        {slot && (
          <>
            <Field label="What would you like to discuss?" htmlFor="btopic"><textarea id="btopic" className="textarea" value={topic} onChange={e => setTopic(e.target.value)} maxLength={300} placeholder="Review my final report draft" /></Field>
            <Field label="Meeting type"><Segmented label="Meeting type" value={mode} onChange={setMode} options={[{ value: 'IN_PERSON', label: 'In person' }, { value: 'VIRTUAL', label: 'Virtual' }]} /></Field>
            <div className="reason small"><b>Summary:</b> {formatDay(slot.start)} · {formatRange(slot.start, slot.end)} · {modeLabel[mode]} · pending approval</div>
            <Button size="lg" onClick={book} busy={busy} data-testid="request-appointment">Request appointment</Button>
          </>
        )}
      </div>
    </Panel>
  )
}

function FacultyAppointments() {
  const { data, loading, reload } = useLoad(() => api<Appointment[]>('/appointments'), [], 10000)
  const { busy, run } = useAction()
  const [deciding, setDeciding] = useState<{ a: Appointment; status: string } | null>(null)
  const [note, setNote] = useState('')
  const list = data ?? []
  const pending = list.filter(a => a.status === 'PENDING' && parse(a.endTime).getTime() > Date.now()).sort((a, b) => a.startTime.localeCompare(b.startTime))
  const confirmed = list.filter(a => a.status === 'CONFIRMED').sort((a, b) => a.startTime.localeCompare(b.startTime))
  const closed = list.filter(a => !pending.includes(a) && !confirmed.includes(a))
  const labels: Record<string, string> = { CONFIRMED: 'Confirm', REJECTED: 'Decline', CANCELLED: 'Cancel', COMPLETED: 'Mark completed' }
  const decide = async () => {
    if (!deciding) return
    const verb = { CONFIRMED: 'confirmed', REJECTED: 'declined', CANCELLED: 'cancelled', COMPLETED: 'marked completed' }[deciding.status]
    if (await run(() => api(`/appointments/${deciding.a.id}/status`, { method: 'PATCH', json: { status: deciding.status, note } }), `Appointment ${verb}. ${deciding.a.studentName} was notified.`)) {
      setDeciding(null); setNote(''); void reload()
    }
  }
  const open = (a: Appointment, status: string) => { setNote(''); setDeciding({ a, status }) }
  return (
    <>
      <PageHeader title="Appointments" lead="Confirm or decline requests. Students are notified of every decision." />
      {loading && !data ? <Loading /> : (
        <div className="stack">
          <Panel title={`Requests waiting for you (${pending.length})`} pad={false}>
            {pending.length ? pending.map(a => <AppointmentRow key={a.id} a={a} viewer="FACULTY" actions={<>
              <Button size="sm" variant="success" icon={<Check size={15} />} onClick={() => open(a, 'CONFIRMED')}>Confirm</Button>
              <Button size="sm" variant="danger" icon={<X size={15} />} onClick={() => open(a, 'REJECTED')}>Decline</Button></>} />)
              : <Empty icon={<CalendarDays size={22} />} title="No pending requests">New requests appear here and in your notifications.</Empty>}
          </Panel>
          <Panel title={`Confirmed (${confirmed.length})`} pad={false}>
            {confirmed.length ? confirmed.map(a => <AppointmentRow key={a.id} a={a} viewer="FACULTY" actions={<>
              <Button size="sm" variant="secondary" onClick={() => open(a, 'COMPLETED')}>Mark completed</Button>
              <Button size="sm" variant="ghost" onClick={() => open(a, 'CANCELLED')}>Cancel</Button></>} />)
              : <Empty title="Nothing confirmed yet" />}
          </Panel>
          {closed.length > 0 && <Panel title="History" pad={false}>{closed.slice(0, 10).map(a => <AppointmentRow key={a.id} a={a} viewer="FACULTY" />)}</Panel>}
        </div>
      )}
      {deciding && (
        <Modal title={`${labels[deciding.status]} appointment`} onClose={() => setDeciding(null)}
          footer={<><Button variant="secondary" onClick={() => setDeciding(null)}>Back</Button><Button variant={deciding.status === 'REJECTED' || deciding.status === 'CANCELLED' ? 'danger' : 'primary'} onClick={decide} busy={busy} data-testid="confirm-decision">{labels[deciding.status]}</Button></>}>
          <p><b>{deciding.a.studentName}</b> · {formatFullDay(deciding.a.startTime)}, {formatRange(deciding.a.startTime, deciding.a.endTime)}</p>
          <div className="reason">{deciding.a.topic}</div>
          <Field label="Note to the student (optional)" htmlFor="dnote"><textarea id="dnote" className="textarea" value={note} onChange={e => setNote(e.target.value)} maxLength={500} placeholder={deciding.status === 'REJECTED' ? 'Please choose a Thursday slot instead.' : 'Bring your draft.'} /></Field>
        </Modal>
      )}
    </>
  )
}
