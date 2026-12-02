import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { deactivateVehicle, listVehicles } from '../../services/vehicleService';

const STATUS_OPTIONS = [
  { value: '', label: 'All Statuses' },
  { value: 'AVAILABLE', label: 'Available' },
  { value: 'ON_DELIVERY', label: 'On Delivery' },
  { value: 'UNDER_MAINTENANCE', label: 'Under Maintenance' },
  { value: 'INACTIVE', label: 'Inactive' },
];

const VEHICLE_TYPE_OPTIONS = ['TRUCK', 'VAN', 'PICKUP', 'TEMPO', 'OTHER'];

export function VehiclesListPage() {
  const [searchParams] = useSearchParams();
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState(searchParams.get('status') || '');
  const [activeFilter, setActiveFilter] = useState(searchParams.get('active') || '');
  const [typeFilter, setTypeFilter] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 20;

  const [data, setData] = useState({ items: [], page: 0, size: pageSize, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionBusyId, setActionBusyId] = useState(null);

  const loadVehicles = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await listVehicles({
        search,
        status: statusFilter,
        vehicleType: typeFilter,
        active: activeFilter,
        page,
        size: pageSize,
      });
      setData(result);
    } catch (err) {
      setError(err.message || 'Failed to load vehicles.');
    } finally {
      setLoading(false);
    }
  }, [search, statusFilter, typeFilter, activeFilter, page]);

  useEffect(() => {
    loadVehicles();
  }, [loadVehicles]);

  function handleFilterSubmit(event) {
    event.preventDefault();
    if (page !== 0) {
      setPage(0);
    } else {
      loadVehicles();
    }
  }

  function handleResetFilters() {
    setSearch('');
    setStatusFilter('');
    setActiveFilter('');
    setTypeFilter('');
    setPage(0);
  }

  async function handleDeactivate(vehicle) {
    const confirmed = window.confirm(
      `Deactivate vehicle ${vehicle.registrationNumber}? Historical records will be preserved, and it will no longer be assignable to new deliveries.`
    );
    if (!confirmed) {
      return;
    }

    setActionBusyId(vehicle.id);
    setError('');
    try {
      await deactivateVehicle(vehicle.id);
      await loadVehicles();
    } catch (err) {
      setError(err.message || 'Failed to deactivate vehicle.');
    } finally {
      setActionBusyId(null);
    }
  }

  const totalPages = Math.max(1, Math.ceil(data.totalElements / pageSize));

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>Vehicles</h1>
          <p className="muted">Manage fleet vehicles, capacities, odometer readings, and availability.</p>
        </div>
        <Link to="/vehicles/new" className="btn btn-primary">
          Add Vehicle
        </Link>
      </div>

      <div className="card">
        <form className="filter-bar" onSubmit={handleFilterSubmit}>
          <div className="form-field">
            <label htmlFor="vehicle-search">Registration Number</label>
            <input
              id="vehicle-search"
              type="text"
              placeholder="e.g. TN09AB1234"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <div className="form-field">
            <label htmlFor="vehicle-status">Status</label>
            <select
              id="vehicle-status"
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
            <label htmlFor="vehicle-type">Vehicle Type</label>
            <input
              id="vehicle-type"
              type="text"
              list="vehicle-type-filter-options"
              placeholder="All types (e.g. TRUCK)"
              value={typeFilter}
              onChange={(e) => {
                setTypeFilter(e.target.value);
                setPage(0);
              }}
            />
            <datalist id="vehicle-type-filter-options">
              {VEHICLE_TYPE_OPTIONS.map((type) => (
                <option key={type} value={type} />
              ))}
            </datalist>
          </div>

          <div className="filter-actions">
            <button type="button" className="btn btn-secondary" onClick={handleResetFilters}>
              Clear
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <h2>Vehicle Register ({data.totalElements})</h2>
        {loading && <LoadingState message="Loading vehicles..." />}
        {!loading && error && (
          <ErrorState title="Unable to load vehicles" message={error} onRetry={loadVehicles} />
        )}
        {!loading && !error && data.items.length === 0 && (
          <EmptyState
            title="No vehicles match your filters"
            description="Add a new vehicle or adjust your search and filter criteria."
          />
        )}
        {!loading && !error && data.items.length > 0 && (
          <>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Registration</th>
                    <th>Type</th>
                    <th>Make / Model</th>
                    <th>Capacity (kg)</th>
                    <th>Odometer (km)</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {data.items.map((vehicle) => (
                    <tr key={vehicle.id}>
                      <td>
                        <Link to={`/vehicles/${vehicle.id}`} className="table-link">
                          {vehicle.registrationNumber}
                        </Link>
                      </td>
                      <td>{vehicle.vehicleType}</td>
                      <td>
                        {vehicle.make} {vehicle.model}
                      </td>
                      <td>{vehicle.capacityKg}</td>
                      <td>{vehicle.currentOdometerKm}</td>
                      <td>
                        <span className={`pill status-pill-${vehicle.status.toLowerCase()}`}>
                          {vehicle.status}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <Link to={`/vehicles/${vehicle.id}`} className="btn btn-secondary btn-sm">
                            View
                          </Link>
                          {vehicle.active && (
                            <Link
                              to={`/vehicles/${vehicle.id}/edit`}
                              className="btn btn-secondary btn-sm"
                            >
                              Edit
                            </Link>
                          )}
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            disabled={
                              !vehicle.active ||
                              vehicle.status === 'ON_DELIVERY' ||
                              actionBusyId === vehicle.id
                            }
                            onClick={() => handleDeactivate(vehicle)}
                          >
                            {actionBusyId === vehicle.id ? 'Deactivating...' : 'Deactivate'}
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
