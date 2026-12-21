export function Card({ className = '', children }) {
  return (
    <div className={`rounded-xl border border-zinc-200 bg-white text-zinc-950 shadow-xs ${className}`}>
      {children}
    </div>
  )
}

export function CardHeader({ className = '', children }) {
  return (
    <div className={`flex flex-col space-y-1 p-5 pb-3 border-b border-zinc-100 ${className}`}>
      {children}
    </div>
  )
}

export function CardTitle({ className = '', children }) {
  return (
    <h3 className={`text-sm font-semibold tracking-tight text-zinc-900 ${className}`}>
      {children}
    </h3>
  )
}

export function CardDescription({ className = '', children }) {
  return (
    <p className={`text-xs text-zinc-500 ${className}`}>
      {children}
    </p>
  )
}

export function CardContent({ className = '', children }) {
  return (
    <div className={`p-5 ${className}`}>
      {children}
    </div>
  )
}
