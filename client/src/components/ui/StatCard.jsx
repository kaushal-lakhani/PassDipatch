export function StatCard({ label, value, hint, icon: Icon, tone = 'default' }) {
  const tones = {
    default: 'bg-slate-100 text-slate-700',
    success: 'bg-emerald-50 text-emerald-700',
    warning: 'bg-amber-50 text-amber-700',
    danger: 'bg-rose-50 text-rose-700'
  }

  return (
    <div className="rounded-xl border border-slate-200/90 bg-white p-4 shadow-xs flex items-start justify-between gap-3">
      <div className="min-w-0">
        <div className="text-xs font-medium text-slate-500">{label}</div>
        <div className="mt-1 text-2xl font-semibold tracking-tight text-slate-900 tabular-nums">{value}</div>
        {hint && <div className="mt-1 text-[11px] text-slate-400 truncate">{hint}</div>}
      </div>
      {Icon && (
        <div className={`h-9 w-9 rounded-lg flex items-center justify-center shrink-0 ${tones[tone] || tones.default}`}>
          <Icon className="h-4 w-4" />
        </div>
      )}
    </div>
  )
}
