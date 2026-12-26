import { useEffect, useState, type ReactNode } from 'react'
import { ApiError, api } from '../api/client'
import type { AccountView, Permission, Role, RoleView } from '../api/types'
import { useAuth } from '../auth/authContext'
import { isDemoAccount } from '../auth/demoAccounts'
import { can } from '../auth/permissions'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { LoadingRows } from '../components/LoadingRows'
import { Menu } from '../components/Menu'
import { PageHeader } from '../components/PageHeader'
import { useToast } from '../components/toastContext'
import { usePageTitle } from '../components/usePageTitle'
import { formatAgo, formatDateTime, plural } from '../format'

/** What each permission means in this app. Permissions the app has no feature for yet are left out of the table. */
const PERMISSIONS: { value: Permission; label: string }[] = [
  { value: 'VIEW_DATA', label: 'See cases and the map' },
  { value: 'FILE_REPORT', label: 'File reports' },
  { value: 'SEARCH_MATCHES', label: 'Search for matches' },
  { value: 'REQUEST_REVIEW', label: 'Request a review' },
  { value: 'CONFIRM_MATCH', label: 'Confirm matches' },
  { value: 'REJECT_MATCH', label: 'Reject matches' },
  { value: 'MARK_REUNITED', label: 'Mark cases reunited' },
  { value: 'IMPORT_DATA', label: 'Import facility lists' },
  { value: 'REQUEST_DATASET_DELETION', label: 'Request deletion of an import' },
  { value: 'DELETE_DATASET', label: 'Delete imports' },
  { value: 'EXPORT_REPORTS', label: 'Download reports' },
  { value: 'VIEW_AUDIT', label: 'Read the audit trail' },
  { value: 'MANAGE_USERS', label: 'Manage users' },
]

/** The dialog that is open, and for whom. */
type Open = { kind: 'add' } | { kind: 'role' | 'password' | 'disable'; account: AccountView }

/** Accounts and what each role may do. The menu shows this page to administrators; the backend refuses everyone else. */
export function UsersPage() {
  usePageTitle('Users')
  const { user } = useAuth()
  if (can(user, 'MANAGE_USERS')) return <Users ownUsername={user?.username ?? ''} />
  return (
    <div className="container page-body">
      <PageHeader title="Users" />
      <p className="notice">Users are not available for your role. Administrators manage them.</p>
    </div>
  )
}

