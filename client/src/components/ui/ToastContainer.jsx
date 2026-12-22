import { CheckCircle2, AlertCircle, Info, X } from 'lucide-react'

export function ToastContainer({ toasts, onDismiss }) {
  if (!toasts.length) return null

  return (
    <div
      className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 w-full max-w-sm pointer-events-none px-4 sm:px-0"
      aria-live="polite"
    >
      {toasts.map((toast) => {
        const isError = toast.type === 'error'
        const isInfo = toast.type === 'info'
        return (
          <div
            key={toast.id}
            className={`pointer-events-auto animate-toast-in flex items-start gap-2.5 rounded-xl border bg-white p-3.5 shadow-lg ${
              isError
                ? 'border-rose-200 text-rose-900'
                : isInfo
                  ? 'border-sky-200 text-slate-900'
                  : 'border-emerald-200 text-slate-900'
            }`}
          >
            {isError ? (
              <AlertCircle className="h-4 w-4 shrink-0 mt-0.5 text-rose-600" />
            ) : isInfo ? (
              <Info className="h-4 w-4 shrink-0 mt-0.5 text-sky-600" />
            ) : (
              <CheckCircle2 className="h-4 w-4 shrink-0 mt-0.5 text-emerald-600" />
            )}
            <div className="flex-1 text-xs font-medium leading-relaxed">{toast.message}</div>
            <button
              onClick={() => onDismiss(toast.id)}
              className="rounded-md p-0.5 text-slate-400 hover:bg-slate-100 hover:text-slate-600 cursor-pointer"
              aria-label="Dismiss notification"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          </div>
        )
      })}
    </div>
  )
}
