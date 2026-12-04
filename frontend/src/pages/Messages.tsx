import { useEffect, useMemo, useRef, useState } from 'react'
import { ArrowLeft, MessageSquare, Paperclip, Send, X } from 'lucide-react'
import { api, download, type Contact, type Conversation, type Message } from '../api'
import type { Session } from '../App'
import { ago, bytes, cx, formatFullDay, formatTime, go, useLoad } from '../lib'
import { Avatar, Button, Empty, Loading, PageHeader, useAction, useToast } from '../ui'

export function MessagesPage({ session, peerId, onRead }: { session: Session; peerId: number | null; onRead: () => void }) {
  const conversations = useLoad(() => api<Conversation[]>('/messages/conversations'), [], 6000)
  const contacts = useLoad(() => api<Contact[]>('/messages/contacts'), [])
  const [filter, setFilter] = useState('')
  const isStudent = session.me.role === 'STUDENT'

  const list = useMemo(() => {
    const convs = conversations.data ?? []
    const q = filter.trim().toLowerCase()
    const known = new Set(convs.map(c => c.peer.userId))
    const extra = q ? (contacts.data ?? []).filter(c => !known.has(c.userId) && (c.name.toLowerCase().includes(q) || c.email.includes(q))) : []
    return { convs: convs.filter(c => !q || c.peer.name.toLowerCase().includes(q)), extra }
  }, [conversations.data, contacts.data, filter])

  const peer = conversations.data?.find(c => c.peer.userId === peerId)?.peer ?? contacts.data?.find(c => c.userId === peerId) ?? null

  return (
    <>
      <PageHeader title="Messages" lead={isStudent ? 'Private conversations with your professors. Attach files up to 10 MB.' : 'Private conversations with students.'} />
      <div className={cx('chat', peerId && 'has-thread')}>
        <div className="chat-list">
          <div className="chat-list-head">
            <input className="input" value={filter} onChange={e => setFilter(e.target.value)} placeholder={isStudent ? 'Search or start a chat with a professor' : 'Search or start a chat with a student'} aria-label="Search people" />
          </div>
          <div className="chat-items">
            {conversations.loading && !conversations.data && <Loading />}
            {list.convs.map(c => (
              <button key={c.peer.userId} className={cx('chat-item', c.peer.userId === peerId && 'on')} onClick={() => go(`/messages/${c.peer.userId}`)} data-testid="conversation">
                <Avatar name={c.peer.name} color={c.peer.avatarColor} size={38} />
                <div className="grow"><div className="row-between"><strong className="truncate">{c.peer.name}</strong><span className="tiny muted">{ago(c.lastAt)}</span></div>
                  <span className="truncate">{c.lastFromMe ? 'You: ' : ''}{c.lastMessage}</span></div>
                {c.unread > 0 && <span className="unread-pill">{c.unread}</span>}
              </button>
            ))}
            {list.extra.length > 0 && <div className="nav-group" style={{ color: 'var(--slate)' }}>Start a new conversation</div>}
            {list.extra.map(c => (
              <button key={c.userId} className="chat-item" onClick={() => { setFilter(''); go(`/messages/${c.userId}`) }}>
                <Avatar name={c.name} color={c.avatarColor} size={38} />
                <div className="grow"><strong className="truncate">{c.name}</strong><span className="truncate">{c.subtitle}</span></div>
              </button>
            ))}
            {conversations.data && conversations.data.length === 0 && !filter && (
              <Empty title="No conversations yet">{isStudent ? 'Type a professor’s name above, or use Send a message on their profile.' : 'Type a student’s name above to start a conversation.'}</Empty>
            )}
          </div>
        </div>
        {peerId && peer ? <Thread key={peerId} peer={peer} onChange={() => { void conversations.reload(); onRead() }} />
          : <div className="thread"><Empty icon={<MessageSquare size={22} />} title="Select a conversation">Messages are visible only to you and the other person.</Empty></div>}
      </div>
    </>
  )
}

