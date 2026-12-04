import { useState, type FormEvent } from 'react'
import { Eye, EyeOff, LogIn, UserPlus } from 'lucide-react'
import { api, type AuthConfig, type Me } from '../api'
import { go } from '../lib'
import { Button, ErrorNote, Field } from '../ui'


export function AuthPage({ config, mode, onSignedIn }: { config: AuthConfig; mode: 'login' | 'register'; onSignedIn: (me: Me) => void }) {
  return (
    <div className="auth">
      <section className="auth-art">
       <a className="brand" href="#/login" style={{ padding: 0 }}>
  <span className="brand-mark" aria-hidden />
  <span>
    <span className="brand-name">OfficeQue</span>
    <span className="brand-sub">
      YSU · Software Engineering Project
    </span>
  </span>
</a>
        <div>
          <h1>Connecting students and faculty.</h1>
          <p>
  Your campus connection starts here. Discover faculty
  office hours, join live queues, schedule appointments
  and stay connected from any device.
</p>
        </div>
        <div className="sign-demo" aria-hidden>
          <div className="door-band">
           <div><h1>Faculty Office Hours</h1><p>Illustrative preview</p></div>
<div className="door-room"><small>Room</small><strong>101</strong></div>
          </div>
          <div className="door-slide"><span className="on-available">AVAILABLE</span><span>BUSY</span><span>AWAY</span></div>
          <div className="sign-demo-rows">
            <div><span>Tuesday</span><b>2:00 – 4:00 PM</b></div>
            <div><span>Wednesday · Webex</span><b>2:00 – 4:00 PM</b></div>
            <div><span>Thursday</span><b>2:00 – 3:00 PM</b></div>
          </div>
        </div>
      </section>
      <section className="auth-form">
      {mode === 'register' && (config.demoMode || config.otpEnabled) ? (
  <RegisterForm
    onSignedIn={onSignedIn}
    otpEnabled={config.otpEnabled}
  />
) : (
  <LoginForm config={config} onSignedIn={onSignedIn} />
)}
      </section>
    </div>
  )
}

function PasswordInput({ id, value, onChange, autoComplete }: { id: string; value: string; onChange: (v: string) => void; autoComplete: string }) {
  const [show, setShow] = useState(false)
  return (
    <div className="pw-wrap">
      <input id={id} className="input" type={show ? 'text' : 'password'} value={value} onChange={e => onChange(e.target.value)} autoComplete={autoComplete} required />
      <button type="button" className="icon-btn" aria-label={show ? 'Hide password' : 'Show password'} onClick={() => setShow(s => !s)}>{show ? <EyeOff size={16} /> : <Eye size={16} />}</button>
    </div>
  )
}

function LoginForm({ config, onSignedIn }: { config: AuthConfig; onSignedIn: (me: Me) => void }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const ssoDenied = window.location.hash.includes('sso=denied')

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const me = await api<Me>('/auth/login', { json: { email, password }, quiet401: true })
      onSignedIn(me)
      go('/dashboard')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Sign-in failed')
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <div>
        <h2>Sign in</h2>
        <p className="muted" style={{ marginTop: 6 }}>
  Sign in with your registered university email and
  OfficeQue password. Do not use your university
  account password.
</p>
      </div>
      {config.ssoEnabled && (
  <>
    <a className="sso-btn" href="/oauth2/authorization/ysu">
      <MsLogo /> Continue with YSU Microsoft 365
    </a>
    <div className="divider">
      or sign in with your OfficeQue password
    </div>
  </>
)}

{ssoDenied && (
  <ErrorNote>
    Your Microsoft account has no active OfficeQue account.
    Ask the administrator to add you.
  </ErrorNote>
)}
      <form onSubmit={submit} noValidate>
        <Field label="YSU email" htmlFor="email">
          <input id="email" className="input" type="email" value={email} onChange={e => setEmail(e.target.value)} placeholder="jdoe01@student.ysu.edu" autoComplete="username" required />
        </Field>
        <Field label="Password" htmlFor="password"><PasswordInput id="password" value={password} onChange={setPassword} autoComplete="current-password" /></Field>
        {error && <ErrorNote>{error}</ErrorNote>}
        <Button type="submit" size="lg" busy={busy} icon={<LogIn size={18} />}>Sign in</Button>
{(config.demoMode || config.otpEnabled) && (
  <p className="small muted">
    New student?{' '}
    <a href="#/register">Create your OfficeQue account</a>
  </p>
)}

{!config.demoMode && (
  <div style={{ marginTop: 24 }}>
    <h3 style={{ marginBottom: 8 }}>
      Need assistance?
    </h3>

    <p className="small muted">
      Faculty members and students needing help
      can request an account from the administrator.
    </p>

    <a
      className="sso-btn"
      style={{ marginTop: 12 }}
      href="mailto:contact@example.invalid?subject=OfficeQue%20Account%20Request"
    >
      <UserPlus size={18} />
      Request an Account
    </a>
  </div>
)}


<p className="small muted" style={{ marginTop: 20 }}>
  OfficeQue is an academic project, not an official
  YSU service. Do not share your university password.
</p>

      </form>

    </>
  )
}


