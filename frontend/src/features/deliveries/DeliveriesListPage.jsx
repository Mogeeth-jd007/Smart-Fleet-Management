import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { listDeliveries } from '../../services/deliveryService';
import { formatUtcToLocal } from '../../utils/date';

const STATUS_OPTIONS = [
  { value: '', label: 'All Statuses' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'ASSIGNED', label: 'Assigned' },
  { value: 'IN_TRANSIT', label: 'In Transit' },
  { value: 'DELIVERED', label: 'Delivered' },
  { value: 'CANCELLED', label: 'Cancelled' },
];

export function DeliveriesListPage() {
  const [searchParams] = useSearchParams();
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState(searchParams.get('status') || '');
  const [dateFrom, setDateFrom] = useState('');
  const [dateTo, setDateTo] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 20;

  const [data, setData] = useState({ items: [], page: 0, size: pageSize, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDeliveries = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await listDeliveries({
        search,
        status: statusFilter,
        dateFrom,
        dateTo,
        page,
        size: pageSize,
      });
      setData(result);
    } catch (err) {
      setError(err.message || 'Failed to load deliveries.');
    } finally {
      setLoading(false);
    }
  }, [search, statusFilter, dateFrom, dateTo, page]);

  useEffect(() => {
    loadDeliveries();
  }, [loadDeliveries]);

  function handleClearFilters() {
    setSearch('');
    setStatusFilter('');
    setDateFrom('');
    setDateTo('');
    setPage(0);
  }

  const totalPages = Math.max(1, Math.ceil(data.totalElements / pageSize));

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>Deliveries</h1>
          <p className="muted">Create shipments, assign eligible vehicles &amp; drivers, and track status.</p>
        </div>
        <Link to="/deliveries/new" className="btn btn-primary">
          New Delivery
        </Link>
      </div>

      <div className="card">
        <form className="filter-bar" onSubmit={(e) => e.preventDefault()}>
          <div className="form-field">
            <label htmlFor="del-search">Delivery Reference</label>
            <input
              id="del-search"
              type="text"
              placeholder="e.g. DEL-000001"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <div className="form-field">
            <label htmlFor="del-status">Status</label>
            <select
              id="del-status"
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(0);
              }}
            >
              {STATUS_OPTIONS.map((opt) => (
                <option key={opt.value || 'ALL'} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="del-from">Scheduled From</label>
            <input
              id="del-from"
              type="date"
              value={dateFrom}
              onChange={(e) => {
                setDateFrom(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <div className="form-field">
            <label htmlFor="del-to">Scheduled To</label>
            <input
              id="del-to"
              type="date"
              value={dateTo}
              onChange={(e) => {
                setDateTo(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <div className="filter-actions">
            <button type="button" className="btn btn-secondary" onClick={handleClearFilters}>
              Clear
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <h2>Delivery Orders ({data.totalElements})</h2>
        {loading && <LoadingState message="Loading deliveries..." />}
        {!loading && error && (
          <ErrorState title="Unable to load deliveries" message={error} onRetry={loadDeliveries} />
        )}
        {!loading && !error && data.items.length === 0 && (
          <EmptyState
            title="No deliveries match your filters"
            description="Create a new delivery or adjust your search and date filters."
          />
        )}
        {!loading && !error && data.items.length > 0 && (
          <>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Reference</th>
                    <th>Route</th>
                    <th>Weight (kg)</th>
                    <th>Scheduled</th>
                    <th>Vehicle / Driver</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {data.items.map((delivery) => (
                    <tr key={delivery.id}>
                      <td>
                        <Link to={`/deliveries/${delivery.id}`} className="table-link">
                          {delivery.deliveryNumber}
                        </Link>
                      </td>
                      <td>
                        {delivery.pickup.label} → {delivery.destination.label}
                      </td>
                      <td>{delivery.weightKg}</td>
                      <td>{formatUtcToLocal(delivery.scheduledAt)}</td>
                      <td>
                        {delivery.assignedVehicleRegistration ? (
                          <span>
                            {delivery.assignedVehicleRegistration} / {delivery.assignedDriverName}
                          </span>
                        ) : (
                          <span className="muted">Unassigned</span>
                        )}
                      </td>
                      <td>
                        <span className={`pill delivery-pill-${delivery.status.toLowerCase()}`}>
                          {delivery.status}
                        </span>
                      </td>
                      <td>
                        <Link to={`/deliveries/${delivery.id}`} className="btn btn-secondary btn-sm">
                          Manage
                        </Link>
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
