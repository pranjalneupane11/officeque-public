import { useState } from 'react'
import { CheckCircle2, DoorOpen, ListOrdered, LogOut, Play, UserX } from 'lucide-react'
import { api, type FacultyCard, type MyQueueEntry, type QueueConsole } from '../api'
import type { Session } from '../App'
import { ago, cx, formatTime, useLoad } from '../lib'
import { Avatar, Button, Empty, ErrorNote, Field, Loading, Modal, PageHeader, Panel, Segmented, Status, useAction } from '../ui'
import { FacultyCardView } from './Directory'

export function QueuePage({ session }: { session: Session }) {
  return session.me.role === 'FACULTY' ? <FacultyConsole /> : <StudentQueue />
}

export function QueueTicket({ e, onLeave, busy }: { e: MyQueueEntry; onLeave?: () => void; busy?: boolean }) {
  const meeting = e.status === 'IN_MEETING'
  return (
    <div className="ticket" data-testid="queue-ticket">
      <div className="ticket-stub">
        <small>{meeting ? 'Status' : 'Your place'}</small>
        <div className={cx('ticket-number', meeting && 'meeting')} data-testid="queue-position">{meeting ? 'Your turn' : `#${e.position}`}</div>
      </div>
      <div className="ticket-body">
        <div className="row-between wrap">
          <div><h3>{e.facultyName}</h3><div className="small muted">{e.office ?? 'Office not listed'} · joined {ago(e.joinedAt)}</div></div>
          <Status value={e.status} />
        </div>
        {meeting ? (
          <p><b>{e.facultyName} is ready to see you now.</b> Head to {e.office ?? 'their office'}.</p>
        ) : (
          <div className="ticket-facts">
            <div><small>Students ahead</small><strong>{e.position - 1}</strong></div>
            <div><small>Estimated wait</small><strong data-testid="queue-wait">~{e.estimatedWaitMinutes} min</strong></div>
          </div>
        )}
        <div className="reason"><span className="muted small">Reason: </span>{e.reason}</div>
        {onLeave && !meeting && <div><Button variant="danger" size="sm" icon={<LogOut size={15} />} onClick={onLeave} busy={busy}>Leave queue</Button></div>}
      </div>
    </div>
  )
}

function StudentQueue() {
  const { data, loading, error, reload } = useLoad(() => api<MyQueueEntry[]>('/queue/mine'), [], 5000)
  const open = useLoad(() => api<FacultyCard[]>('/faculty'), [], 15000)
  const { busy, run } = useAction()
  const leave = async (id: number) => {
    if (await run(() => api(`/queue/${id}/status`, { method: 'PATCH', json: { status: 'LEFT' } }), 'You left the queue.')) void reload()
  }
  const openQueues = open.data?.filter(f => f.queue.active) ?? []
  return (
    <>
      <PageHeader title="My queue" lead="Your place updates automatically every few seconds. Stay nearby when you reach the front." />
      {error && <ErrorNote>{error}</ErrorNote>}
      {loading && !data ? <Loading /> : (
        <div className="stack">
          {data && data.length > 0 ? data.map(e => <QueueTicket key={e.id} e={e} onLeave={() => leave(e.id)} busy={busy} />) : (
            <Panel><Empty icon={<ListOrdered size={22} />} title="You're not in any queue">Pick a professor below whose queue is open, add a reason and join.</Empty></Panel>
          )}
          <Panel title="Queues open now" pad={openQueues.length === 0}>
            {openQueues.length ? <div className="faculty-grid" style={{ padding: 18 }}>{openQueues.map(f => <FacultyCardView key={f.id} f={f} />)}</div>
              : <Empty title="No queue is open right now">Book an appointment or send a message from the faculty directory.</Empty>}
          </Panel>
        </div>
      )}
    </>
  )
}

