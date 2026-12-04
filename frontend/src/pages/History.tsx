import { History } from 'lucide-react'
import { api, type HistoryItem } from '../api'
import type { Session } from '../App'
import { formatFullDay, formatTime, useLoad } from '../lib'
import { Badge, Empty, Loading, PageHeader, Panel } from '../ui'

export function HistoryPage({ session }: { session: Session }) {
  const { data, loading } = useLoad(() => api<HistoryItem[]>('/history'), [])
  const isFaculty = session.me.role === 'FACULTY'
  return (
    <>
      <PageHeader title="Visit history" lead="Completed queue visits and appointments are saved here for both you and the other person." />
      <Panel pad={false}>
        {loading && !data ? <Loading /> : data?.length ? (
          <div className="table-wrap"><table className="table">
            <thead><tr><th>Date</th><th>{isFaculty ? 'Student' : 'Professor'}</th><th>Type</th><th>Reason</th><th>Time</th></tr></thead>
            <tbody>{data.map(h => (
              <tr key={h.id} data-testid="history-row">
                <td>{h.endedAt ? formatFullDay(h.endedAt) : '—'}</td>
                <td className="strong">{isFaculty ? h.studentName : h.facultyName}</td>
                <td><Badge tone={h.source === 'QUEUE' ? 'blue' : 'green'}>{h.source === 'QUEUE' ? 'Walk-in queue' : 'Appointment'}</Badge></td>
                <td>{h.reason}</td>
                <td className="small muted">{h.startedAt ? formatTime(h.startedAt) : ''}{h.endedAt ? ` – ${formatTime(h.endedAt)}` : ''}</td>
              </tr>))}</tbody>
          </table></div>
        ) : <Empty icon={<History size={22} />} title="No completed visits yet">When a professor completes your queue visit or appointment, it appears here.</Empty>}
      </Panel>
    </>
  )
}