function Thread({ peer, onChange }: { peer: Contact; onChange: () => void }) {
  const { data, loading, reload } = useLoad(() => api<Message[]>(`/messages/thread/${peer.userId}`), [peer.userId], 4000)
  const [text, setText] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const { busy, run } = useAction()
  const toast = useToast()
  const bottom = useRef<HTMLDivElement>(null)
  const fileInput = useRef<HTMLInputElement>(null)
  const count = data?.length ?? 0
  useEffect(() => { bottom.current?.scrollIntoView({ block: 'end' }) }, [count])
  useEffect(() => { if (data) onChange() }, [count]) // eslint-disable-line react-hooks/exhaustive-deps

  const send = async () => {
    if (!text.trim() && !file) return
    const fd = new FormData()
    fd.append('recipientId', String(peer.userId))
    fd.append('content', text)
    if (file) fd.append('file', file)
    const ok = await run(() => api<Message>('/messages', { form: fd }))
    if (ok) { setText(''); setFile(null); if (fileInput.current) fileInput.current.value = ''; void reload() }
  }

  let lastDay = ''
  return (
    <div className="thread">
      <div className="thread-head">
        <button className="icon-btn menu-btn" aria-label="Back to conversations" onClick={() => go('/messages')}><ArrowLeft size={18} /></button>
        <Avatar name={peer.name} color={peer.avatarColor} size={38} />
        <div><strong>{peer.name}</strong><div className="small muted">{peer.subtitle} · {peer.email}</div></div>
      </div>
      <div className="thread-body" aria-live="polite">
        {loading && !data && <Loading />}
        {data?.length === 0 && <Empty title={`Start your conversation with ${peer.name}`}>Say what you need help with. You can attach a file.</Empty>}
        {data?.map(m => {
          const day = formatFullDay(m.sentAt)
          const sep = day !== lastDay ? <div className="day-sep">{day}</div> : null
          lastDay = day
          return (
            <div key={m.id} style={{ display: 'contents' }}>
              {sep}
              <div className={cx('bubble-row', m.mine && 'mine')} data-testid="message">
                <div className="bubble">
                  {m.content && <div>{m.content}</div>}
                  {m.attachment && (
                    <button className="attach" onClick={() => download(m.attachment!).catch(e => toast('error', e.message))} data-testid="message-attachment">
                      <span className="file-ic"><Paperclip size={15} /></span><span><b>{m.attachment.name}</b><br /><span className="tiny">{bytes(m.attachment.sizeBytes)} · Download</span></span>
                    </button>
                  )}
                  <time>{formatTime(m.sentAt)}{m.mine && m.readAt ? ' · Seen' : ''}</time>
                </div>
              </div>
            </div>
          )
        })}
        <div ref={bottom} />
      </div>
      <div className="composer">
        {file && <span className="file-chip"><Paperclip size={14} /> {file.name} · {bytes(file.size)}<button className="icon-btn" style={{ width: 24, height: 24 }} aria-label="Remove attachment" onClick={() => { setFile(null); if (fileInput.current) fileInput.current.value = '' }}><X size={14} /></button></span>}
        <div className="composer-row">
          <input ref={fileInput} type="file" hidden id="chat-file" data-testid="chat-file" onChange={e => setFile(e.target.files?.[0] ?? null)} accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.txt,.csv,.md,.png,.jpg,.jpeg" />
          <button className="icon-btn" aria-label="Attach a file" onClick={() => fileInput.current?.click()}><Paperclip size={19} /></button>
          <textarea className="textarea" rows={1} value={text} onChange={e => setText(e.target.value)} placeholder={`Message ${peer.name}`} aria-label="Message"
            onKeyDown={e => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); void send() } }} maxLength={2000} />
          <Button onClick={send} busy={busy} icon={<Send size={16} />} disabled={!text.trim() && !file} data-testid="send-message">Send</Button>
        </div>
        <span className="tiny muted">Enter to send · Shift+Enter for a new line</span>
      </div>
    </div>
  )
}
