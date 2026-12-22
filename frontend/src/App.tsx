import React, { FormEvent, useCallback, useEffect, useState } from 'react';
import { api, ApiError, jsonBody } from './api';
import type { AuthUser } from './features/login';
import type { AttendanceRecord, StaffUser, UserRole } from './features/employeeTracking';
import Orders from './features/orders';

interface RestaurantConfig {
  restaurantName: string;
}

function localDateTime(value: string): string {
  const date = new Date(value);
  const pad = (part: number) => String(part).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function toIso(value: string): string {
  return new Date(value).toISOString();
}

export default function App() {
  const [restaurantName, setRestaurantName] = useState('DineCore');
  const [user, setUser] = useState<AuthUser | null>(null);
  const [attendance, setAttendance] = useState<AttendanceRecord[]>([]);
  const [staff, setStaff] = useState<StaffUser[]>([]);
  const [adminAttendance, setAdminAttendance] = useState<AttendanceRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const loadTrackingData = useCallback(async (currentUser: AuthUser) => {
    const ownRecords = await api<AttendanceRecord[]>('/api/attendance');
    setAttendance(ownRecords);
    if (currentUser.role === 'ADMIN') {
      const [users, allRecords] = await Promise.all([
        api<StaffUser[]>('/api/admin/users'),
        api<AttendanceRecord[]>('/api/admin/attendance'),
      ]);
      setStaff(users);
      setAdminAttendance(allRecords);
    }
  }, []);

  useEffect(() => {
    let mounted = true;
    Promise.all([
      api<RestaurantConfig>('/api/config'),
      api<AuthUser>('/api/auth/me').catch((cause: unknown) => {
        if (cause instanceof ApiError && cause.status === 401) return null;
        throw cause;
      }),
    ])
      .then(async ([config, currentUser]) => {
        if (!mounted) return;
        setRestaurantName(config.restaurantName);
        setUser(currentUser);
        if (currentUser) await loadTrackingData(currentUser);
      })
      .catch((cause: unknown) => {
        if (mounted) setError(cause instanceof Error ? cause.message : 'Unable to load the page.');
      })
      .finally(() => {
        if (mounted) setLoading(false);
      });
    return () => {
      mounted = false;
    };
  }, [loadTrackingData]);

  async function refresh(currentUser = user) {
    if (currentUser) await loadTrackingData(currentUser);
  }

  async function runAction(action: () => Promise<void>) {
    setBusy(true);
    setError('');
    try {
      await action();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'The request could not be completed.');
    } finally {
      setBusy(false);
    }
  }

  async function signOut() {
    await runAction(async () => {
      await api('/api/auth/logout', { method: 'POST' });
      setUser(null);
      setAttendance([]);
      setStaff([]);
      setAdminAttendance([]);
    });
  }

  return (
    <div className="page-shell">
      <header className="site-header">
        <a className="brand" href="/">
          <span className="brand-mark" aria-hidden="true">D</span>
          <span>{restaurantName}</span>
        </a>
        {user && (
          <div className="account-summary">
            <span>{user.displayName}</span>
            <button className="button button-quiet" onClick={signOut} disabled={busy}>Sign out</button>
          </div>
        )}
      </header>

      <main className="main-content">
        {loading ? (
          <div className="loading-card">Loading your workspace…</div>
        ) : user ? (
          <>
            <Dashboard
              user={user}
              attendance={attendance}
              staff={staff}
              adminAttendance={adminAttendance}
              busy={busy}
              onAction={runAction}
              onRefresh={refresh}
            />
            <Orders />
          </>
        ) : (
          <Login
            restaurantName={restaurantName}
            busy={busy}
            onLogin={(signedInUser) => {
              setUser(signedInUser);
              return refresh(signedInUser);
            }}
            onAction={runAction}
          />
        )}
        {error && <div className="alert" role="alert">{error}</div>}
      </main>

      <footer className="site-footer">Employee time tracking</footer>
    </div>
  );
}

function Login({
  restaurantName,
  busy,
  onLogin,
  onAction,
}: {
  restaurantName: string;
  busy: boolean;
  onLogin: (user: AuthUser) => Promise<void>;
  onAction: (action: () => Promise<void>) => Promise<void>;
}) {
  const [userId, setUserId] = useState('');
  const [password, setPassword] = useState('');

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void onAction(async () => {
      const signedInUser = await api<AuthUser>('/api/auth/login', {
        method: 'POST',
        body: jsonBody({ userId, password }),
      });
      setPassword('');
      await onLogin(signedInUser);
    });
  }

  return (
    <section className="login-layout">
      <div className="welcome-copy">
        <span className="eyebrow">STAFF PORTAL</span>
        <h1>Welcome to {restaurantName}</h1>
        <p>Sign in to record your shift and review your attendance.</p>
      </div>
      <form className="card login-card" onSubmit={submit}>
        <h2>Sign in</h2>
        <label htmlFor="user-id">User ID</label>
        <input
          id="user-id"
          autoComplete="username"
          value={userId}
          onChange={(event) => setUserId(event.target.value)}
          required
        />
        <label htmlFor="password">Password</label>
        <input
          id="password"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          required
        />
        <button className="button button-primary button-wide" type="submit" disabled={busy}>
          {busy ? 'Signing in…' : 'Sign in'}
        </button>
      </form>
    </section>
  );
}

