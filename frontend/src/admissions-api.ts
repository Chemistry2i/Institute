const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? '/api/v1').replace(/\/$/, '')
const staffTokenKey = 'tims-auth-access-token'
export const applicantTokenKey = 'tims-applicant-access-token'
export const applicantReferenceKey = 'tims-applicant-reference'

export type ApiProgramme = { id: string; code: string; name: string; faculty: string }
export type ApiIntake = {
  id: string
  name: string
  opensOn: string
  closesOn: string
  active: boolean
  programmeCapacities: Array<{ programmeId: string; programmeCode: string; programmeName: string; seatCapacity: number; applications: number }>
}
export type ApiApplication = {
  id: string
  reference: string
  firstName: string
  middleName: string | null
  lastName: string
  email: string
  phone: string
  dateOfBirth: string
  gender: string
  nationality: string
  district: string | null
  location: string
  kinFirstName: string
  kinMiddleName: string | null
  kinLastName: string
  kinRelationship: string
  kinPhone: string
  kinEmail: string | null
  previousInstitution: string
  qualification: string
  completionYear: number
  intake: string
  studyMode: string
  stage: string
  identityVerified: boolean
  feesCleared: boolean
  studentId: string | null
  offeredProgrammeChoiceId: string | null
  offerExpiresOn: string | null
  createdAt: string
  updatedAt: string
  programmeChoices: Array<{ id: string; programmeId: string; code: string; name: string; faculty: string; priority: number }>
  academicResults: Array<{ subject: string; grade: string; examinationBody: string }>
  documents: Array<{ id: string; name: string; status: string; required: boolean; fileName: string | null; fileSize: number | null }>
  history: Array<{ message: string; stage: string; actorType: string; actorUserId: string | null; occurredAt: string }>
}

export type ApiPage<T> = { content: T[]; totalElements: number; totalPages: number; number: number; size: number }
export type ApiAdmissionsSummary = {
  totalApplications: number
  stages: Array<{ stage: string; count: number }>
  intakes: Array<{ intake: string; count: number }>
}
export type LoginResponse = { accessToken: string; tokenType: string; expiresInSeconds: number }

