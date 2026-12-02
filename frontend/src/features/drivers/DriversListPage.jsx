import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { deactivateDriver, listDrivers } from '../../services/driverService';

export function DriversListPage() {
  const [search, setSearch] = useState('');
  const [activeFilter, setActiveFilter] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 20;

  const [data, setData] = useState({ items: [], page: 0, size: pageSize, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionBusyId, setActionBusyId] = useState(null);

  const loadDrivers = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await listDrivers({
        search,
        active: activeFilter,
        page,
        size: pageSize,
      });
      setData(result);
    } catch (err) {
      setError(err.message || 'Failed to load drivers.');
    } finally {
      setLoading(false);
    }
  }, [search, activeFilter, page]);

  useEffect(() => {
    loadDrivers();
  }, [loadDrivers]);

  function handleResetFilters() {
    setSearch('');
    setActiveFilter('');
    setPage(0);
  }

  async function handleDeactivate(driver) {
    const confirmed = window.confirm(
      `Deactivate driver ${driver.fullName} (${driver.licenceNumber})? Historical delivery references will be preserved.`
    );
    if (!confirmed) {
      return;
    }

    setActionBusyId(driver.id);
    setError('');
    try {
      await deactivateDriver(driver.id);
      await loadDrivers();
    } catch (err) {
      setError(err.message || 'Failed to deactivate driver.');
    } finally {
      setActionBusyId(null);
    }
  }

  function renderAvailability(driver) {
    if (!driver.active) {
      return <span className="pill status-pill-inactive">Inactive</span>;
    }
    if (driver.licenceExpired) {
      return <span className="pill status-pill-under_maintenance">Licence Expired</span>;
    }
    return <span className="pill status-pill-available">Active / Eligible</span>;
  }

  const totalPages = Math.max(1, Math.ceil(data.totalElements / pageSize));

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>Drivers</h1>
          <p className="muted">Manage driver contacts, licence validity, and assignment eligibility.</p>
        </div>
        <Link to="/drivers/new" className="btn btn-primary">
          Add Driver
        </Link>
      </div>

      <div className="card">
        <form className="filter-bar" onSubmit={(e) => e.preventDefault()}>
          <div className="form-field">
            <label htmlFor="driver-search">Name or Phone</label>
            <input
              id="driver-search"
              type="text"
              placeholder="Search by driver name or phone"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <div className="form-field">
            <label htmlFor="driver-active">Active Status</label>
            <select
              id="driver-active"
              value={activeFilter}
              onChange={(e) => {
                setActiveFilter(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Drivers</option>
              <option value="true">Active Only</option>
              <option value="false">Inactive Only</option>
            </select>
          </div>

          <div className="filter-actions">
            <button type="button" className="btn btn-secondary" onClick={handleResetFilters}>
              Clear
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <h2>Driver Directory ({data.totalElements})</h2>
        {loading && <LoadingState message="Loading drivers..." />}
        {!loading && error && (
          <ErrorState title="Unable to load drivers" message={error} onRetry={loadDrivers} />
        )}
        {!loading && !error && data.items.length === 0 && (
          <EmptyState
            title="No drivers match your filters"
            description="Add a new driver or adjust your search criteria."
          />
        )}
        {!loading && !error && data.items.length > 0 && (
          <>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Full Name</th>
                    <th>Phone</th>
                    <th>Licence Number</th>
                    <th>Licence Expiry</th>
                    <th>Availability</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {data.items.map((driver) => (
                    <tr key={driver.id}>
                      <td>
                        <Link to={`/drivers/${driver.id}`} className="table-link">
                          {driver.fullName}
                        </Link>
                      </td>
                      <td>{driver.phone}</td>
                      <td>{driver.licenceNumber}</td>
                      <td>{driver.licenceExpiryDate}</td>
                      <td>{renderAvailability(driver)}</td>
                      <td>
                        <div className="row-actions">
                          <Link to={`/drivers/${driver.id}`} className="btn btn-secondary btn-sm">
                            View
                          </Link>
                          {driver.active && (
                            <Link
                              to={`/drivers/${driver.id}/edit`}
                              className="btn btn-secondary btn-sm"
                            >
                              Edit
                            </Link>
                          )}
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            disabled={!driver.active || actionBusyId === driver.id}
                            onClick={() => handleDeactivate(driver)}
                          >
                            {actionBusyId === driver.id ? 'Deactivating...' : 'Deactivate'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="pagination-bar">
              <span className="muted">
                Page {page + 1} of {totalPages}
              </span>
              <div className="row-actions">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                >
                  Previous
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  disabled={page + 1 >= totalPages}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </button>
              </div>
            </div>
          </>
        )}
      </div>
    </section>
  );
}
