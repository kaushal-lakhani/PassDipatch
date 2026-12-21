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
  return <thead className="border-b border-zinc-200 bg-zinc-50/70">{children}</thead>
}

export function TableBody({ children }) {
  return <tbody className="divide-y divide-zinc-100">{children}</tbody>
}

export function TableRow({ className = '', children }) {
  return <tr className={`transition-colors hover:bg-zinc-50/80 ${className}`}>{children}</tr>
}

export function TableHead({ className = '', children }) {
  return (
    <th className={`h-10 px-3 text-left align-middle text-[11px] font-semibold uppercase tracking-wider text-zinc-500 ${className}`}>
      {children}
    </th>
  )
}

export function TableCell({ className = '', children }) {
  return <td className={`px-3 py-3 align-middle text-sm text-zinc-700 ${className}`}>{children}</td>
}
