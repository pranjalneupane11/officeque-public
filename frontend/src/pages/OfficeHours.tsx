import { useState } from 'react'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { api, type FacultyDetail, type Hour } from '../api'
import type { Session } from '../App'
import { DAYS, clock, cx, dayName, modeLabel, useLoad } from '../lib'
import { Button, Empty, Field, Loading, Modal, PageHeader, Panel, Segmented, useAction } from '../ui'

const todayName = () => DAYS[(new Date().getDay() + 6) % 7]

export function WeekSchedule({ hours, onEdit }: { hours: Hour[]; onEdit?: (h: Hour) => void }) {
  const days = DAYS.slice(0, 5).concat(hours.some(h => h.dayOfWeek === 'SATURDAY' || h.dayOfWeek === 'SUNDAY') ? ['SATURDAY', 'SUNDAY'] : [])
  return (
    <div className="week" style={days.length > 5 ? { gridTemplateColumns: 'repeat(7, minmax(0, 1fr))' } : undefined}>
      {days.map(d => (
        <div key={d} className={cx('week-day', d === todayName() && 'today')}>
          <h4>{dayName(d)}{d === todayName() ? ' · today' : ''}</h4>
          {hours.filter(h => h.dayOfWeek === d).map(h => (
            <div key={h.id} className={cx('block', h.mode === 'VIRTUAL' && 'virtual', h.mode === 'BY_APPOINTMENT' && 'byappt')}
              role={onEdit ? 'button' : undefined} tabIndex={onEdit ? 0 : undefined} onClick={onEdit ? () => onEdit(h) : undefined}
              style={onEdit ? { cursor: 'pointer' } : undefined} title={h.note ?? undefined}>
              <strong>{clock(h.startTime)} – {clock(h.endTime)}</strong>
              {modeLabel[h.mode]}{h.location ? ` · ${h.location}` : ''}
            </div>
          ))}
        </div>
      ))}
    </div>
  )
}

type HourForm = { dayOfWeek: string; startTime: string; endTime: string; mode: Hour['mode']; location: string; note: string }

function HourModal({ hour, defaultLocation, onClose, onSaved }: { hour: Hour | null; defaultLocation: string; onClose: () => void; onSaved: () => void }) {
  const [form, setForm] = useState<HourForm>(hour
    ? { dayOfWeek: hour.dayOfWeek, startTime: hour.startTime.slice(0, 5), endTime: hour.endTime.slice(0, 5), mode: hour.mode, location: hour.location ?? '', note: hour.note ?? '' }
    : { dayOfWeek: 'MONDAY', startTime: '14:00', endTime: '15:00', mode: 'IN_PERSON', location: defaultLocation, note: '' })
  const { busy, run } = useAction()
  const set = <K extends keyof HourForm>(k: K, v: HourForm[K]) => setForm(f => ({ ...f, [k]: v }))
  const save = async () => {
    const ok = await run(() => hour ? api(`/faculty/me/hours/${hour.id}`, { method: 'PUT', json: form }) : api('/faculty/me/hours', { json: form }),
      hour ? 'Office hours updated. Students were notified.' : 'Office hours added. Students were notified.')
    if (ok !== undefined) { onSaved(); onClose() }
  }
  const remove = async () => {
    if (!hour) return
    const ok = await run(() => api(`/faculty/me/hours/${hour.id}`, { method: 'DELETE' }).then(() => true), 'Office hours removed. Students were notified.')
    if (ok) { onSaved(); onClose() }
  }
  return (
    <Modal title={hour ? 'Edit office hours' : 'Add office hours'} onClose={onClose}
      footer={<>{hour && <Button variant="danger" icon={<Trash2 size={16} />} onClick={remove} busy={busy} style={{ marginRight: 'auto' }}>Remove</Button>}
        <Button variant="secondary" onClick={onClose}>Cancel</Button><Button onClick={save} busy={busy}>{hour ? 'Save changes' : 'Add hours'}</Button></>}>
      <Field label="Day" htmlFor="day">
        <select id="day" className="select" value={form.dayOfWeek} onChange={e => set('dayOfWeek', e.target.value)}>{DAYS.map(d => <option key={d} value={d}>{dayName(d)}</option>)}</select>
      </Field>
      <div className="form-row">
        <Field label="Starts" htmlFor="start"><input id="start" type="time" className="input" value={form.startTime} onChange={e => set('startTime', e.target.value)} /></Field>
        <Field label="Ends" htmlFor="end"><input id="end" type="time" className="input" value={form.endTime} onChange={e => set('endTime', e.target.value)} /></Field>
      </div>
      <Field label="Type">
        <Segmented label="Type" value={form.mode} onChange={v => set('mode', v)} options={[{ value: 'IN_PERSON', label: 'In person' }, { value: 'VIRTUAL', label: 'Virtual' }, { value: 'BY_APPOINTMENT', label: 'By appointment' }]} />
      </Field>
      <Field label="Location or meeting link" htmlFor="loc" hint="For example Example Hall 322, Webex or Teams"><input id="loc" className="input" value={form.location} onChange={e => set('location', e.target.value)} /></Field>
      <Field label="Note (optional)" htmlFor="note"><input id="note" className="input" value={form.note} onChange={e => set('note', e.target.value)} maxLength={200} /></Field>
    </Modal>
  )
}

