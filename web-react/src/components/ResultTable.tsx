import { useEffect, useMemo, useState } from 'react'
import type { QueryRows } from '../types'

const PAGE_SIZE = 8

function formatCell(value: unknown): string {
  if (value === null || value === undefined) {
    return '—'
  }
  if (typeof value === 'number') {
    return Number.isInteger(value)
      ? value.toLocaleString('zh-CN')
      : value.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
  }
  if (typeof value === 'boolean') {
    return value ? 'true' : 'false'
  }
  return String(value)
}

function csvCell(value: unknown): string {
  return `"${String(value ?? '').replace(/"/g, '""')}"`
}

export default function ResultTable({ rows }: { rows: QueryRows }) {
  const [page, setPage] = useState(0)

  useEffect(() => {
    setPage(0)
  }, [rows])

  const totalPages = Math.max(1, Math.ceil(rows.rowCount / PAGE_SIZE))
  const visibleRows = useMemo(
    () => rows.rows.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE),
    [rows, page],
  )

  const downloadCsv = () => {
    const header = rows.columns.map((column) => csvCell(column.name)).join(',')
    const body = rows.rows
      .map((row) => rows.columns.map((column) => csvCell(row[column.name])).join(','))
      .join('\n')
    const blob = new Blob([`\uFEFF${header}\n${body}`], {
      type: 'text/csv;charset=utf-8;',
    })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `querypilot-result-${Date.now()}.csv`
    link.click()
    URL.revokeObjectURL(url)
  }

  return (
    <section className="card result-card">
      <div className="card-head">
        <div>
          <span className="eyebrow">Query Result</span>
          <h2>查询结果</h2>
        </div>
        <div className="head-actions">
          {rows.maskedCells > 0 && (
            <span className="badge warn">已脱敏 {rows.maskedCells} 格</span>
          )}
          <button className="ghost-btn" onClick={downloadCsv}>
            导出 CSV
          </button>
        </div>
      </div>

      <div className="result-meta">
        <span>
          <strong>{rows.rowCount}</strong> 行
        </span>
        <span>
          <strong>{rows.elapsedMs}</strong> ms
        </span>
        <span>
          <strong>{rows.columns.length}</strong> 列
        </span>
        {rows.truncated && <span className="badge warn">结果已截断</span>}
        {rows.maskedColumns.length > 0 && (
          <span className="muted">脱敏列：{rows.maskedColumns.join('、')}</span>
        )}
      </div>

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              {rows.columns.map((column) => (
                <th key={column.name}>
                  <span>{column.name}</span>
                  <small>{column.type}</small>
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {visibleRows.map((row, index) => (
              <tr key={index}>
                {rows.columns.map((column) => (
                  <td key={column.name}>{formatCell(row[column.name])}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {totalPages > 1 && (
        <div className="pager">
          <button
            className="ghost-btn"
            disabled={page === 0}
            onClick={() => setPage((value) => Math.max(0, value - 1))}
          >
            上一页
          </button>
          <span>
            {page + 1} / {totalPages}
          </span>
          <button
            className="ghost-btn"
            disabled={page >= totalPages - 1}
            onClick={() => setPage((value) => Math.min(totalPages - 1, value + 1))}
          >
            下一页
          </button>
        </div>
      )}
    </section>
  )
}