function Dashboard({
  user,
  attendance,
  staff,
  adminAttendance,
  busy,
  onAction,
  onRefresh,
}: {
  user: AuthUser;
  attendance: AttendanceRecord[];
  staff: StaffUser[];
  adminAttendance: AttendanceRecord[];
  busy: boolean;
  onAction: (action: () => Promise<void>) => Promise<void>;
  onRefresh: () => Promise<void>;
}) {
  const checkedIn = attendance.some((record) => record.checkedOutAt === null);

  function clockIn() {
    void onAction(async () => {
      await api('/api/attendance/check-in', { method: 'POST' });
      await onRefresh();
    });
  }

  function clockOut() {
    void onAction(async () => {
      await api('/api/attendance/check-out', { method: 'POST' });
      await onRefresh();
    });
  }

  return (
    <div className="dashboard">
      <div className="dashboard-heading">
        <div>
          <span className="eyebrow">{user.role === 'ADMIN' ? 'ADMINISTRATOR' : 'EMPLOYEE'} PORTAL</span>
          <h1>Hello, {user.displayName}</h1>
          <p>Manage your shift and attendance details.</p>
        </div>
      </div>

      <section className="card shift-card">
        <div>
          <h2>Your current shift</h2>
          <p className={checkedIn ? 'status status-active' : 'status'}>
            <span className="status-dot" />{checkedIn ? 'Checked in' : 'Not checked in'}
          </p>
        </div>
        <div className="shift-actions">
          <button className="button button-primary" onClick={clockIn} disabled={busy || checkedIn}>Check in</button>
          <button className="button button-secondary" onClick={clockOut} disabled={busy || !checkedIn}>Check out</button>
        </div>
      </section>

      <AttendanceTable title="Your attendance" records={attendance} />

      {user.role === 'ADMIN' && (
        <>
          <StaffAdmin staff={staff} busy={busy} onAction={onAction} onRefresh={onRefresh} />
          <AdminAttendance records={adminAttendance} busy={busy} onAction={onAction} onRefresh={onRefresh} />
        </>
      )}
    </div>
  );
}

