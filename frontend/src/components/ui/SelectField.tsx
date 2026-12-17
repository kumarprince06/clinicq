import { useId, type ComponentProps } from 'react'
import { cn } from '../../lib/cn'

type SelectFieldProps = ComponentProps<'select'> & {
  label: string
  hint?: string
  error?: string
}

/** Same look and error handling as Field, for a <select>. */
export function SelectField({ label, hint, error, id, className, children, ...selectProps }: SelectFieldProps) {
  const autoId = useId()
  const selectId = id ?? autoId
  const messageId = `${selectId}-msg`
  const message = error ?? hint

  return (
    <div className={cn('flex flex-col gap-1.5', className)}>
      <label htmlFor={selectId} className="text-[13px] font-semibold">{label}</label>
      <select
        id={selectId}
        aria-invalid={error ? true : undefined}
        aria-describedby={message ? messageId : undefined}
        className={cn(
          'min-h-11 w-full cursor-pointer rounded-[10px] border bg-white px-3 text-[15px] outline-none',
          error
            ? 'border-danger ring-3 ring-danger-soft'
            : 'border-line-strong focus:border-primary focus:ring-3 focus:ring-primary-soft',
        )}
        {...selectProps}
      >
        {children}
      </select>
      {message && (
        <p id={messageId} className={cn('m-0 text-[13px]', error ? 'font-medium text-danger' : 'text-hint')}>
          {message}
        </p>
      )}
    </div>
  )
}