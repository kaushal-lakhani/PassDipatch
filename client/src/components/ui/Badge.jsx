const variants = {
  default: 'bg-zinc-900 text-zinc-50 border-transparent',
  secondary: 'bg-zinc-100 text-zinc-800 border-zinc-200',
  success: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  warning: 'bg-amber-50 text-amber-700 border-amber-200',
  destructive: 'bg-red-50 text-red-700 border-red-200',
  outline: 'bg-white text-zinc-700 border-zinc-200'
}

export function Badge({ variant = 'secondary', className = '', children }) {
  return (
    <span
      className={`inline-flex items-center rounded-md border px-2 py-0.5 text-[11px] font-medium whitespace-nowrap ${variants[variant] || variants.secondary} ${className}`}
    >
      {children}
    </span>
  )
}
