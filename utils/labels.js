export const ROLE_LABELS = {
  ADMIN: 'Administrator',
  INSTRUCTOR: 'Instructor',
  STUDENT: 'Student',
}

export const ROLE_TONES = {
  ADMIN: 'indigo',
  INSTRUCTOR: 'teal',
  STUDENT: 'amber',
}

export const HOME_BY_ROLE = {
  ADMIN: '/admin/dashboard',
  INSTRUCTOR: '/instructor/dashboard',
  STUDENT: '/student/dashboard',
}

export const OUTCOME_META = {
  FAQ_AND_MATERIALS: { label: 'FAQ + passages', tone: 'teal' },
  MATERIALS: { label: 'Passages', tone: 'indigo' },
  FAQ_ONLY: { label: 'FAQ only', tone: 'amber' },
  NO_RESULTS: { label: 'No results', tone: 'muted' },
}

export const DOCUMENT_STATUS_META = {
  UPLOADED: { label: 'Uploaded', tone: 'muted' },
  PROCESSING: { label: 'Processing', tone: 'amber' },
  PROCESSED: { label: 'Processed', tone: 'teal' },
  FAILED: { label: 'Failed', tone: 'red' },
}

export function outcomeMeta(outcome) {
  return OUTCOME_META[outcome] || { label: outcome || 'Unknown', tone: 'muted' }
}

export function documentStatusMeta(status) {
  return DOCUMENT_STATUS_META[status] || { label: status || 'Unknown', tone: 'muted' }
}

export function fileTypeLabel(extension) {
  if (!extension) return 'FILE'
  return extension.toUpperCase()
}

export function roleLabel(role) {
  return ROLE_LABELS[role] || role || 'Member'
}
