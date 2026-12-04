import { useState } from 'react'
import { Megaphone, Paperclip, Pencil, Pin, Plus, Trash2 } from 'lucide-react'
import { api, download, type Announcement, type FacultyCard } from '../api'
import type { Session } from '../App'
import { ago, bytes, categoryLabel, cx, useLoad } from '../lib'
import { Avatar, Badge, Button, Empty, Field, Loading, Modal, PageHeader, Panel, Segmented, useAction, useToast } from '../ui'

const categories = ['GENERAL', 'OFFICE_HOURS', 'ASSIGNMENT', 'EXAM', 'CANCELLATION'] as const

export function AnnouncementItem({ a, mine, onEdit, onDelete }: { a: Announcement; mine?: boolean; onEdit?: () => void; onDelete?: () => void }) {
  const toast = useToast()
  return (
    <article className={cx('ann', a.priority === 'URGENT' && 'urgent', a.priority === 'IMPORTANT' && 'important')} data-testid="announcement">
      <div className="ann-head">
        <Avatar name={a.facultyName} color={a.avatarColor} size={38} />
        <div className="grow">
          <div className="ann-meta">
            <a href={`#/faculty/${a.facultyId}`} className="strong" style={{ color: 'var(--ink)', textDecoration: 'none' }}>{a.facultyName}</a>
            <span>{ago(a.createdAt)}{a.updatedAt ? ' · edited' : ''}</span>
          </div>
          <h3 style={{ marginTop: 4 }}>{a.pinned && <Pin size={15} style={{ verticalAlign: '-2px', marginRight: 6, color: 'var(--red)' }} aria-label="Pinned" />}{a.title}</h3>
        </div>
        {mine && <div className="row"><Button size="sm" variant="ghost" icon={<Pencil size={15} />} onClick={onEdit} aria-label="Edit announcement" /><Button size="sm" variant="ghost" icon={<Trash2 size={15} />} onClick={onDelete} aria-label="Delete announcement" /></div>}
      </div>
      <div className="ann-meta">
        {a.priority !== 'NORMAL' && <Badge tone={a.priority === 'URGENT' ? 'red' : 'amber'}>{a.priority === 'URGENT' ? 'Urgent' : 'Important'}</Badge>}
        <Badge tone={a.category === 'CANCELLATION' ? 'red' : a.category === 'OFFICE_HOURS' ? 'green' : a.category === 'EXAM' ? 'amber' : 'blue'}>{categoryLabel[a.category]}</Badge>
        {a.course && <Badge>{a.course}</Badge>}
      </div>
      <p className="ann-body">{a.body}</p>
      {a.attachment && (
        <button className="attach" onClick={() => download(a.attachment!).catch(e => toast('error', e.message))}>
          <span className="file-ic"><Paperclip size={16} /></span><span><b>{a.attachment.name}</b><br /><span className="tiny muted">{bytes(a.attachment.sizeBytes)} · Download</span></span>
        </button>
      )}
    </article>
  )
}