async function request<T>(path: string, init: RequestInit = {}, options: { applicantToken?: string; omitStaffToken?: boolean } = {}): Promise<T> {
  const headers = new Headers(init.headers)
  if (!(init.body instanceof FormData) && init.body !== undefined) headers.set('Content-Type', 'application/json')
  if (options.applicantToken) headers.set('X-Applicant-Token', options.applicantToken)
  const staffToken = options.omitStaffToken ? null : getStaffToken()
  if (staffToken) headers.set('Authorization', `Bearer ${staffToken}`)
  const response = await fetch(`${apiBaseUrl}${path}`, { ...init, headers })
  if (!response.ok) {
    const body = await response.json().catch(() => null) as { message?: string } | null
    if (response.status === 401) throw new Error('Your staff session is missing or expired. Sign in again.')
    throw new Error(body?.message ?? `Request failed (${response.status})`)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export const admissionsApi = {
  login(email: string, password: string) {
    return request<LoginResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }, { omitStaffToken: true })
  },
  catalog() {
    return Promise.all([
      request<ApiProgramme[]>('/admissions/catalog/programmes', {}, { omitStaffToken: true }),
      request<ApiIntake[]>('/admissions/catalog/intakes', {}, { omitStaffToken: true }),
    ]).then(([programmes, intakes]) => ({ programmes, intakes }))
  },
  submitApplication(payload: Record<string, unknown>) {
    return request<{ reference: string; applicantAccessToken: string }>('/admissions/applications', {
      method: 'POST',
      body: JSON.stringify(payload),
    }, { omitStaffToken: true })
  },
  applicantApplication(reference: string, token: string) {
    return request<ApiApplication>(`/admissions/portal/application?reference=${encodeURIComponent(reference)}`, {}, { applicantToken: token, omitStaffToken: true })
  },
  uploadApplicantDocument(documentId: string, token: string, file: File) {
    const form = new FormData()
    form.set('file', file)
    return request<{ id: string; status: string; fileName: string }>('/admissions/portal/documents/' + encodeURIComponent(documentId), {
      method: 'POST',
      body: form,
    }, { applicantToken: token, omitStaffToken: true })
  },
  respondToOffer(reference: string, token: string, accepted: boolean) {
    return request<ApiApplication>('/admissions/portal/offer-response', {
      method: 'POST',
      body: JSON.stringify({ reference, accepted }),
    }, { applicantToken: token, omitStaffToken: true })
  },
  searchApplications(query = '', page = 0, size = 50, filters: {
    stage?: string
    intake?: string
    programmeId?: string
    queue?: string
  } = {}) {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    if (query.trim()) params.set('query', query.trim())
    if (filters.stage) params.set('stage', filters.stage)
    if (filters.intake) params.set('intake', filters.intake)
    if (filters.programmeId) params.set('programmeId', filters.programmeId)
    if (filters.queue) params.set('queue', filters.queue)
    return request<ApiPage<ApiApplication>>(`/admissions/applications?${params}`)
  },
  reviewApplication(id: string, stage: string, note?: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/review`, {
      method: 'POST',
      body: JSON.stringify({ stage, note }),
    })
  },
  recordNote(id: string, note: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/notes`, {
      method: 'POST',
      body: JSON.stringify({ note }),
    })
  },
  offerAction(id: string, stage: string, programmeChoiceId?: string, expiresOn?: string, note?: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/offer`, {
      method: 'POST',
      body: JSON.stringify({ stage, programmeChoiceId, expiresOn, note }),
    })
  },
  updateDocument(id: string, documentId: string, status: string, note?: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(documentId)}`, {
      method: 'PATCH',
      body: JSON.stringify({ status, note }),
    })
  },
  uploadStaffDocument(id: string, documentId: string, file: File) {
    const form = new FormData()
    form.set('file', file)
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(documentId)}/file`, {
      method: 'POST',
      body: form,
    })
  },
  async downloadStaffDocument(id: string, documentId: string) {
    const headers = new Headers()
    const staffToken = getStaffToken()
    if (staffToken) headers.set('Authorization', `Bearer ${staffToken}`)
    const response = await fetch(
      `${apiBaseUrl}/admissions/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(documentId)}/file`,
      { headers },
    )
    if (!response.ok) {
      const body = await response.json().catch(() => null) as { message?: string } | null
      if (response.status === 401) throw new Error('Your staff session is missing or expired. Sign in again.')
      throw new Error(body?.message ?? `Request failed (${response.status})`)
    }
    return response.blob()
  },
  updateClearance(id: string, identityVerified: boolean, feesCleared: boolean, note?: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/clearance`, {
      method: 'PATCH',
      body: JSON.stringify({ identityVerified, feesCleared, note }),
    })
  },
  matriculate(id: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/matriculate`, { method: 'POST' })
  },
  intakes() {
    return request<ApiIntake[]>('/admissions/intakes')
  },
  createIntake(intake: Omit<ApiIntake, 'id' | 'programmeCapacities'> & { programmeCapacities: Array<{ programmeId: string; seatCapacity: number }> }) {
    return request<ApiIntake>('/admissions/intakes', { method: 'POST', body: JSON.stringify(intake) })
  },
  updateIntake(id: string, intake: Omit<ApiIntake, 'id' | 'programmeCapacities'> & { programmeCapacities: Array<{ programmeId: string; seatCapacity: number }> }) {
    return request<ApiIntake>(`/admissions/intakes/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(intake) })
  },
  summary() {
    return request<ApiAdmissionsSummary>('/admissions/reports/summary')
  },
}

export function saveStaffToken(token: string, remember = true) {
  clearStaffToken()
  if (remember) localStorage.setItem(staffTokenKey, token)
  else sessionStorage.setItem(staffTokenKey, token)
}

export function hasStaffToken() {
  return Boolean(getStaffToken())
}

export function clearStaffToken() {
  localStorage.removeItem(staffTokenKey)
  sessionStorage.removeItem(staffTokenKey)
}

function getStaffToken() {
  return localStorage.getItem(staffTokenKey) ?? sessionStorage.getItem(staffTokenKey)
}
