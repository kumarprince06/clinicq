import { twMerge } from 'tailwind-merge'

/**
 * Joins class names, skipping empty ones. twMerge also drops earlier classes that a later one overrides,
 * so <Button variant="secondary" className="text-danger"> really ends up red (not "text-text text-danger",
 * where the winner would depend on CSS order, not on the order we wrote them).
 */
export function cn(...classes: Array<string | false | null | undefined>) {
  return twMerge(classes.filter(Boolean).join(' '))
}