function AttendanceTable({ title, records }: { title: string; records: AttendanceRecord[] }) {
  return (
    <section className="card section-card">
      <div className="section-heading">
        <div>
          <span className="eyebrow">TIME LOG</span>
          <h2>{title}</h2>
        </div>
      </div>
      {records.length === 0 ? <p className="empty-state">No attendance records yet.</p> : (
        <div className="table-scroll">
          <table>
            <thead><tr><th>Check-in</th><th>Check-out</th><th>Status</th></tr></thead>
            <tbody>{records.map((record) => (
              <tr key={record.id}>
                <td>{new Date(record.checkedInAt).toLocaleString()}</td>
                <td>{record.checkedOutAt ? new Date(record.checkedOutAt).toLocaleString() : '—'}</td>
                <td><span className={`tag ${record.checkedOutAt ? '' : 'tag-green'}`}>{record.checkedOutAt ? 'Complete' : 'In progress'}</span></td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      )}
    </section>
  );
}

function StaffAdmin({
  staff,
  busy,
  onAction,
  onRefresh,
}: {
  staff: StaffUser[];
  busy: boolean;
  onAction: (action: () => Promise<void>) => Promise<void>;
  onRefresh: () => Promise<void>;
}) {
  const [userId, setUserId] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<UserRole>('EMPLOYEE');
  const [resetPasswords, setResetPasswords] = useState<Record<number, string>>({});

  function createStaff(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void onAction(async () => {
      await api('/api/admin/users', {
        method: 'POST',
        body: jsonBody({ userId, displayName, password, role }),
      });
      setUserId('');
      setDisplayName('');
      setPassword('');
      await onRefresh();
    });
  }

  function updateRole(id: number, nextRole: UserRole) {
    void onAction(async () => {
      await api(`/api/admin/users/${id}/role`, { method: 'PATCH', body: jsonBody({ role: nextRole }) });
      await onRefresh();
    });
  }

  function updateActive(id: number, active: boolean) {
    void onAction(async () => {
      await api(`/api/admin/users/${id}/active`, { method: 'PATCH', body: jsonBody({ active }) });
      await onRefresh();
    });
  }

  function resetPassword(id: number) {
    const newPassword = resetPasswords[id];
    if (!newPassword) return;
    void onAction(async () => {
      await api(`/api/admin/users/${id}/password`, {
        method: 'PUT',
        body: jsonBody({ password: newPassword }),
      });
      setResetPasswords((current) => ({ ...current, [id]: '' }));
    });
  }

  return (
    <section className="card section-card">
      <div className="section-heading">
        <div><span className="eyebrow">ACCESS</span><h2>Staff accounts</h2></div>
      </div>
      <form className="create-user-form" onSubmit={createStaff}>
        <label>User ID<input value={userId} onChange={(event) => setUserId(event.target.value)} required maxLength={80} /></label>
        <label>Display name<input value={displayName} onChange={(event) => setDisplayName(event.target.value)} required maxLength={160} /></label>
        <label>Initial password<input type="password" value={password} onChange={(event) => setPassword(event.target.value)} minLength={12} maxLength={72} required /></label>
        <label>Role<select value={role} onChange={(event) => setRole(event.target.value as UserRole)}><option value="EMPLOYEE">Employee</option><option value="ADMIN">Admin</option></select></label>
        <button className="button button-primary" type="submit" disabled={busy}>Create account</button>
      </form>
      <div className="table-scroll">
        <table>
          <thead><tr><th>Staff member</th><th>Role</th><th>Status</th><th>Reset password</th></tr></thead>
          <tbody>{staff.map((member) => (
            <tr key={member.id}>
              <td><strong>{member.displayName}</strong><span className="cell-subtitle">{member.userId}</span></td>
              <td><select aria-label={`Role for ${member.displayName}`} value={member.role} onChange={(event) => updateRole(member.id, event.target.value as UserRole)} disabled={busy}><option value="EMPLOYEE">Employee</option><option value="ADMIN">Admin</option></select></td>
              <td><button className="text-button" onClick={() => updateActive(member.id, !member.active)} disabled={busy}>{member.active ? 'Active · deactivate' : 'Inactive · activate'}</button></td>
              <td><div className="inline-form"><input aria-label={`New password for ${member.displayName}`} type="password" minLength={12} maxLength={72} value={resetPasswords[member.id] ?? ''} onChange={(event) => setResetPasswords((current) => ({ ...current, [member.id]: event.target.value }))} /><button className="button button-small" onClick={() => resetPassword(member.id)} disabled={busy || !resetPasswords[member.id]}>Set</button></div></td>
            </tr>
          ))}</tbody>
        </table>
      </div>
    </section>
  );
}

function AdminAttendance({
  records,
  busy,
  onAction,
  onRefresh,
}: {
  records: AttendanceRecord[];
  busy: boolean;
  onAction: (action: () => Promise<void>) => Promise<void>;
  onRefresh: () => Promise<void>;
}) {
  const [edited, setEdited] = useState<Record<number, { checkedInAt: string; checkedOutAt: string }>>({});

  function editRecord(record: AttendanceRecord) {
    const values = edited[record.id] ?? {
      checkedInAt: localDateTime(record.checkedInAt),
      checkedOutAt: record.checkedOutAt ? localDateTime(record.checkedOutAt) : '',
    };
    void onAction(async () => {
      await api(`/api/admin/attendance/${record.id}`, {
        method: 'PATCH',
        body: jsonBody({
          checkedInAt: toIso(values.checkedInAt),
          checkedOutAt: values.checkedOutAt ? toIso(values.checkedOutAt) : null,
        }),
      });
      await onRefresh();
      setEdited((current) => {
        const next = { ...current };
        delete next[record.id];
        return next;
      });
    });
  }

  function deleteRecord(id: number) {
    if (!window.confirm('Delete this attendance record? This cannot be undone.')) return;
    void onAction(async () => {
      await api(`/api/admin/attendance/${id}`, { method: 'DELETE' });
      await onRefresh();
    });
  }

  return (
    <section className="card section-card">
      <div className="section-heading">
        <div><span className="eyebrow">ADMINISTRATION</span><h2>All attendance</h2></div>
      </div>
      {records.length === 0 ? <p className="empty-state">No attendance records yet.</p> : (
        <div className="table-scroll">
          <table>
            <thead><tr><th>Employee</th><th>Check-in</th><th>Check-out</th><th>Actions</th></tr></thead>
            <tbody>{records.map((record) => {
              const values = edited[record.id] ?? {
                checkedInAt: localDateTime(record.checkedInAt),
                checkedOutAt: record.checkedOutAt ? localDateTime(record.checkedOutAt) : '',
              };
              return (
                <tr key={record.id}>
                  <td><strong>{record.displayName}</strong><span className="cell-subtitle">{record.userId}</span></td>
                  <td><input aria-label={`Check-in for ${record.userId}`} type="datetime-local" value={values.checkedInAt} onChange={(event) => setEdited((current) => ({ ...current, [record.id]: { ...values, checkedInAt: event.target.value } }))} /></td>
                  <td><input aria-label={`Check-out for ${record.userId}`} type="datetime-local" value={values.checkedOutAt} onChange={(event) => setEdited((current) => ({ ...current, [record.id]: { ...values, checkedOutAt: event.target.value } }))} /></td>
                  <td><div className="action-group"><button className="button button-small" onClick={() => editRecord(record)} disabled={busy || !values.checkedInAt}>Save</button><button className="text-button danger-text" onClick={() => deleteRecord(record.id)} disabled={busy}>Delete</button></div></td>
                </tr>
              );
            })}</tbody>
          </table>
        </div>
      )}
    </section>
  );
}