export function OfficeHoursPage({ session }: { session: Session }) {
  const { data, loading, reload } = useLoad(() => api<FacultyDetail>('/faculty/me'), [session.me.id])
  const [editing, setEditing] = useState<Hour | null | 'new'>(null)
  if (loading && !data) return <Loading />
  if (!data) return <Empty title="No faculty profile" />
  return (
    <>
      <PageHeader title="My office hours" lead="Post your weekly schedule. Students see changes immediately on your door sign and get a notification."
        actions={<Button icon={<Plus size={17} />} onClick={() => setEditing('new')}>Add office hours</Button>} />
      <div className="stack">
        <Panel title="Weekly schedule" action={<span className="small muted">Select a block to edit or remove it</span>}>
          {data.hours.length ? <WeekSchedule hours={data.hours} onEdit={h => setEditing(h)} /> : <Empty title="No hours posted yet" action={<Button icon={<Plus size={16} />} onClick={() => setEditing('new')}>Add your first block</Button>}>Students can still book appointments and message you.</Empty>}
        </Panel>
        <div className="grid grid-2">
          <ProfileForm detail={data} onSaved={reload} />
          <Panel title="All posted blocks" pad={false}>
            {data.hours.map(h => (
              <div className="list-item" key={h.id}>
                <div className="grow"><div className="strong">{dayName(h.dayOfWeek)} · {clock(h.startTime)} – {clock(h.endTime)}</div><div className="small muted">{modeLabel[h.mode]}{h.location ? ` · ${h.location}` : ''}</div></div>
                <Button size="sm" variant="ghost" icon={<Pencil size={15} />} onClick={() => setEditing(h)} aria-label="Edit" />
              </div>
            ))}
            {!data.hours.length && <Empty title="Nothing posted" />}
          </Panel>
        </div>
      </div>
      {editing && <HourModal hour={editing === 'new' ? null : editing} defaultLocation={data.card.office ?? ''} onClose={() => setEditing(null)} onSaved={reload} />}
    </>
  )
}

function ProfileForm({ detail, onSaved }: { detail: FacultyDetail; onSaved: () => void }) {
  const [form, setForm] = useState({
    title: detail.card.title ?? '', office: detail.card.office ?? '', phone: detail.card.phone ?? '',
    officeHoursNote: detail.officeHoursNote ?? '', courses: detail.courses.join('\n'), visitMinutes: detail.visitMinutes,
  })
  const { busy, run } = useAction()
  const set = (k: keyof typeof form, v: string | number) => setForm(f => ({ ...f, [k]: v }))
  return (
    <Panel title="Door sign details">
      <form className="form-grid" onSubmit={async e => { e.preventDefault(); if (await run(() => api('/faculty/me/profile', { method: 'PUT', json: form }), 'Profile saved')) onSaved() }}>
        <div className="form-row">
          <Field label="Title" htmlFor="ptitle"><input id="ptitle" className="input" value={form.title} onChange={e => set('title', e.target.value)} /></Field>
          <Field label="Phone" htmlFor="pphone"><input id="pphone" className="input" value={form.phone} onChange={e => set('phone', e.target.value)} /></Field>
        </div>
        <Field label="Office location" htmlFor="poffice"><input id="poffice" className="input" value={form.office} onChange={e => set('office', e.target.value)} /></Field>
        <Field label="Note shown under your hours" htmlFor="pnote"><textarea id="pnote" className="textarea" value={form.officeHoursNote} onChange={e => set('officeHoursNote', e.target.value)} /></Field>
        <Field label="Courses (one per line)" htmlFor="pcourses" hint="Format: CSIS 5801 | T-TH 11:00 AM | Demo Hall 1112"><textarea id="pcourses" className="textarea" value={form.courses} onChange={e => set('courses', e.target.value)} /></Field>
        <Field label="Average visit length (minutes)" htmlFor="pvisit" hint="Used for the estimated wait shown to students"><input id="pvisit" type="number" min={2} max={60} className="input" value={form.visitMinutes} onChange={e => set('visitMinutes', Number(e.target.value))} /></Field>
        <div><Button type="submit" busy={busy}>Save details</Button></div>
      </form>
    </Panel>
  )
}
