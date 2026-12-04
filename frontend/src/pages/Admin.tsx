import { useState } from 'react'
import { KeyRound, UserPlus } from 'lucide-react'
import { api, type Account, type TempPassword } from '../api'
import type { Session } from '../App'
import { ago, useLoad } from '../lib'
import { Badge, Button, Field, Loading, Modal, PageHeader, Panel, Segmented, useAction } from '../ui'

export function AdminPage({ session }: { session: Session }) {
  const { data, loading, reload } = useLoad(() => api<Account[]>('/admin/users'), [])
  const [role, setRole] = useState<'ALL' | 'STUDENT' | 'FACULTY' | 'ADMIN'>('ALL')
  const [creating, setCreating] = useState(false)
  const [creatingStudent, setCreatingStudent] = useState(false)
  const [temp, setTemp] = useState<TempPassword | null>(null)
  const { busy, run } = useAction()
  const rows = (data ?? []).filter(u => role === 'ALL' || u.role === role)
  return (
    <>
      <PageHeader title="Accounts" lead="Manage student and faculty accounts, reset passwords and control account access."
        actions={
  <>
    <Button icon={<UserPlus size={17} />}
      onClick={() => setCreatingStudent(true)}>
      Add student account
    </Button>

    <Button icon={<UserPlus size={17} />}
      onClick={() => setCreating(true)}>
      Add faculty account
    </Button>
  </>
} />
      <div className="filters"><Segmented label="Role" value={role} onChange={setRole} options={[{ value: 'ALL', label: 'Everyone' }, { value: 'STUDENT', label: 'Students' }, { value: 'FACULTY', label: 'Faculty' }, { value: 'ADMIN', label: 'Admins' }]} /></div>
      <Panel pad={false}>
        {loading && !data ? <Loading /> : (
          <div className="table-wrap"><table className="table">
            <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Last sign-in</th><th>Status</th><th></th></tr></thead>
            <tbody>{rows.map(u => (
              <tr key={u.id} data-testid="account-row">
                <td className="strong">{u.fullName}</td><td>{u.email}</td>
                <td><Badge tone={u.role === 'FACULTY' ? 'red' : u.role === 'ADMIN' ? 'neutral' : 'blue'}>{u.role.toLowerCase()}</Badge></td>
                <td className="small muted">{u.lastLoginAt ? ago(u.lastLoginAt) : 'Never'}</td>
                <td>{u.active ? <Badge tone="green">Active</Badge> : <Badge tone="red">Deactivated</Badge>}</td>
                <td><div className="row" style={{ justifyContent: 'flex-end' }}>
                  <Button size="sm" variant="ghost" icon={<KeyRound size={14} />} busy={busy} onClick={async () => { const r = await run(() => api<TempPassword>(`/admin/users/${u.id}/reset-password`, { method: 'POST' })); if (r) setTemp(r) }}>Reset password</Button>
                  {u.id !== session.me.id && <Button size="sm" variant={u.active ? 'danger' : 'secondary'} busy={busy} data-testid={`toggle-${u.email}`}
                    onClick={async () => { if (await run(() => api(`/admin/users/${u.id}/active`, { method: 'PATCH', json: { active: !u.active } }), u.active ? `${u.fullName} can no longer sign in` : `${u.fullName} can sign in again`)) void reload() }}>{u.active ? 'Deactivate' : 'Reactivate'}</Button>}
                </div></td>
              </tr>))}</tbody>
          </table></div>
        )}
      </Panel>
      {creatingStudent && (
  <CreateStudent
    onClose={() => setCreatingStudent(false)}
    onCreated={r => {
      setTemp(r)
      void reload()
    }}
  />
)}
      {creating && <CreateFaculty onClose={() => setCreating(false)} onCreated={r => { setTemp(r); void reload() }} />}
      {temp && (
        <Modal title="Temporary password" onClose={() => setTemp(null)} footer={<Button onClick={() => setTemp(null)}>Done</Button>}>
          <p>Give this password to <b>{temp.email}</b>. They should change it under Settings after signing in. It is shown only once.</p>
          <div className="temp-pass">{temp.temporaryPassword}</div>
        </Modal>
      )}
    </>
  )
}

function CreateFaculty({ onClose, onCreated }: { onClose: () => void; onCreated: (t: TempPassword) => void }) {
  const [f, setF] = useState({ fullName: '', email: '', title: '', department: 'Computer Science and Information Technology', office: '' })
  const { busy, run } = useAction()
  const save = async () => { const r = await run(() => api<TempPassword>('/admin/faculty', { json: f }), 'Faculty account created'); if (r) { onClose(); onCreated(r) } }
  return (
    <Modal title="Add a faculty account" onClose={onClose} footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button onClick={save} busy={busy}>Create account</Button></>}>
      <Field label="Full name" htmlFor="ff"><input id="ff" className="input" value={f.fullName} onChange={e => setF({ ...f, fullName: e.target.value })} placeholder="Dr. Jane Smith" /></Field>
      <Field label="YSU email" htmlFor="fe" hint="Must end in @ysu.edu"><input id="fe" className="input" value={f.email} onChange={e => setF({ ...f, email: e.target.value })} /></Field>
      <div className="form-row">
        <Field label="Title" htmlFor="ft"><input id="ft" className="input" value={f.title} onChange={e => setF({ ...f, title: e.target.value })} /></Field>
        <Field label="Office" htmlFor="fo"><input id="fo" className="input" value={f.office} onChange={e => setF({ ...f, office: e.target.value })} placeholder="Example Hall 300" /></Field>
      </div>
      <Field label="Department" htmlFor="fd"><input id="fd" className="input" value={f.department} onChange={e => setF({ ...f, department: e.target.value })} /></Field>
    </Modal>
  )
}
function CreateStudent({
  onClose,
  onCreated
}: {
  onClose: () => void
  onCreated: (t: TempPassword) => void
}) {
  const [f, setF] = useState({
    fullName: '',
    email: '',
    program: ''
  })

  const { busy, run } = useAction()

  const save = async () => {
    const r = await run(
      () => api<TempPassword>('/admin/students', {
        json: f
      }),
      'Student account created'
    )

    if (r) {
      onClose()
      onCreated(r)
    }
  }

  return (
    <Modal
      title="Add a student account"
      onClose={onClose}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button onClick={save} busy={busy}>
            Create account
          </Button>
        </>
      }
    >
      <Field label="Full name" htmlFor="sf">
        <input id="sf" className="input"
          value={f.fullName}
          onChange={e => setF({
            ...f, fullName: e.target.value
          })}
        />
      </Field>

      <Field label="Student email" htmlFor="se"
        hint="Must end in @student.ysu.edu">
        <input id="se" className="input"
          type="email"
          value={f.email}
          onChange={e => setF({
            ...f, email: e.target.value
          })}
        />
      </Field>

      <Field label="Program" htmlFor="sp">
        <input id="sp" className="input"
          value={f.program}
          onChange={e => setF({
            ...f, program: e.target.value
          })}
        />
      </Field>
    </Modal>
  )
}