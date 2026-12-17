import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from './api'

/**
 * Shows a failed request on a form.
 * Field errors from the server (400) go under their fields; the return value is the banner text.
 */
export function showFormError<T extends FieldValues>(error: unknown, setError: UseFormSetError<T>): string {
  if (!(error instanceof ApiError)) return 'Something went wrong. Please try again.'

  for (const { field, message } of error.fieldErrors) {
    setError(field as Path<T>, { type: 'server', message })
  }
  return error.fieldErrors.length > 0 ? 'Fix the highlighted fields and try again.' : error.message
}