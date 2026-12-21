export function Card({ className = '', children }) {
  return (
    <div className={`rounded-xl border border-slate-200/90 bg-white text-slate-900 shadow-xs ${className}`}>
      {children}
    </div>
  )
}

export function CardHeader({ className = '', children }) {
  return (
    <div className={`flex flex-col space-y-1 px-5 py-4 border-b border-slate-100 ${className}`}>
      {children}
    </div>
  )
}

export function CardTitle({ className = '', children }) {
  return (
    <h3 className={`text-sm font-semibold tracking-tight text-slate-900 ${className}`}>
      {children}
    </h3>
  )
}

export function CardDescription({ className = '', children }) {
  return (
    <p className={`text-xs text-slate-500 leading-relaxed ${className}`}>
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
