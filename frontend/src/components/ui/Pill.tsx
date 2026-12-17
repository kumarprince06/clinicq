import type { ReactNode } from 'react'
import { cn } from '../../lib/cn'

const tones = {
    success: 'bg-success-soft text-success',
    warning: 'bg-accent-soft text-accent-text',
    neutral: 'bg-ground text-text-2',
    primary: 'bg-primary-soft text-primary-hover',
}

export function Pill({ tone = 'neutral', children }: { tone?: keyof typeof tones; children: ReactNode }) {
    return (
        <span className={cn('inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold whitespace-nowrap', tones[tone])}>
            {children}
        </span>
    )
}