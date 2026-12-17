import type { ReactNode } from 'react'
import { cn } from '../../lib/cn'

export type Column<T> = {
    header: string
    cell: (row: T) => ReactNode
    className?: string
}

type DataTableProps<T> = {
    columns: Column<T>[]
    rows: T[]
    rowKey: (row: T) => string | number
    /** Show placeholder rows while the first page loads. */
    loading?: boolean
}

export function DataTable<T>({ columns, rows, rowKey, loading = false }: DataTableProps<T>) {
    return (
        <div className="overflow-x-auto rounded-2xl bg-white ring-1 ring-line">
            <table className="w-full min-w-170 border-collapse" aria-busy={loading || undefined}>
                <thead>
                    <tr>
                        {columns.map((col) => (
                            <th key={col.header} scope="col"
                                className="border-b border-line px-5 py-3 text-left text-xs font-semibold tracking-wider text-muted uppercase">
                                {col.header}
                            </th>
                        ))}
                    </tr>
                </thead>
                <tbody>
                    {loading
                        ? Array.from({ length: 4 }, (_, i) => (
                            <tr key={i} className="border-b border-ground last:border-0">
                                {columns.map((col) => (
                                    <td key={col.header} className="px-5 py-4">
                                        <span className="block h-3.5 w-3/4 animate-pulse rounded bg-ground" />
                                    </td>
                                ))}
                            </tr>
                        ))
                        : rows.map((row) => (
                            <tr key={rowKey(row)} className="border-b border-ground last:border-0 hover:bg-[#f7fafa]">
                                {columns.map((col) => (
                                    <td key={col.header} className={cn('px-5 py-4 text-[15px]', col.className)}>
                                        {col.cell(row)}
                                    </td>
                                ))}
                            </tr>
                        ))}
                </tbody>
            </table>
        </div>
    )
}