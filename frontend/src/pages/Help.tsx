import { useState } from 'react'
import { Send } from 'lucide-react'
import { api } from '../api'
import { Button, PageHeader, Panel, useAction } from '../ui'

const suggestions = ['Who is available now?', "When are Dr. North's office hours?", 'How do I join a queue?', 'How do appointments work?', 'Can I attach a file to a message?']

export function HelpPage() {
  const [q, setQ] = useState('')
  const [log, setLog] = useState<{ who: 'you' | 'bot'; text: string }[]>([
    { who: 'bot', text: 'Hi! I answer questions about OfficeQue using live directory data. Ask about a professor’s hours, open queues, appointments, messages or files.' },
  ])
  const { busy, run } = useAction()
  const ask = async (question: string) => {
    if (!question.trim()) return
    setLog(l => [...l, { who: 'you', text: question }])
    setQ('')
    const r = await run(() => api<{ answer: string }>('/assistant/ask', { json: { question } }))
    if (r) setLog(l => [...l, { who: 'bot', text: r.answer }])
  }
  return (
    <>
      <PageHeader title="Help assistant" lead="A built-in, rule-based helper. It runs on the OfficeQue server and never sends your data to an outside AI service." />
      <Panel>
        <div className="qa" aria-live="polite">{log.map((m, i) => <div key={i} className={`qa-item ${m.who === 'you' ? 'you' : ''}`}>{m.text}</div>)}</div>
        <div className="chips" style={{ margin: '16px 0' }}>{suggestions.map(s => <button key={s} className="chip" onClick={() => ask(s)}>{s}</button>)}</div>
        <form className="row" onSubmit={e => { e.preventDefault(); void ask(q) }}>
          <input className="input" value={q} onChange={e => setQ(e.target.value)} placeholder="Ask a question" aria-label="Question" maxLength={500} />
          <Button type="submit" busy={busy} icon={<Send size={16} />}>Ask</Button>
        </form>
      </Panel>
    </>
  )
}