export function AnnouncementsPage({ session }: { session: Session }) {
  const isFaculty = session.me.role === 'FACULTY'
  const [facultyId, setFacultyId] = useState('')
  const [category, setCategory] = useState('')
  const [search, setSearch] = useState('')
  const [scope, setScope] = useState<'all' | 'mine'>('all')
  const effectiveFaculty = scope === 'mine' && session.me.facultyId ? String(session.me.facultyId) : facultyId
  const { data, loading, reload } = useLoad(() => api<Announcement[]>(`/announcements?facultyId=${effectiveFaculty}&category=${category}&search=${encodeURIComponent(search)}`), [effectiveFaculty, category, search], 20000)
  const faculty = useLoad(() => session.me.role === 'ADMIN' ? Promise.resolve([] as FacultyCard[]) : api<FacultyCard[]>('/faculty'), [])
  const [editing, setEditing] = useState<Announcement | 'new' | null>(null)
  const [deleting, setDeleting] = useState<Announcement | null>(null)
  const { busy, run } = useAction()

  return (
    <>
      <PageHeader title="Announcements" lead="Notices from your professors: deadlines, exam reminders, office-hour changes and cancellations."
        actions={isFaculty && <Button icon={<Plus size={17} />} onClick={() => setEditing('new')} data-testid="new-announcement">New announcement</Button>} />
      <div className="filters">
        {isFaculty && <Segmented label="Show" value={scope} onChange={setScope} options={[{ value: 'all', label: 'Everyone' }, { value: 'mine', label: 'My posts' }]} />}
        {scope === 'all' && faculty.data && faculty.data.length > 0 && (
          <select className="select" value={facultyId} onChange={e => setFacultyId(e.target.value)} aria-label="Filter by professor">
            <option value="">All professors</option>{faculty.data.map(f => <option key={f.id} value={f.id}>{f.name}</option>)}
          </select>
        )}
        <select className="select" value={category} onChange={e => setCategory(e.target.value)} aria-label="Filter by category">
          <option value="">All categories</option>{categories.map(c => <option key={c} value={c}>{categoryLabel[c]}</option>)}
        </select>
        <input className="input" value={search} onChange={e => setSearch(e.target.value)} placeholder="Search announcements" aria-label="Search announcements" />
      </div>
      <Panel pad={false}>
        {loading && !data ? <Loading /> : data && data.length ? data.map(a => (
          <AnnouncementItem key={a.id} a={a} mine={isFaculty && a.facultyId === session.me.facultyId} onEdit={() => setEditing(a)} onDelete={() => setDeleting(a)} />
        )) : <Empty icon={<Megaphone size={22} />} title="No announcements match">Clear the filters to see every notice.</Empty>}
      </Panel>
      {editing && <AnnouncementEditor existing={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onSaved={reload} />}
      {deleting && (
        <Modal title="Delete this announcement?" onClose={() => setDeleting(null)}
          footer={<><Button variant="secondary" onClick={() => setDeleting(null)}>Keep it</Button>
            <Button variant="danger" busy={busy} onClick={async () => { if (await run(() => api(`/announcements/${deleting.id}`, { method: 'DELETE' }).then(() => true), 'Announcement deleted')) { setDeleting(null); void reload() } }}>Delete</Button></>}>
          <p><b>{deleting.title}</b> will be removed for every student.</p>
        </Modal>
      )}
    </>
  )
}

function AnnouncementEditor({ existing, onClose, onSaved }: { existing: Announcement | null; onClose: () => void; onSaved: () => void }) {
  const [form, setForm] = useState({
    title: existing?.title ?? '', body: existing?.body ?? '', category: existing?.category ?? 'GENERAL',
    priority: existing?.priority ?? 'NORMAL', course: existing?.course ?? '', pinned: existing?.pinned ?? false,
  })
  const [file, setFile] = useState<File | null>(null)
  const { busy, run } = useAction()
  const set = <K extends keyof typeof form>(k: K, v: (typeof form)[K]) => setForm(f => ({ ...f, [k]: v }))
  const save = async () => {
    const job = existing
      ? () => api(`/announcements/${existing.id}`, { method: 'PUT', json: form })
      : () => {
        const fd = new FormData()
        Object.entries(form).forEach(([k, v]) => fd.append(k, String(v)))
        if (file) fd.append('file', file)
        return api('/announcements', { form: fd })
      }
    if (await run(job, existing ? 'Announcement updated' : 'Announcement published. Students were notified.')) { onSaved(); onClose() }
  }
  return (
    <Modal wide title={existing ? 'Edit announcement' : 'New announcement'} onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button onClick={save} busy={busy} data-testid="publish-announcement">{existing ? 'Save changes' : 'Publish'}</Button></>}>
      <Field label="Title" htmlFor="atitle"><input id="atitle" className="input" value={form.title} onChange={e => set('title', e.target.value)} maxLength={140} placeholder="Office hours moved to Webex this Thursday" /></Field>
      <Field label="Message" htmlFor="abody"><textarea id="abody" className="textarea" style={{ minHeight: 140 }} value={form.body} onChange={e => set('body', e.target.value)} maxLength={6000} /></Field>
      <div className="form-row">
        <Field label="Category" htmlFor="acat"><select id="acat" className="select" value={form.category} onChange={e => set('category', e.target.value as typeof form.category)}>{categories.map(c => <option key={c} value={c}>{categoryLabel[c]}</option>)}</select></Field>
        <Field label="Course (optional)" htmlFor="acourse"><input id="acourse" className="input" value={form.course} onChange={e => set('course', e.target.value)} placeholder="CSIS 5801" maxLength={40} /></Field>
      </div>
      <Field label="Priority"><Segmented label="Priority" value={form.priority} onChange={v => set('priority', v)} options={[{ value: 'NORMAL', label: 'Normal' }, { value: 'IMPORTANT', label: 'Important' }, { value: 'URGENT', label: 'Urgent' }]} /></Field>
      <label className="check"><input type="checkbox" checked={form.pinned} onChange={e => set('pinned', e.target.checked)} /> Pin to the top of the list</label>
      {!existing && (
        <Field label="Attachment (optional)" htmlFor="afile" hint="PDF, Word, PowerPoint, Excel, text or image · up to 10 MB">
          <input id="afile" type="file" className="input" onChange={e => setFile(e.target.files?.[0] ?? null)} accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.txt,.csv,.md,.png,.jpg,.jpeg" />
        </Field>
      )}
    </Modal>
  )
}
