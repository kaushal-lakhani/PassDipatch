const variants = {
  default: 'bg-slate-900 text-white hover:bg-slate-800 shadow-xs',
  secondary: 'bg-slate-100 text-slate-900 hover:bg-slate-200/80',
  outline: 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-50 hover:text-slate-900 shadow-xs',
  destructive: 'bg-rose-600 text-white hover:bg-rose-700 shadow-xs',
  ghost: 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
}

const sizes = {
  xs: 'h-7 px-2.5 text-xs',
  sm: 'h-8 px-3 text-xs',
  md: 'h-9 px-4 text-sm',
  icon: 'h-8 w-8 p-0'
}

export function Button({
  variant = 'default',
  size = 'md',
  className = '',
  children,
  ...props
}) {
  return (
    <button
      className={`inline-flex items-center justify-center gap-1.5 rounded-lg font-medium transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-slate-900 focus-visible:ring-offset-1 disabled:pointer-events-none disabled:opacity-50 cursor-pointer ${variants[variant] || variants.default} ${sizes[size] || sizes.md} ${className}`}
      {...props}
    >
      {children}
    </button>
  )
}