function Users({ ownUsername }: { ownUsername: string }) {
  const toast = useToast()
  const [accounts, setAccounts] = useState<AccountView[] | null>(null)
  const [roles, setRoles] = useState<RoleView[]>([])
  const [open, setOpen] = useState<Open | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    Promise.all([api<AccountView[]>('/api/users'), api<RoleView[]>('/api/users/roles')])
      .then(([a, r]) => { setAccounts(a); setRoles(r) })
      .catch((e: unknown) => setError(e instanceof ApiError ? e.message : 'Could not load the users.'))
  }, [])

  /** Sends one change and puts the account the server answers with into the list. A failed one leaves its dialog open. */
  async function send(path: string, done: string, body?: unknown) {
    setBusy(true)
    setError(null)
    try {
      const saved = await api<AccountView>(`/api/users${path}`, { method: 'POST', body })
      setAccounts(list => [...(list ?? []).filter(a => a.username !== saved.username), saved]
        .sort((a, b) => (a.username < b.username ? -1 : 1)))
      setOpen(null)
      toast(done)
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.')
    } finally {
      setBusy(false)
    }
  }
  const change = (a: AccountView, action: string, done: string, body?: unknown) =>
    send(`/${encodeURIComponent(a.username)}/${action}`, done, body)
  const show = (next: Open | null) => { setError(null); setOpen(next) }
  const dialog = { busy, error, onCancel: () => show(null) }

  return (
    <div className="container page-body">
      <PageHeader title="Users"
                  actions={<button type="button" className="btn btn-primary" disabled={!accounts} onClick={() => show({ kind: 'add' })}>Add user</button>}>
        <p className="page-lead">Who can sign in, and what each role may do.</p>
      </PageHeader>

      <section>
        <div className="section-head">
          <div className="row">
            <h2 className="heading-sm">Accounts</h2>
            {accounts && <span className="label-mono muted">{plural(accounts.length, 'account')}</span>}
          </div>
        </div>
        {error && !open && <p className="notice notice-error" role="alert" style={{ marginTop: 'var(--space-md)' }}>{error}</p>}
        {!accounts && !error && <LoadingRows label="Loading the users" />}
        {accounts && (
          <table className="table stacked user-table">
            <thead>
              <tr><th>Name</th><th>Username</th><th>Role</th><th>Status</th><th>Last sign-in</th><th><span className="visually-hidden">Actions</span></th></tr>
            </thead>
            <tbody>
              {accounts.map(a => (
                <tr key={a.username}>
                  <td className="main">
                    <span className="row" style={{ gap: 'var(--space-xs)' }}>
                      <strong>{a.fullName}</strong>
                      {a.username === ownUsername && <span className="tag">You</span>}
                      {isDemoAccount(a.username) && <span className="tag">Public demo</span>}
                    </span>
                    {a.email && <span className="caption muted account-email">{a.email}</span>}
                  </td>
                  <td className="num">{a.username}</td>
                  <td className="body-sm">{a.roleLabel}</td>
                  <td><AccountStatus account={a} /></td>
                  <td className="caption" data-label="Last sign-in" title={a.lastLogin ? formatDateTime(a.lastLogin) : undefined}>
                    {a.lastLogin ? formatAgo(a.lastLogin) : 'Never'}
                  </td>
                  <td className={a.username === ownUsername ? undefined : 'right side'}>
                    {a.username !== ownUsername && (
                      <Menu className="btn btn-small btn-menu" label="Manage" ariaLabel={`Manage ${a.fullName}`}>
                        {a.active && a.locked && (
                          <button type="button" className="menu-item" disabled={busy}
                                  onClick={() => change(a, 'unlock', `${a.fullName} can sign in again.`)}>Unlock</button>
                        )}
                        <button type="button" className="menu-item" onClick={() => show({ kind: 'role', account: a })}>Change role</button>
                        <button type="button" className="menu-item" onClick={() => show({ kind: 'password', account: a })}>Reset password</button>
                        {a.active
                          ? <button type="button" className="menu-item" onClick={() => show({ kind: 'disable', account: a })}>Disable</button>
                          : <button type="button" className="menu-item" disabled={busy}
                                    onClick={() => change(a, 'enable', `${a.fullName} can sign in again.`)}>Enable</button>}
                      </Menu>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      {roles.length > 0 && <RoleTable roles={roles} />}

      {open?.kind === 'add' && (
        <AddUserDialog {...dialog} roles={roles}
                       onAdd={u => send('', `${u.fullName.trim()} can now sign in as ${u.username.trim().toLowerCase()}.`, u)} />
      )}
      {open?.kind === 'role' && (
        <RoleDialog {...dialog} account={open.account} roles={roles}
                    onChange={r => change(open.account, 'role', `${open.account.fullName} is now ${r.label.toLowerCase()}.`, { role: r.role })} />
      )}
      {open?.kind === 'password' && (
        <PasswordDialog {...dialog} account={open.account}
                        onReset={password => change(open.account, 'password', `New password set for ${open.account.fullName}.`, { password })} />
      )}
      {open?.kind === 'disable' && (
        <ConfirmDialog {...dialog} title={`Disable ${open.account.fullName}?`} confirmLabel="Disable"
                       onConfirm={() => change(open.account, 'disable', `${open.account.fullName} is disabled.`)}>
          <p>They are signed out at once and cannot sign in until you enable the account again.</p>
          <p className="body-sm muted">What they did stays in the audit trail.</p>
          <DemoWarning username={open.account.username} />
        </ConfirmDialog>
      )}
    </div>
  )
}

function AccountStatus({ account: a }: { account: AccountView }) {
  if (!a.active) return <span className="status">Disabled</span>
  return a.locked ? <span className="status account-locked">Locked</span> : <span className="status account-active">Active</span>
}

function DemoWarning({ username }: { username: string }) {
  return isDemoAccount(username)
    ? <p className="notice body-sm">Visitors use this account to try the demo. This change stops their one-click sign-in from working.</p>
    : null
}

/** What the three form dialogs share with every dialog. */
interface DialogState { busy: boolean; error: string | null; onCancel: () => void }

interface NewUser { fullName: string; username: string; email: string; role: Role; password: string }

function AddUserDialog({ roles, onAdd, ...dialog }: DialogState & { roles: RoleView[]; onAdd: (user: NewUser) => void }) {
  const [form, setForm] = useState<NewUser>({ fullName: '', username: '', email: '', role: 'VOLUNTEER', password: '' })
  const set = (key: keyof NewUser) => (e: { target: { value: string } }) => setForm(f => ({ ...f, [key]: e.target.value }))
  return (
    <ConfirmDialog {...dialog} title="Add user" confirmLabel="Add user" onConfirm={() => onAdd(form)}>
      <Field id="new-name" label="Full name">
        <input id="new-name" className="input" required maxLength={100} autoComplete="off" value={form.fullName} onChange={set('fullName')} />
      </Field>
      <Field id="new-username" label="Username" hint="3-30 letters, digits, dots, dashes or underscores">
        <input id="new-username" className="input" required minLength={3} maxLength={30} autoComplete="off" autoCapitalize="none"
               spellCheck={false} value={form.username} onChange={set('username')} />
      </Field>
      <Field id="new-email" label="Email" hint="optional">
        <input id="new-email" className="input" type="email" maxLength={254} autoComplete="off" value={form.email} onChange={set('email')} />
      </Field>
      <Field id="new-role" label="Role">
        <select id="new-role" className="input" value={form.role} onChange={set('role')}>
          {roles.map(r => <option key={r.role} value={r.role}>{r.label}</option>)}
        </select>
      </Field>
      <PasswordField id="new-password" label="Password" value={form.password} onChange={set('password')} />
    </ConfirmDialog>
  )
}

function RoleDialog({ account, roles, onChange, ...dialog }: DialogState & {
  account: AccountView; roles: RoleView[]; onChange: (role: RoleView) => void
}) {
  const others = roles.filter(r => r.role !== account.role)
  const [chosen, setChosen] = useState(others[others.length - 1])      // the one with fewer permissions
  return (
    <ConfirmDialog {...dialog} title={`Change role of ${account.fullName}`} confirmLabel="Change role" onConfirm={() => onChange(chosen)}>
      <Field id="role" label="New role" hint={`now ${account.roleLabel}`}>
        <select id="role" className="input" value={chosen.role}
                onChange={e => setChosen(others.find(r => r.role === e.target.value) ?? chosen)}>
          {others.map(r => <option key={r.role} value={r.role}>{r.label}</option>)}
        </select>
      </Field>
      {account.active && <p className="body-sm muted">They are signed out and get the new role when they sign in again.</p>}
      {chosen.role === 'ADMIN' && <p className="notice body-sm">Administrators can manage every other account, including yours.</p>}
      <DemoWarning username={account.username} />
    </ConfirmDialog>
  )
}

function PasswordDialog({ account, onReset, ...dialog }: DialogState & { account: AccountView; onReset: (password: string) => void }) {
  const [password, setPassword] = useState('')
  return (
    <ConfirmDialog {...dialog} title={`Reset password of ${account.fullName}`} confirmLabel="Reset password" onConfirm={() => onReset(password)}>
      <PasswordField id="reset-password" label="New password" value={password} onChange={e => setPassword(e.target.value)} />
      <p className="body-sm muted">They are signed out at once. Give them the new password yourself: the app does not send it.</p>
      <DemoWarning username={account.username} />
    </ConfirmDialog>
  )
}

function Field({ id, label, hint, children }: { id: string; label: string; hint?: string; children: ReactNode }) {
  return (
    <div className="field">
      <label htmlFor={id}>{label} {hint && <span className="hint">{hint}</span>}</label>
      {children}
    </div>
  )
}

function PasswordField({ id, label, value, onChange }: {
  id: string; label: string; value: string; onChange: (e: { target: { value: string } }) => void
}) {
  const [visible, setVisible] = useState(false)
  return (
    <Field id={id} label={label} hint="at least 8 characters, with letters and digits">
      <div className="input-group">
        <input id={id} className="input" type={visible ? 'text' : 'password'} required minLength={8} maxLength={72}
               autoComplete="new-password" value={value} onChange={onChange} />
        <button type="button" className="input-action" aria-label={visible ? 'Hide password' : 'Show password'}
                onClick={() => setVisible(v => !v)}>{visible ? 'Hide' : 'Show'}</button>
      </div>
    </Field>
  )
}

function RoleTable({ roles }: { roles: RoleView[] }) {
  return (
    <section>
      <div className="section-head"><h2 className="heading-sm">What each role may do</h2></div>
      <div className="table-scroll">
        <table className="table role-table">
          <thead><tr><th>Permission</th>{roles.map(r => <th key={r.role}>{r.label}</th>)}</tr></thead>
          <tbody>
            {PERMISSIONS.map(p => (
              <tr key={p.value}>
                <th scope="row">{p.label}</th>
                {roles.map(r => <td key={r.role}>{r.permissions.includes(p.value) ? 'Yes' : <span className="muted">No</span>}</td>)}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  )
}
