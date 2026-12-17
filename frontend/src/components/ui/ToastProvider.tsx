import { useCallback, useRef, useState, type ReactNode } from 'react'
import { ToneIcon, type Tone } from './ToneIcon'
import { ToastContext, type ToastInput } from './toast-context'

type Toast = ToastInput & { id: number }

const iconBg: Record<Tone, string> = {
  success: 'bg-[#12805c] text-white',
  error: 'bg-[#d92d20] text-white',
  warning: 'bg-accent text-ink',
  info: 'bg-primary text-white',
}

const AUTO_CLOSE_MS = 5000
const MAX_VISIBLE = 3

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])
  const nextId = useRef(0)

  const dismiss = useCallback((id: number) => {
    setToasts((current) => current.filter((t) => t.id !== id))
  }, [])

  const show = useCallback((input: ToastInput) => {
    const id = ++nextId.current
    setToasts((current) => [...current.slice(-(MAX_VISIBLE - 1)), { ...input, id }])
    setTimeout(() => dismiss(id), AUTO_CLOSE_MS)
  }, [dismiss])

  return (
    <ToastContext value={show}>
      {children}
      <div aria-live="polite" className="fixed right-6 bottom-6 z-50 flex w-95 max-w-[calc(100vw-3rem)] flex-col gap-3">
        {toasts.map(({ id, tone = 'success', title, message }) => (
          <div key={id} role={tone === 'error' ? 'alert' : 'status'}
            className="flex items-start gap-3 rounded-2xl bg-ink p-4 text-white shadow-[0_18px_40px_rgba(10,31,36,0.25)]">
            <span className={`flex size-7 shrink-0 items-center justify-center rounded-full ${iconBg[tone]}`}>
              <ToneIcon tone={tone} className="size-4" />
            </span>
            <div className="flex-1">
              <p className="m-0 font-semibold">{title}</p>
              {message && <p className="m-0 mt-0.5 text-sm leading-snug text-on-ink">{message}</p>}
            </div>
            <button type="button" aria-label="Dismiss" onClick={() => dismiss(id)}
              className="flex size-8 shrink-0 cursor-pointer items-center justify-center rounded-lg text-on-ink hover:bg-ink-2">
              <ToneIcon tone="error" className="size-4" />
            </button>
          </div>
        ))}
      </div>
    </ToastContext>
  )
}