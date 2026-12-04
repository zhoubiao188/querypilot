import { useState } from 'react'
import type { GuardResult, SqlData } from '../types'

interface Props {
  sqlData: SqlData
  guard: GuardResult | null
}

export default function SqlCard({ sqlData, guard }: Props) {
  const [copied, setCopied] = useState(false)

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(sqlData.sql)
      setCopied(true)
      window.setTimeout(() => setCopied(false), 1500)
    } catch {
      setCopied(false)
    }
  }

  return (
    <section className="card sql-card">
      <div className="card-head">
        <div>
          <span className="eyebrow">Generated SQL</span>
          <h2>Agent 生成的查询</h2>
        </div>
        <div className="head-actions">
          <span className="badge neutral">第 {sqlData.attempt} 次</span>
          <button className="ghost-btn" onClick={copy}>
            {copied ? '已复制' : '复制 SQL'}
          </button>
        </div>
      </div>

      <pre className="sql-block">
        <code>{sqlData.sql}</code>
      </pre>

      <div className="sql-foot">
        <span>表：{guard?.tables.length ? guard.tables.join(' · ') : '—'}</span>
        <span>LIMIT：{guard?.appliedLimit || '—'}</span>
        <span>{sqlData.note}</span>
      </div>
    </section>
  )
}
