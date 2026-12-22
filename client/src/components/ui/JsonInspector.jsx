import { useState } from 'react'
import { ChevronDown, ChevronRight, Code2 } from 'lucide-react'

export function JsonInspector({ data, label = 'Raw JSON Payload' }) {
  const [open, setOpen] = useState(false)

  return (
    <div className="border-t border-slate-100 pt-3">
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-500 hover:text-slate-800 cursor-pointer"
      >
        {open ? <ChevronDown className="h-3.5 w-3.5" /> : <ChevronRight className="h-3.5 w-3.5" />}
        <Code2 className="h-3.5 w-3.5" />
        {label}
      </button>
      {open && (
        <pre className="mt-2 rounded-lg bg-slate-950 p-3.5 text-[11px] leading-relaxed text-slate-100 overflow-x-auto max-h-64">
          {JSON.stringify(data, null, 2)}
        </pre>
      )}
    </div>
  )
}
