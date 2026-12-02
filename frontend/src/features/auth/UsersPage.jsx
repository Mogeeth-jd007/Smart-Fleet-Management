import { useCallback, useEffect, useState } from 'react';
import { useAuth } from '../../app/AuthProvider';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { PageHeader } from '../../components/common/PageHeader';
import { PaginationBar } from '../../components/common/PaginationBar';
import { StatusBadge } from '../../components/common/StatusBadge';
import { createUser, deactivateUser, listUsers } from '../../services/authService';
import { formatUtcToLocal } from '../../utils/date';
import { isNonEmpty } from '../../utils/validation';

const INITIAL_FORM = {
  name: '',
  email: '',
  password: '',
  role: 'FLEET_MANAGER',
};

export function UsersPage() {
  const { user: currentUser } = useAuth();
  const [usersData, setUsersData] = useState({ items: [], page: 0, size: 20, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [form, setForm] = useState(INITIAL_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [actionBusyId, setActionBusyId] = useState(null);

  const loadUsers = useCallback(async (page = 0) => {
    setLoading(true);
    setLoadError('');
    try {
      const result = await listUsers({ page, size: 20 });
      setUsersData(result);
    } catch (err) {
      setLoadError(err.message || 'Failed to load user accounts.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadUsers(0);
  }, [loadUsers]);

  function validateCreateForm() {
    const errors = {};
    if (!isNonEmpty(form.name)) {
      errors.name = 'Name is required';
    }
    if (!isNonEmpty(form.email) || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      errors.email = 'A valid email address is required';
    }
    if (!form.password || form.password.length < 8) {
      errors.password = 'Password must be at least 8 characters';
    }
    return errors;
  }

  async function handleCreateUser(event) {
    event.preventDefault();
    setFormError('');
    const errors = validateCreateForm();
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      await createUser({
        name: form.name.trim(),
        email: form.email.trim(),
        password: form.password,
        role: form.role,
      });
      setForm(INITIAL_FORM);
      await loadUsers(0);
    } catch (err) {
      setFieldErrors(err.fieldErrors || {});
      setFormError(err.message || 'Failed to create user.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDeactivate(targetUser) {
    const confirmed = window.confirm(
      `Deactivate user "${targetUser.name}" (${targetUser.email})? They will no longer be able to sign in.`
    );
    if (!confirmed) {
      return;
    }

    setActionBusyId(targetUser.id);
    setLoadError('');
    try {
      await deactivateUser(targetUser.id);
      await loadUsers(usersData.page);
    } catch (err) {
      setLoadError(err.message || 'Failed to deactivate user.');
    } finally {
      setActionBusyId(null);
    }
  }

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Administration"
        title="User Access Management"
        subtitle="Administrator-only management of fleet staff accounts and role assignments."
        actions={<StatusBadge status="ADMIN" label="Admin Restricted" showDot={false} />}
      />

      <div className="card">
        <h2>Create User Account</h2>
        {formError && (
          <div className="state-box state-error" role="alert" style={{ marginBottom: '12px' }}>
            <span>{formError}</span>
          </div>
        )}
        <form className="form-grid" onSubmit={handleCreateUser} noValidate>
          <div className="form-field">
            <label htmlFor="user-name">Full Name</label>
            <input
              id="user-name"
              type="text"
              value={form.name}
              onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.name && <span className="field-error">{fieldErrors.name}</span>}
          </div>

          <div className="form-field">
            <label htmlFor="user-email">Email</label>
            <input
              id="user-email"
              type="email"
              value={form.email}
              onChange={(e) => setForm((prev) => ({ ...prev, email: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
          </div>

          <div className="form-field">
            <label htmlFor="user-password">Temporary Password</label>
            <input
              id="user-password"
              type="password"
              value={form.password}
              onChange={(e) => setForm((prev) => ({ ...prev, password: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
          </div>

          <div className="form-field">
            <label htmlFor="user-role">Role</label>
            <select
              id="user-role"
              value={form.role}
              onChange={(e) => setForm((prev) => ({ ...prev, role: e.target.value }))}
              disabled={submitting}
            >
              <option value="FLEET_MANAGER">FLEET_MANAGER</option>
              <option value="ADMIN">ADMIN</option>
            </select>
            {fieldErrors.role && <span className="field-error">{fieldErrors.role}</span>}
          </div>

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Creating...' : 'Create User'}
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div className="section-header-inline">
          <h2>Accounts</h2>
          <span className="muted tabular-nums">{usersData.totalElements} users</span>
        </div>

        {loading && <LoadingState message="Loading user accounts..." />}
        {!loading && loadError && (
          <ErrorState title="Could not load users" message={loadError} onRetry={() => loadUsers(0)} />
        )}
        {!loading && !loadError && usersData.items.length === 0 && (
          <EmptyState title="No user accounts found" description="Create a fleet manager account above." />
        )}
        {!loading && !loadError && usersData.items.length > 0 && (
          <>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Email</th>
                    <th>Role</th>
                    <th>Status</th>
                    <th>Created</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {usersData.items.map((account) => {
                    const isSelf = currentUser?.id === account.id;
                    return (
                      <tr key={account.id}>
                        <td>{account.name}</td>
                        <td>{account.email}</td>
                        <td>
                          <StatusBadge status={account.role} showDot={false} />
                        </td>
                        <td>
                          <StatusBadge
                            status={account.active ? 'ACTIVE' : 'INACTIVE'}
                            label={account.active ? 'Active' : 'Inactive'}
                          />
                        </td>
                        <td className="tabular-nums">{formatUtcToLocal(account.createdAt)}</td>
                        <td>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            disabled={!account.active || isSelf || actionBusyId === account.id}
                            onClick={() => handleDeactivate(account)}
                          >
                            {actionBusyId === account.id ? 'Deactivating...' : 'Deactivate'}
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>

            {usersData.totalElements > usersData.size && (
              <PaginationBar
                page={usersData.page}
                pageSize={usersData.size}
                totalElements={usersData.totalElements}
                onPageChange={(nextPage) => loadUsers(nextPage)}
              />
            )}
          </>
        )}
      </div>
    </section>
  );
}
