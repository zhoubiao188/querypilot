import { useState } from 'react'
import type { SchemaCatalog } from '../types'

function shortType(type: string): string {
  return type
    .replace('CHARACTER VARYING', 'VARCHAR')
    .replace('NUMERIC', 'DECIMAL')
    .replace('INTEGER', 'INT')
    .replace('TIMESTAMP', 'TS')
}

export default function SchemaPanel({ schema }: { schema: SchemaCatalog | null }) {
  const [openTable, setOpenTable] = useState<string | null>('customers')

  return (
    <section className="card side-card">
      <div className="card-head compact">
        <div>
          <span className="eyebrow">Schema</span>
          <h2>只读数据源</h2>
        </div>
        <span className="badge neutral">{schema?.tables.length ?? 0} 表</span>
      </div>

      {!schema && <p className="muted">正在读取 Schema…</p>}

      <div className="schema-list">
        {schema?.tables.map((table, index) => (
          <details
            className="schema-table"
            key={table.name}
            open={openTable === table.name}
            onToggle={(event) => {
              if (event.currentTarget.open) {
                setOpenTable(table.name)
              } else if (openTable === table.name) {
                setOpenTable(null)
              }
            }}
          >
            <summary>
              <span className="schema-name">{table.name}</span>
              <span className="schema-rows">{table.rowCount} 行</span>
            </summary>
            <div className="schema-columns">
              {table.columns.map((column) => (
                <div className="schema-column" key={column.name}>
                  <span>{column.name}</span>
                  <small>{shortType(column.type)}</small>
                </div>
              ))}
            </div>
          </details>
        ))}
      </div>

      <p className="side-foot">
        Prompt 只包含这 5 张白名单表；<code>query_audit</code> 不对模型和 reader 账号开放。
      </p>
    </section>
  )
}
