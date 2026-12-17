import { Link } from 'react-router'

export function NotFoundPage() {
    return (
        <main className="flex min-h-screen flex-col items-center justify-center gap-3 bg-ink px-6 text-center text-white">
            <span className="font-mono text-5xl font-bold text-accent">Q-404</span>
            <h1 className="text-2xl font-bold">This page skipped the queue</h1>
            <p className="m-0 max-w-sm text-on-ink">The link may be old. Head back and pick up where you left off.</p>
            <Link to="/" className="mt-2 rounded-[10px] bg-primary px-4 py-2.5 text-white no-underline hover:bg-primary-hover hover:text-white">Go home</Link>
        </main>
    )
}