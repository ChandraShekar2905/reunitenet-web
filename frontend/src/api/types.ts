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
}
