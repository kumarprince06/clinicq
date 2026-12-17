import { useId, type ComponentProps, type ReactNode } from 'react'
import { cn } from '../../lib/cn'

type FieldProps = ComponentProps<'input'> & {
    label: string
    hint?: string
    error?: string
    /** Something shown inside the input on the right, e.g. a show-password button. */
    suffix?: ReactNode
}

export function Field({ label, hint, error, suffix, id, className, ...inputProps }: FieldProps) {
    const autoId = useId()
    const inputId = id ?? autoId
    const messageId = `${inputId}-msg`
    const message = error ?? hint

    return (
        <div className={cn('flex flex-col gap-1.5', className)}>
            <label htmlFor={inputId} className="text-[13px] font-semibold">{label}</label>
            <div className="relative">
                <input
                    id={inputId}
                    aria-invalid={error ? true : undefined}
                    aria-describedby={message ? messageId : undefined}
                    className={cn(
                        'min-h-11 w-full rounded-[10px] border bg-white px-3 text-[15px] outline-none',
                        suffix ? 'pr-12' : undefined,
                        error
                            ? 'border-danger ring-3 ring-danger-soft'
                            : 'border-line-strong focus:border-primary focus:ring-3 focus:ring-primary-soft',
                    )}
                    {...inputProps}
                />
                {suffix && <div className="absolute inset-y-0 right-1 flex items-center">{suffix}</div>}
            </div>
            {message && (
                <p id={messageId} className={cn('m-0 text-[13px]', error ? 'font-medium text-danger' : 'text-hint')}>
                    {message}
                </p>
            )}
        </div>
    )
}