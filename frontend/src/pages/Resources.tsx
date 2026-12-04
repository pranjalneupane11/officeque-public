import { useState } from 'react'
import { BookOpen, Download, FileText, Trash2, Upload } from 'lucide-react'
import { api, download, type FacultyCard, type FileView } from '../api'
import type { Session } from '../App'
import { ago, bytes, useLoad } from '../lib'
import { Button, Empty, Field, Loading, Modal, PageHeader, Panel, useAction, useToast } from '../ui'

export function ResourcesPage({ session }: { session: Session }) {
  const isFaculty = session.me.role === 'FACULTY'
  const [facultyId, setFacultyId] = useState('')
  const { data, loading, reload } = useLoad(() => api<FileView[]>(`/files/materials${facultyId ? `?facultyId=${facultyId}` : ''}`), [facultyId])
  const faculty = useLoad(() => api<FacultyCard[]>('/faculty'), [])
  const [uploading, setUploading] = useState(false)
  const { busy, run } = useAction()
  const toast = useToast()
  return (
    <>
      <PageHeader title="Course resources" lead="Slides, handouts and guides shared by your professors."
        actions={isFaculty && <Button icon={<Upload size={17} />} onClick={() => setUploading(true)}>Share a file</Button>} />
      <div className="filters">
        <select className="select" value={facultyId} onChange={e => setFacultyId(e.target.value)} aria-label="Filter by professor">
          <option value="">All professors</option>{faculty.data?.map(f => <option key={f.id} value={f.id}>{f.name}</option>)}
        </select>
      </div>
      <Panel pad={false}>
        {loading && !data ? <Loading /> : data?.length ? (
          <div className="table-wrap"><table className="table">
            <thead><tr><th>File</th><th>Course</th><th>Shared by</th><th>Size</th><th></th></tr></thead>
            <tbody>{data.map(f => (
              <tr key={f.id} data-testid="resource-row">
                <td><div className="row"><FileText size={18} className="muted" /><div><div className="strong">{f.title}</div><div className="tiny muted">{f.name} · {ago(f.uploadedAt)}</div></div></div></td>
                <td>{f.course ?? '—'}</td><td>{f.facultyName}</td><td>{bytes(f.sizeBytes)}</td>
                <td style={{ textAlign: 'right' }}><div className="row" style={{ justifyContent: 'flex-end' }}>
                  <Button size="sm" variant="secondary" icon={<Download size={15} />} onClick={() => download(f).catch(e => toast('error', e.message))}>Download</Button>
                  {isFaculty && f.facultyId === session.me.facultyId && <Button size="sm" variant="ghost" icon={<Trash2 size={15} />} aria-label="Delete file" busy={busy}
                    onClick={async () => { if (await run(() => api(`/files/materials/${f.id}`, { method: 'DELETE' }).then(() => true), 'File removed')) void reload() }} />}
                </div></td>
              </tr>))}</tbody>
          </table></div>
        ) : <Empty icon={<BookOpen size={22} />} title="No files shared yet">{isFaculty ? 'Share slides or a handout so students can download them.' : 'Files your professors share will appear here.'}</Empty>}
      </Panel>
      {uploading && <UploadModal onClose={() => setUploading(false)} onSaved={reload} />}
    </>
  )
}

function UploadModal({ onClose, onSaved }: { onClose: () => void; onSaved: () => void }) {
  const [file, setFile] = useState<File | null>(null)
  const [title, setTitle] = useState('')
  const [course, setCourse] = useState('')
  const { busy, run } = useAction()
  const save = async () => {
    if (!file) return
    const fd = new FormData()
    fd.append('file', file); fd.append('title', title); fd.append('course', course)
    if (await run(() => api('/files/materials', { form: fd }), 'File shared. Students were notified.')) { onSaved(); onClose() }
  }
  return (
    <Modal title="Share a course file" onClose={onClose} footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button onClick={save} busy={busy} disabled={!file}>Share file</Button></>}>
      <Field label="File" htmlFor="mfile" hint="PDF, Word, PowerPoint, Excel, text or image · up to 10 MB"><input id="mfile" type="file" className="input" onChange={e => setFile(e.target.files?.[0] ?? null)} /></Field>
      <Field label="Title" htmlFor="mtitle"><input id="mtitle" className="input" value={title} onChange={e => setTitle(e.target.value)} placeholder="Week 12 testing slides" /></Field>
      <Field label="Course (optional)" htmlFor="mcourse"><input id="mcourse" className="input" value={course} onChange={e => setCourse(e.target.value)} placeholder="CSIS 5801" /></Field>
    </Modal>
  )
}
