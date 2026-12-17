import type { ReactNode } from 'react'

type EmptyStateProps = {
    title: string
    children?: ReactNode // what to do next
    action?: ReactNode
}

export function EmptyState({ title, children, action }: EmptyStateProps) {
    return (
        <div className="flex flex-col items-center gap-3 rounded-2xl bg-white px-6 py-14 text-center ring-1 ring-line">
            <div className="flex gap-1.5 font-mono font-bold text-hint" aria-hidden="true">
                <span className="rounded-lg border-2 border-dashed border-line-strong px-3 py-1.5">A-01</span>
                <span className="rounded-lg border-2 border-dashed border-line-strong px-3 py-1.5">A-02</span>
            </div>
            <h2 className="text-xl font-bold">{title}</h2>
            {children && <p className="m-0 max-w-sm text-muted">{children}</p>}
            {action}
        </div>
    )
}