/** Spring's paged list, as our PageResponse<T> record sends it. */
export type Page<T> = {
  content: T[]
  page: number // 0-based
  size: number
  totalElements: number
  totalPages: number
}