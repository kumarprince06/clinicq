import { QueryClient } from '@tanstack/react-query'
import { ApiError } from './api'

export const queryClient = new QueryClient({
    defaultOptions: {
        queries: {
            staleTime: 30_000, // data counts as fresh for 30 s: no refetch when you come back to a page
            refetchOnWindowFocus: false,
            // Retry network blips and 5xx once; a 4xx won't fix itself.
            retry: (failureCount, error) =>
                failureCount < 1 && !(error instanceof ApiError && error.status >= 400 && error.status < 500),
        },
    },
})