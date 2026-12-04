import { useState } from 'react'
import { KeyRound, LogOut } from 'lucide-react'
import { api } from '../api'
import type { Session } from '../App'
import { Avatar, Button, Field, PageHeader, Panel, useAction } from '../ui'

export function SettingsPage({ session }: { session: Session }) {
  const { me } = session
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirm: '' })
  const { busy, run } = useAction()

const { busy: photoBusy, run: runPhoto } = useAction()

const uploadPhoto = async (file: File) => {
  const formData = new FormData()
  formData.append('file', file)

  const success = await runPhoto(
    () => api('/profile-photos/me', {
      form: formData
    }).then(() => true),
    'Profile picture updated'
  )

  if (success) {
    window.dispatchEvent(
      new Event('officeque:photo-changed')
    )
  }
}

const removePhoto = async () => {
  const success = await runPhoto(
    () => api('/profile-photos/me', {
      method: 'DELETE'
    }).then(() => true),
    'Profile picture removed'
  )

  if (success) {
    window.dispatchEvent(
      new Event('officeque:photo-changed')
    )
  }
}

const [error, setError] = useState<string | null>(null)
  const save = async () => {
    setError(null)
    if (form.newPassword !== form.confirm) { setError('The new passwords do not match'); return }
    if (await run(() => api('/auth/password', { json: { currentPassword: form.currentPassword, newPassword: form.newPassword } }).then(() => true), 'Password changed')) {
      setForm({ currentPassword: '', newPassword: '', confirm: '' })
    }
  }
  return (
    <>
      <PageHeader title="Settings" />
      <div className="grid grid-2">
        <Panel title="Your account">
          <div className="row" style={{ gap: 16 }}>
            <Avatar
  name={me.fullName}
  userId={me.id}
  size={80}
  color={me.role === 'FACULTY' ? '#A6192E' : '#2D5B8A'}
/>
            <div><div className="strong">{me.fullName}</div><div className="small muted">{me.email}</div><div className="small muted">{me.role === 'FACULTY' ? 'Faculty' : me.role === 'ADMIN' ? 'Administrator' : 'Student'}{me.program ? ` · ${me.program}` : ''}</div></div>
          </div>
          <div className="profile-photo-controls">
  <strong>Profile picture</strong>

  <input
    className="input"
    type="file"
    accept="image/jpeg,image/png"
    aria-label="Upload profile picture"
    disabled={photoBusy}
    onChange={e => {
      const file = e.currentTarget.files?.[0]
      e.currentTarget.value = ''
      if (file) void uploadPhoto(file)
    }}
  />

  <p className="tiny muted">
    Optional · JPG or PNG · Maximum 2 MB
  </p>

  <div>
    <Button
      variant="secondary"
      busy={photoBusy}
      onClick={() => void removePhoto()}
    >
      Remove profile picture
    </Button>
  </div>
</div>
          <div style={{ marginTop: 18 }} className="row wrap">
            {me.role === 'FACULTY' && <a className="btn btn-secondary btn-md" href="#/office-hours">Edit door sign and hours</a>}
            <Button variant="danger" icon={<LogOut size={16} />} onClick={() => void session.signOut()}>Sign out</Button>
          </div>
        </Panel>
        <Panel title="Change password" action={<KeyRound size={18} className="muted" />}>
          <form className="form-grid" onSubmit={e => { e.preventDefault(); void save() }}>
            <Field label="Current password" htmlFor="cp"><input id="cp" type="password" className="input" value={form.currentPassword} onChange={e => setForm(f => ({ ...f, currentPassword: e.target.value }))} autoComplete="current-password" /></Field>
            <Field label="New password" htmlFor="np" hint="8+ characters with a letter and a number"><input id="np" type="password" className="input" value={form.newPassword} onChange={e => setForm(f => ({ ...f, newPassword: e.target.value }))} autoComplete="new-password" /></Field>
            <Field label="Confirm new password" htmlFor="cnp"><input id="cnp" type="password" className="input" value={form.confirm} onChange={e => setForm(f => ({ ...f, confirm: e.target.value }))} autoComplete="new-password" /></Field>
            {error && <div className="error-note">{error}</div>}
            <div><Button type="submit" busy={busy}>Change password</Button></div>
          </form>
        </Panel>
      </div>
    </>
  )
}
