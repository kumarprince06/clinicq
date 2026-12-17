import type { ButtonHTMLAttributes } from 'react'
import { cn } from '../../lib/cn'

const variants = {
  primary: 'bg-primary text-white hover:bg-primary-hover',
  secondary: 'bg-white text-text border-line-strong hover:bg-ground',
  danger: 'bg-danger text-white hover:bg-danger-hover',
  ghost: 'bg-transparent text-primary hover:bg-primary-soft',
}

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: keyof typeof variants
  loading?: boolean
  fullWidth?: boolean
}

export function Button({
  variant = 'primary',
  loading = false,
  fullWidth = false,
  disabled,
  type = 'button',
  className,
  children,
  ...rest
}: ButtonProps) {
  return (
    <button
      type={type}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      className={cn(
        'inline-flex min-h-11 items-center justify-center gap-2 rounded-[10px] border border-transparent px-4',
        'text-sm font-semibold transition-colors cursor-pointer',
        'disabled:cursor-not-allowed disabled:opacity-60',
        variants[variant],
        fullWidth && 'w-full',
        className,
      )}
      {...rest}
    >
      {loading && (
        <span aria-hidden="true" className="size-4 animate-spin rounded-full border-[2.5px] border-current border-r-transparent" />
      )}
      {children}
    </button>
  )
}