function FacultyConsole() {
  const { data, loading, error, reload } = useLoad(() => api<QueueConsole>('/queue/console'), [], 4000)
  const { busy, run } = useAction()
  const [statusMessage, setStatusMessage] = useState<string | null>(null)
  const [confirmClose, setConfirmClose] = useState(false)
  if (loading && !data) return <Loading />
  if (!data) return <ErrorNote>{error}</ErrorNote>
  const s = data.summary
  const waiting = data.entries.filter(e => e.status === 'WAITING')
  const meeting = data.entries.filter(e => e.status === 'IN_MEETING')
  const closed = data.entries.filter(e => !['WAITING', 'IN_MEETING'].includes(e.status))

  const toggle = async (confirmed = false) => {
    if (s.active && waiting.length > 0 && !confirmed) { setConfirmClose(true); return }
    setConfirmClose(false)
    if (await run(() => api('/queue/session', { json: { active: !s.active } }), s.active ? 'Queue closed. You are shown as Away.' : 'Queue opened. Students can join now.')) void reload()
  }
  const change = async (id: number, status: string, msg: string) => {
    if (await run(() => api(`/queue/${id}/status`, { method: 'PATCH', json: { status } }), msg)) void reload()
  }
  const setAvailability = async (availability: string) => {
    if (await run(() => api('/faculty/me/availability', { method: 'PATCH', json: { availability, statusMessage: statusMessage ?? data.statusMessage } }), 'Status updated')) void reload()
  }

  return (
    <>
      <PageHeader title="Live queue" lead="Open the queue when your office hours start. Students join with a reason; you call them in order." />
      <div className="stack">
        <div className="grid grid-2">
          <div className={cx('big-toggle', s.active && 'open')}>
            <DoorOpen size={30} />
            <div style={{ flex: 1 }}><strong>{s.active ? 'Queue is open' : 'Queue is closed'}</strong><div className="small" style={{ opacity: .85 }}>{s.active ? `${s.waiting} waiting · ${s.inMeeting} in meeting · ${data.servedToday} served today` : 'Students cannot join until you open it'}</div></div>
            <Button variant={s.active ? 'secondary' : 'primary'} onClick={() => toggle()} busy={busy} data-testid="toggle-queue">{s.active ? 'Close queue' : 'Open queue'}</Button>
          </div>
          <Panel>
            <div className="form-grid" style={{ gap: 10 }}>
              <div className="row-between wrap"><span className="strong">Your door status</span>
                <Segmented label="Availability" value={data.availability} onChange={setAvailability}
                  options={[{ value: 'AVAILABLE', label: 'Available' }, { value: 'BUSY', label: 'Busy' }, { value: 'AWAY', label: 'Away' }]} />
              </div>
              <Field label="Status message (optional)" htmlFor="smsg">
                <div className="row"><input id="smsg" className="input" value={statusMessage ?? data.statusMessage ?? ''} onChange={e => setStatusMessage(e.target.value)} placeholder="Back at 3:30 PM" maxLength={200} />
                  <Button variant="secondary" onClick={() => setAvailability(data.availability)} busy={busy}>Save</Button></div>
              </Field>
            </div>
          </Panel>
        </div>

        <Panel title={`In meeting (${meeting.length})`} pad={false}>
          {meeting.length ? meeting.map(e => (
            <div className="qrow meeting" key={e.id}>
              <div className="qpos">Now</div>
              <div><div className="row"><Avatar name={e.studentName} size={30} /><strong>{e.studentName}</strong><span className="small muted">{e.studentEmail}</span></div>
                <div className="reason" style={{ marginTop: 8 }}>{e.reason}</div>
                <div className="tiny muted" style={{ marginTop: 4 }}>Started {e.startedAt ? formatTime(e.startedAt) : ''}</div></div>
              <div className="qactions"><Button variant="success" icon={<CheckCircle2 size={16} />} onClick={() => change(e.id, 'COMPLETED', `Visit with ${e.studentName} completed and saved to history.`)} busy={busy}>Complete visit</Button></div>
            </div>
          )) : <Empty title="No one in a meeting">Start the next visit from the waiting list.</Empty>}
        </Panel>

        <Panel title={`Waiting (${waiting.length})`} pad={false} action={s.active && <span className="small muted">~{s.estimatedWaitMinutes} min total at {s.visitMinutes} min per visit</span>}>
          {waiting.length ? waiting.map((e, i) => (
            <div className="qrow" key={e.id} data-testid="console-row">
              <div className="qpos">#{e.position}</div>
              <div><div className="row wrap"><Avatar name={e.studentName} size={30} /><strong>{e.studentName}</strong><span className="small muted">joined {ago(e.joinedAt)}</span></div>
                <div className="reason" style={{ marginTop: 8 }}>{e.reason}</div></div>
              <div className="qactions">
                <Button icon={<Play size={15} />} onClick={() => change(e.id, 'IN_MEETING', `${e.studentName} was notified that it's their turn.`)} busy={busy} variant={i === 0 ? 'primary' : 'secondary'}>Start visit</Button>
                <Button variant="ghost" icon={<UserX size={15} />} onClick={() => change(e.id, 'ABSENT', `${e.studentName} marked as no show.`)} busy={busy}>No show</Button>
              </div>
            </div>
          )) : <Empty icon={<ListOrdered size={22} />} title={s.active ? 'Nobody is waiting' : 'Open the queue to accept students'}>{s.active ? 'Students who join appear here in order.' : ''}</Empty>}
        </Panel>

        {confirmClose && (
          <Modal title="Close the queue?" onClose={() => setConfirmClose(false)}
            footer={<><Button variant="secondary" onClick={() => setConfirmClose(false)}>Keep it open</Button><Button onClick={() => toggle(true)} busy={busy}>Close queue</Button></>}>
            <p>{waiting.length} student(s) are still waiting. They will be removed from the queue and asked to book an appointment or send a message.</p>
          </Modal>
        )}
        {closed.length > 0 && (
          <Panel title="Earlier in this session" pad={false}>
            {closed.map(e => (
              <div className="qrow done" key={e.id}><div className="qpos">–</div><div><strong>{e.studentName}</strong><div className="small muted">{e.reason}</div></div><Status value={e.status} /></div>
            ))}
          </Panel>
        )}
      </div>
    </>
  )
}
