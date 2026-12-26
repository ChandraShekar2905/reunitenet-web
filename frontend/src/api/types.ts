// Shapes of the backend's JSON (records in com.reunitenet.web).

export type Role = 'ADMIN' | 'COORDINATOR' | 'VOLUNTEER'

export type Permission =
  | 'VIEW_DATA' | 'LOAD_SAMPLE_DATA' | 'IMPORT_DATA' | 'FILE_REPORT' | 'SEARCH_MATCHES' | 'REQUEST_REVIEW'
  | 'CONFIRM_MATCH' | 'REJECT_MATCH' | 'MARK_REUNITED' | 'REQUEST_DATASET_DELETION' | 'DELETE_DATASET'
  | 'RESET_DATA' | 'MANAGE_USERS' | 'UNDO_ACTIONS' | 'VIEW_AUDIT' | 'EXPORT_REPORTS'

export interface UserView {
  username: string
  fullName: string
  role: Role
  roleLabel: string
  permissions: Permission[]
}

export interface LoginResponse {
  token: string
  tokenType: 'Bearer'
  expiresAt: string
  user: UserView
}

/** An account as an administrator sees it. locked: too many wrong passwords. */
export interface AccountView {
  username: string
  fullName: string
  email: string | null
  role: Role
  roleLabel: string
  active: boolean
  locked: boolean
  lastLogin: string | null
}

export interface RoleView {
  role: Role
  label: string
  description: string
  permissions: Permission[]
}

export type CaseStatus = 'OPEN' | 'POSSIBLE_MATCH' | 'CONFIRMED' | 'REUNITED'

export interface CaseSummary {
  caseId: string
  fullName: string
  status: CaseStatus
  statusLabel: string
  priority: boolean
  candidates: number
  bestScorePercent: number | null
  awaitingReview: boolean
  updatedAt: string | null
}

export interface CandidateView {
  recordId: string
  fullName: string
  age: number | null
  gender: string
  lastKnownLocation: string | null
  description: string | null
  facilityId: string
  facilityName: string
  incidentId: string | null
  totalScore: number
  scorePercent: number
  /** Strategy name → score 0..1, in the order the strategies ran. */
  breakdown: Record<string, number>
}

export interface ReportView {
  reportId: string
  fullName: string
  age: number | null
  gender: string
  lastKnownLocation: string | null
  description: string | null
  lastSeenRegionId: string | null
  incidentId: string | null
  reporterName: string
  reporterPhone: string | null
  reporterEmail: string | null
  relationship: string | null
  reportedAt: string
  siblingOfCaseId: string | null
}

export interface CaseResponse {
  caseId: string
  status: CaseStatus
  statusLabel: string
  active: boolean
  priority: boolean
  report: ReportView
  candidates: CandidateView[]
  confirmedRecordId: string | null
  reviewRequest: { recordId: string; score: number; requestedBy: string; requestedAt: string } | null
  history: { at: string; text: string }[]
}

export type SearchMode = 'STANDARD' | 'CHILD_PRIORITY'

export interface SearchResponse {
  caseId: string
  status: CaseStatus
  mode: SearchMode
  modeLabel: string
  scopeLabel: string
  widened: boolean
  steps: { scope: string; candidates: number; bestScore: number }[]
  candidates: CandidateView[]
}

export interface FileReportRequest {
  fullName: string
  age?: number
  gender?: string
  lastKnownLocation?: string
  description?: string
  lastSeenRegionId?: string
  incidentId?: string
  reporterName: string
  reporterPhone?: string
  reporterEmail?: string
  relationship?: string
}

export interface SiblingReportRequest {
  fullName: string
  age?: number
  gender?: string
  description?: string
}

export interface ReferenceData {
  regions: { regionId: string; name: string; state: string }[]
  incidents: { incidentId: string; name: string; type: string }[]
}

export interface ImportResult {
  datasetId: string | null
  fileName: string
  format: 'CSV' | 'XML' | 'LEGACY_TXT'
  sourceName: string
  facilityId: string
  recordsRead: number
  recordsAdded: number
  duplicatesSkipped: number
}

/** One stored import. facilityName can be null for a file that named no known facility; the deletion fields are null unless requested. */
export interface RecentImport {
  datasetId: string
  fileName: string
  format: ImportResult['format']
  facilityName: string | null
  recordsAdded: number
  importedBy: string | null
  importedAt: string
  deletionRequestedBy: string | null
  deletionRequesterRole: Role | null
  deletionReason: string | null
  deletionRequestedAt: string | null
}

/** What deleting an import would change. It is refused while blockingCases names any case. */
export interface DeletionImpact {
  people: number
  changedCases: string[]
  reopenedCases: string[]
  blockingCases: string[]
}

export type ActionType = 'IMPORT' | 'REPORT' | 'SEARCH' | 'REVIEW' | 'DECISION' | 'EXPORT' | 'USER'

/** One page of the audit trail, newest first; page counts from 0. usernames is everyone in the whole trail. */
export interface AuditPageResponse {
  entries: {
    id: number
    at: string
    username: string
    role: Role | null
    caseId: string | null
    description: string
  }[]
  page: number
  totalPages: number
  total: number
  usernames: string[]
}

/** Raised when an import adds a possible match for an active case. */
export interface AlertView {
  id: number
  at: string
  caseId: string | null
  message: string
}

/** An email the app wrote to a case's family. deliveredVia is "simulated" when nothing really left the app. */
export interface FamilyEmailView {
  id: number
  recipient: string
  subject: string
  body: string
  status: 'PENDING' | 'SENT' | 'FAILED'
  deliveredVia: string | null
  queuedAt: string
  sentAt: string | null
}

export interface FacilityView {
  facilityId: string
  name: string
  type: string | null
  city: string | null
  state: string | null
  regionId: string
  regionName: string
  latitude: number | null
  longitude: number | null
  capacity: number | null
  survivors: number
}