function RegisterForm({
  onSignedIn,
  otpEnabled
}: {
  onSignedIn: (me: Me) => void
  otpEnabled: boolean
}) {
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    program: '',
    password: '',
    confirm: '',
    code: ''
  })

  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [sending, setSending] = useState(false)

  const set = (k: keyof typeof form) =>
    (v: string) => setForm(f => ({ ...f, [k]: v }))

  const sendCode = async () => {
    setError(null)
    setNotice(null)

    if (!/^[^\s@]+@student\.ysu\.edu$/i.test(form.email.trim())) {
      setError('Enter a valid YSU student email address.')
      return
    }

    setSending(true)

    try {
      const result = await api<{ message: string }>(
        '/auth/otp/send',
        {
          json: { email: form.email.trim() },
          quiet401: true
        }
      )

      set('code')('')
      setNotice(result.message)

    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to send verification code.'
      )
    } finally {
      setSending(false)
    }
  }

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (sending || busy) return

    setError(null)

    if (form.password !== form.confirm) {
      setError('The two passwords do not match')
      return
    }

    if (otpEnabled && !/^[0-9]{6}$/.test(form.code)) {
      setError('Enter your six-digit verification code.')
      return
    }

    setBusy(true)

    try {
      const me = await api<Me>('/auth/register', {
        json: {
          fullName: form.fullName,
          email: form.email,
          program: form.program,
          password: form.password,
          code: otpEnabled ? form.code : undefined
        },
        quiet401: true
      })

      onSignedIn(me)
      go('/dashboard')

    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Registration failed'
      )
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <div>
        <h2>Create a student account</h2>

        <p className="muted" style={{ marginTop: 6 }}>
          Students register with an @student.ysu.edu
          address. Faculty accounts are set up by
          the OfficeQue administrator.
        </p>
      </div>

      <form onSubmit={submit} noValidate>

        <Field label="Full name" htmlFor="fullName">
          <input
            id="fullName"
            className="input"
            value={form.fullName}
            onChange={e => set('fullName')(e.target.value)}
            autoComplete="name"
            required
          />
        </Field>

        <Field label="YSU student email" htmlFor="regEmail">
          <input
            id="regEmail"
            className="input"
            type="email"
            value={form.email}
            onChange={e => {
              setForm(f => ({
                ...f,
                email: e.target.value,
                code: ''
              }))
              setNotice(null)
            }}
            placeholder="jdoe01@student.ysu.edu"
            autoComplete="email"
            disabled={sending || busy}
            required
          />
        </Field>

        {otpEnabled && (
          <div style={{ marginBottom: 16 }}>

            <button
              type="button"
              className="sso-btn"
              disabled={sending || busy}
              onClick={sendCode}
              style={{
                width: '100%',
                cursor: sending || busy
                  ? 'not-allowed'
                  : 'pointer'
              }}
            >
              {sending
                ? 'Sending verification code...'
                : 'Send verification code'}
            </button>

            {notice && (
              <p
                role="status"
                className="small"
                style={{
                  color: '#15803d',
                  marginTop: 12
                }}
              >
                {notice}
              </p>
            )}

            <div style={{ marginTop: 16 }}>
              <Field
                label="Verification code"
                htmlFor="verificationCode"
              >
                <input
                  id="verificationCode"
                  className="input"
                  type="text"
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  maxLength={6}
                  placeholder="Enter 6-digit code"
                  value={form.code}
                  onChange={e =>
                    set('code')(
                      e.target.value
                        .replace(/[^0-9]/g, '')
                    )
                  }
                  required
                />
              </Field>
            </div>

            <p className="small muted">
              Your code expires after 5 minutes.
              Check your Junk or Spam folder if
              you cannot find the email.
              Wait 60 seconds before requesting
              another code.
            </p>

          </div>
        )}

        <Field label="Program (optional)" htmlFor="program">
          <input
            id="program"
            className="input"
            value={form.program}
            onChange={e => set('program')(e.target.value)}
            placeholder="B.S. Computer Science"
          />
        </Field>

        <div className="form-row">

          <Field
            label="Password"
            htmlFor="regPassword"
            hint="8+ characters with a letter and a number"
          >
            <PasswordInput
              id="regPassword"
              value={form.password}
              onChange={set('password')}
              autoComplete="new-password"
            />
          </Field>

          <Field
            label="Confirm password"
            htmlFor="confirm"
          >
            <PasswordInput
              id="confirm"
              value={form.confirm}
              onChange={set('confirm')}
              autoComplete="new-password"
            />
          </Field>

        </div>

        {error && <ErrorNote>{error}</ErrorNote>}

        <Button
          type="submit"
          size="lg"
          busy={busy}
          disabled={sending}
          icon={<UserPlus size={18} />}
        >
          Create account
        </Button>

        <p className="small muted">
          Already registered? <a href="#/login">Sign in</a>
        </p>

        {otpEnabled && (
          <p className="small muted">
            Need help?{' '}
            <a href="mailto:contact@example.invalid">
              Contact OfficeQue
            </a>
          </p>
        )}

        <p className="small muted">
          Academic project, not an official YSU service.
          Do not use your university account password.
        </p>

      </form>
    </>
  )
}



function MsLogo() {
  return <span className="ms-logo" aria-hidden><i style={{ background: '#f25022' }} /><i style={{ background: '#7fba00' }} /><i style={{ background: '#00a4ef' }} /><i style={{ background: '#ffb900' }} /></span>
}
