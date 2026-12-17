import { createContext, useContext } from 'react'
import type { Tone } from './ToneIcon'

export type ToastInput = { tone?: Tone; title: string; message?: string }

export const ToastContext = createContext<((toast: ToastInput) => void) | null>(null)

export function useToast() {
    const show = useContext(ToastContext)
    if (!show) throw new Error('useToast must be used inside <ToastProvider>')
    return show
}