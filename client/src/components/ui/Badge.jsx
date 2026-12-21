const variants = {
  default: 'bg-slate-900 text-white border-transparent',
  secondary: 'bg-slate-100 text-slate-700 border-slate-200/80',
  success: 'bg-emerald-50 text-emerald-700 border-emerald-200/80',
  warning: 'bg-amber-50 text-amber-700 border-amber-200/80',
  destructive: 'bg-rose-50 text-rose-700 border-rose-200/80',
  info: 'bg-sky-50 text-sky-700 border-sky-200/80',
  outline: 'bg-white text-slate-700 border-slate-200'
}

const dotColors = {
  default: 'bg-white',
  secondary: 'bg-slate-400',
  success: 'bg-emerald-500',
  warning: 'bg-amber-500',
  destructive: 'bg-rose-500',
  info: 'bg-sky-500',
  outline: 'bg-slate-400'
}

export function Badge({ variant = 'secondary', dot = false, className = '', children }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-md border px-2 py-0.5 text-[11px] font-medium whitespace-nowrap ${variants[variant] || variants.secondary} ${className}`}
    >
      {dot && <span className={`h-1.5 w-1.5 rounded-full ${dotColors[variant] || dotColors.secondary}`} />}
      {children}
    </span>
  )
}
