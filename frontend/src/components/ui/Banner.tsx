import type { ReactNode } from 'react'
import { cn } from '../../lib/cn'
import { ToneIcon, type Tone } from './ToneIcon'

const tones: Record<Tone, { box: string; icon: string }> = {
    error: { box: 'bg-danger-soft border-danger-line text-danger-text', icon: 'bg-danger text-white' },
    warning: { box: 'bg-accent-soft border-[#f6d9a4] text-accent-text', icon: 'bg-accent text-ink' },
    info: { box: 'bg-white border-line-strong text-text-2', icon: 'bg-primary text-white' },
    success: { box: 'bg-success-soft border-[#b7e3cb] text-success', icon: 'bg-success text-white' },
}

type BannerProps = {
    tone?: Tone
    title: string
    children?: ReactNode   // the "what to do next" text
    action?: ReactNode     // e.g. a Retry button
    className?: string
}

export function Banner({ tone = 'error', title, children, action, className }: BannerProps) {
    const urgent = tone === 'error' || tone === 'warning'
    return (
        <div
            role={urgent ? 'alert' : 'status'}
            className={cn('flex items-start gap-3 rounded-xl border px-4 py-3.5', tones[tone].box, className)}
        >
            <span className={cn('mt-0.5 flex size-6 shrink-0 items-center justify-center rounded-full', tones[tone].icon)}>
                <ToneIcon tone={tone} className="size-3.5" />
            </span>
            <div className="flex-1">
                <p className="m-0 font-semibold">{title}</p>
                {children && <div className="mt-0.5 text-sm leading-relaxed">{children}</div>}
            </div>
            {action}
        </div>
    )
}