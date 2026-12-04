import type { AuditEntry } from '../types'

interface Props {
  audit: AuditEntry[]
  onRefresh: () => void
}

function timeOf(iso: string): string {
  const date = new Date(iso)
  return Number.isNaN(date.getTime())
    ? '—'
    : date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

export default function AuditPanel({ audit, onRefresh }: Props) {
  return (
    <section className="card side-card">
      <div className="card-head compact">
        <div>
          <span className="eyebrow">Audit</span>
          <h2>查询审计</h2>
        </div>
        <button className="ghost-btn small" onClick={onRefresh}>
          刷新
        </button>
      </div>

      {audit.length === 0 && <p className="muted">还没有查询记录，先问一个问题。</p>}

      <div className="audit-list">
        {audit.slice(0, 8).map((entry) => (
          <div className="audit-item" key={entry.id}>
            <div className="audit-top">
              <span className={`badge ${entry.allowed ? 'ok' : 'bad'}`}>
                {entry.allowed ? '通过' : '拦截'}
              </span>
              <span className="audit-time">{timeOf(entry.createdAt)}</span>
            </div>
            <p className="audit-question">{entry.question}</p>
            <div className="audit-meta">
              {entry.attempts} 次 · {entry.rowCount} 行 · {entry.elapsedMs} ms
              {entry.maskedCells > 0 ? ` · 脱敏 ${entry.maskedCells}` : ''}
            </div>
          </div>
        ))}
      </div>
    </section>
  )
}
