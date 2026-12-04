import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode, type ButtonHTMLAttributes } from 'react'
import { AlertCircle, CheckCircle2, Info, Loader2, X } from 'lucide-react'
import { cx, initials } from './lib'

// ---------- toasts (UR-06 confirmations, UR-07 errors) ----------
type Toast = { id: number; kind: 'success' | 'error' | 'info'; text: string }
const ToastContext = createContext<(kind: Toast['kind'], text: string) => void>(() => {})
export const useToast = () => useContext(ToastContext)

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])
  const seq = useRef(0)
  const push = useCallback((kind: Toast['kind'], text: string) => {
    const id = ++seq.current
    setToasts(t => [...t.slice(-3), { id, kind, text }])
    window.setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), kind === 'error' ? 7000 : 4200)
  }, [])
  return (
    <ToastContext.Provider value={push}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map(t => (
          <div key={t.id} className={`toast toast-${t.kind}`} data-testid={`toast-${t.kind}`}>
            {t.kind === 'success' ? <CheckCircle2 size={18} /> : t.kind === 'error' ? <AlertCircle size={18} /> : <Info size={18} />}
            <span>{t.text}</span>
            <button className="toast-close" aria-label="Dismiss" onClick={() => setToasts(x => x.filter(y => y.id !== t.id))}><X size={14} /></button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

/** Run an async action with busy state + toast feedback. */
export function useAction() {
  const toast = useToast()
  const [busy, setBusy] = useState(false)
  const run = useCallback(async <T,>(job: () => Promise<T>, success?: string): Promise<T | undefined> => {
    setBusy(true)
    try {
      const result = await job()
      if (success) toast('success', success)
      return result
    } catch (e) {
      toast('error', e instanceof Error ? e.message : 'Something went wrong')
      return undefined
    } finally {
      setBusy(false)
    }
  }, [toast])
  return { busy, run }
}

// ---------- primitives ----------
type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'secondary' | 'ghost' | 'danger' | 'success'; size?: 'sm' | 'md' | 'lg'; busy?: boolean; icon?: ReactNode }
export function Button({ variant = 'primary', size = 'md', busy, icon, children, className, disabled, ...rest }: ButtonProps) {
  return (
    <button {...rest} disabled={disabled || busy} className={cx('btn', `btn-${variant}`, `btn-${size}`, className)}>
      {busy ? <Loader2 size={16} className="spin" /> : icon}
      {children && <span>{children}</span>}
    </button>
  )
}

export function Panel({ title, action, children, className, pad = true }: { title?: ReactNode; action?: ReactNode; children: ReactNode; className?: string; pad?: boolean }) {
  return (
    <section className={cx('panel', className)}>
      {(title || action) && <header className="panel-head"><h2>{title}</h2>{action}</header>}
      <div className={pad ? 'panel-body' : undefined}>{children}</div>
    </section>
  )
}

export function PageHeader({ title, lead, actions }: { title: string; lead?: ReactNode; actions?: ReactNode }) {
  return (
    <div className="page-header">
      <div><h1>{title}</h1>{lead && <p className="lead">{lead}</p>}</div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  )
}


export function Avatar({
  name,
  color,
  size = 40,
  userId
}: {
  name: string;
  color?: string;
  size?: number;
  userId?: number;
}) {
  const [version, setVersion] = useState(0)

  useEffect(() => {
    if (userId === undefined) return

    const refresh = () => setVersion(v => v + 1)

    window.addEventListener('officeque:photo-changed', refresh)

    return () =>
      window.removeEventListener('officeque:photo-changed', refresh)
  }, [userId])

  return (
    <span
      className="avatar"
      style={{
        background: color ?? '#3C4A5E',
        width: size,
        height: size,
        fontSize: size * 0.38,
        position: 'relative',
        overflow: 'hidden'
      }}
      aria-hidden
    >
      {initials(name)}

      {userId !== undefined && (
        <AvatarPhoto
          key={`${userId}-${version}`}
          src={`/api/profile-photos/${userId}?v=${version}`}
        />
      )}
    </span>
  )
}

function AvatarPhoto({ src }: { src: string }) {
  const [loaded, setLoaded] = useState(false)

  return (
    <img
      src={src}
      alt=""
      onLoad={() => setLoaded(true)}
      onError={() => setLoaded(false)}
      style={{
        position: 'absolute',
        inset: 0,
        width: '100%',
        height: '100%',
        objectFit: 'cover',
        borderRadius: '50%',
        opacity: loaded ? 1 : 0
      }}
    />
  )
}


const statusText: Record<string, string> = {
  AVAILABLE: 'Available', BUSY: 'Busy', AWAY: 'Away', WAITING: 'Waiting', IN_MEETING: 'In meeting', COMPLETED: 'Completed',
  LEFT: 'Left queue', ABSENT: 'No show', PENDING: 'Pending', CONFIRMED: 'Confirmed', REJECTED: 'Declined', CANCELLED: 'Cancelled',
  NORMAL: 'Normal', IMPORTANT: 'Important', URGENT: 'Urgent', OPEN: 'Queue open', CLOSED: 'Queue closed',
}
export function Status({ value }: { value: string }) {
  return <span className={`status status-${value.toLowerCase()}`}><i aria-hidden />{statusText[value] ?? value}</span>
}

export function Badge({ children, tone = 'neutral' }: { children: ReactNode; tone?: 'neutral' | 'red' | 'blue' | 'green' | 'amber' }) {
  return <span className={`badge badge-${tone}`}>{children}</span>
}

export function Empty({ icon, title, children, action }: { icon?: ReactNode; title: string; children?: ReactNode; action?: ReactNode }) {
  return (
    <div className="empty">
      {icon && <div className="empty-icon">{icon}</div>}
      <strong>{title}</strong>
      {children && <p>{children}</p>}
      {action}
    </div>
  )
}

export function Loading({ label = 'Loading' }: { label?: string }) {
  return <div className="loading"><Loader2 className="spin" size={20} /> {label}…</div>
}

export function ErrorNote({ children }: { children: ReactNode }) {
  return <div className="error-note" role="alert"><AlertCircle size={16} /> {children}</div>
}

export function Field({ label, hint, children, htmlFor }: { label: string; hint?: ReactNode; children: ReactNode; htmlFor?: string }) {
  return (
    <label className="field" htmlFor={htmlFor}>
      <span className="field-label">{label}</span>
      {children}
      {hint && <span className="field-hint">{hint}</span>}
    </label>
  )
}

export function Modal({ title, onClose, children, footer, wide }: { title: string; onClose: () => void; children: ReactNode; footer?: ReactNode; wide?: boolean }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])
  return (
    <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) onClose() }}>
      <div className={cx('modal', wide && 'modal-wide')} role="dialog" aria-modal="true" aria-label={title}>
        <header className="modal-head"><h2>{title}</h2><button className="icon-btn" aria-label="Close" onClick={onClose}><X size={18} /></button></header>
        <div className="modal-body">{children}</div>
        {footer && <footer className="modal-foot">{footer}</footer>}
      </div>
    </div>
  )
}

export function Segmented<T extends string>({ value, options, onChange, label }: { value: T; options: { value: T; label: string }[]; onChange: (v: NoInfer<T>) => void; label: string }) {
  return (
    <div className="segmented" role="radiogroup" aria-label={label}>
      {options.map(o => (
        <button key={o.value} role="radio" aria-checked={value === o.value} className={cx(value === o.value && 'on')} onClick={() => onChange(o.value)} type="button">{o.label}</button>
      ))}
    </div>
  )
}
