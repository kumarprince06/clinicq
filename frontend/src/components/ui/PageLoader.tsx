export function PageLoader() {
    return (
        <div className="flex min-h-screen items-center justify-center" role="status" aria-label="Loading">
            <span className="size-8 animate-spin rounded-full border-[3px] border-primary border-r-transparent" />
        </div>
    )
}