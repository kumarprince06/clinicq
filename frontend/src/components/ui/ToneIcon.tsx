export type Tone = 'success' | 'error' | 'warning' | 'info'

const paths: Record<Tone, string> = {
    success: 'M5 12l5 5 9-10',
    error: 'M7 7l10 10M17 7L7 17',
    warning: 'M12 7v6M12 17h.01',
    info: 'M12 11v6M12 7h.01',
}

export function ToneIcon({ tone, className }: { tone: Tone; className?: string }) {
    return (
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2.6}
            strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" className={className}>
            <path d={paths[tone]} />
        </svg>
    )
}