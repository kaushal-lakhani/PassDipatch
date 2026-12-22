import { useEffect } from 'react'
import { X } from 'lucide-react'
import { Button } from './Button'

export function Drawer({ open, onClose, title, description, width = 'max-w-lg', children, footer }) {
  useEffect(() => {
    if (!open) return
    const handleKeyDown = (e) => {
      if (e.key === 'Escape') onClose?.()
    }
    document.addEventListener('keydown', handleKeyDown)
    const prevOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      document.body.style.overflow = prevOverflow
    }
  }, [open, onClose])

  if (!open) return null

  return (
    <div
      className="fixed inset-0 z-50 flex justify-end bg-slate-950/40 backdrop-blur-[2px]"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose?.()
      }}
      role="dialog"
      aria-modal="true"
    >
      <div className={`w-full ${width} h-full bg-white border-l border-slate-200 shadow-2xl flex flex-col`}>
        <div className="flex items-start justify-between border-b border-slate-100 px-6 py-4 shrink-0">
          <div className="min-w-0 pr-4">
            <h3 className="text-base font-semibold text-slate-900 truncate">{title}</h3>
            {description && <p className="mt-0.5 text-xs text-slate-500">{description}</p>}
          </div>
          <Button variant="ghost" size="icon" onClick={onClose} aria-label="Close drawer">
            <X className="h-4 w-4" />
          </Button>
        </div>
        <div className="flex-1 overflow-y-auto px-6 py-5">{children}</div>
        {footer && (
          <div className="border-t border-slate-100 bg-slate-50/70 px-6 py-3.5 shrink-0">
            {footer}
          </div>
        )}
      </div>
    </div>
  )
}
