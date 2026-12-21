const variants = {
  default: 'bg-zinc-900 text-zinc-50 hover:bg-zinc-800 shadow-xs',
  secondary: 'bg-zinc-100 text-zinc-900 hover:bg-zinc-200/80',
  outline: 'border border-zinc-200 bg-white text-zinc-900 hover:bg-zinc-100 shadow-xs',
  destructive: 'bg-red-600 text-white hover:bg-red-700 shadow-xs',
  ghost: 'text-zinc-700 hover:bg-zinc-100 hover:text-zinc-900'
}

const sizes = {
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
      className={`inline-flex items-center justify-center gap-2 rounded-md font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-zinc-950 disabled:pointer-events-none disabled:opacity-50 cursor-pointer ${variants[variant] || variants.default} ${sizes[size] || sizes.md} ${className}`}
      {...props}
    >
      {children}
    </button>
  )
}
