export function Table({ children }) {
  return (
    <div className="w-full overflow-x-auto">
      <table className="w-full caption-bottom text-sm">
        {children}
      </table>
    </div>
  )
}

export function TableHeader({ children }) {
  return <thead className="border-b border-slate-200 bg-slate-50/80">{children}</thead>
}

export function TableBody({ children }) {
  return <tbody className="divide-y divide-slate-100">{children}</tbody>
}

export function TableRow({ className = '', children }) {
  return <tr className={`transition-colors hover:bg-slate-50/70 ${className}`}>{children}</tr>
}

export function TableHead({ className = '', children }) {
  return (
    <th className={`h-10 px-4 text-left align-middle text-[11px] font-semibold uppercase tracking-wider text-slate-500 whitespace-nowrap ${className}`}>
      {children}
    </th>
  )
}

export function TableCell({ className = '', children, ...props }) {
  return (
    <td className={`px-4 py-3 align-middle text-sm text-slate-700 ${className}`} {...props}>
      {children}
    </td>
  )
}

export function TableSkeleton({ rows = 5, cols = 5 }) {
  return Array.from({ length: rows }).map((_, rIdx) => (
    <TableRow key={rIdx} className="hover:bg-transparent">
      {Array.from({ length: cols }).map((__, cIdx) => (
        <TableCell key={cIdx}>
          <div className="h-4 rounded bg-slate-100 animate-pulse" style={{ width: cIdx === 0 ? '48px' : '75%' }} />
        </TableCell>
      ))}
    </TableRow>
  ))
}
