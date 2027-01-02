const DATABASE_UUID_PATTERN = /^[\da-f]{8}(?:-[\da-f]{4}){3}-[\da-f]{12}$/i

export function maskDatabaseId(value: string | null | undefined): string {
  if (!value) return '—'
  return DATABASE_UUID_PATTERN.test(value) ? `••••••${value.slice(-5)}` : value
}
