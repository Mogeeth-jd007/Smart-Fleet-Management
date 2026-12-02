import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { PageHeader } from '../../components/common/PageHeader';
import { PaginationBar } from '../../components/common/PaginationBar';
import { StatusBadge } from '../../components/common/StatusBadge';
import {
  createMaintenanceRecord,
  getMaintenanceOverview,
  listMaintenanceRecords,
} from '../../services/maintenanceService';
import { listVehicles } from '../../services/vehicleService';
import { formatCurrencyInr } from '../../utils/formatting';
import { isNonEmpty, isNonNegativeNumber, isPositiveNumber } from '../../utils/validation';

const DUE_STATUS_LABELS = {
  NOT_DUE: 'Not due',
  DUE_SOON: 'Due soon',
  OVERDUE: 'Overdue',
  NO_SERVICE_RECORD: 'No service record',
};

function todayDateInput() {
  const now = new Date();
  const offsetMs = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offsetMs).toISOString().slice(0, 10);
}

function remainingKmColor(dueStatus) {
  if (dueStatus === 'OVERDUE') {
    return 'var(--color-danger)';
  }
  if (dueStatus === 'DUE_SOON') {
    return 'var(--color-warning)';
  }
  if (dueStatus === 'NOT_DUE') {
    return 'var(--color-success)';
  }
  return 'inherit';
}

export function MaintenancePage() {
  const [searchParams] = useSearchParams();
  const initialDueStatus = searchParams.get('dueStatus') || '';

  const [vehicles, setVehicles] = useState([]);
  const [filterVehicleId, setFilterVehicleId] = useState('');
  const [dueStatusFilter, setDueStatusFilter] = useState(initialDueStatus);
  const [page, setPage] = useState(0);
  const pageSize = 20;

  const [overview, setOverview] = useState([]);
  const [overviewLoading, setOverviewLoading] = useState(true);
  const [overviewError, setOverviewError] = useState('');

  const [recordsData, setRecordsData] = useState({
    items: [],
    page: 0,
    size: pageSize,
    totalElements: 0,
  });
  const [recordsLoading, setRecordsLoading] = useState(true);
  const [recordsError, setRecordsError] = useState('');

  const [form, setForm] = useState({
    vehicleId: '',
    serviceDate: todayDateInput(),
    odometerAtServiceKm: '',
    description: '',
    cost: '',
    serviceIntervalKm: '10000',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    let cancelled = false;
    async function loadVehicles() {
      try {
        const res = await listVehicles({ active: true, size: 100 });
        if (cancelled) {
          return;
        }
        const items = res.items || [];
        setVehicles(items);
        if (items.length > 0) {
          setForm((prev) => ({
            ...prev,
            vehicleId: prev.vehicleId || String(items[0].id),
            odometerAtServiceKm: prev.odometerAtServiceKm || String(items[0].currentOdometerKm),
          }));
        }
      } catch {
        // Surfaced through overview/records if session/network fails
      }
    }
    loadVehicles();
    return () => {
      cancelled = true;
    };
  }, []);

  const loadOverview = useCallback(async () => {
    setOverviewLoading(true);
    setOverviewError('');
    try {
      const list = await getMaintenanceOverview({
        vehicleId: filterVehicleId || undefined,
        dueStatus: dueStatusFilter || undefined,
      });
      setOverview(list);
    } catch (err) {
      setOverviewError(err.message || 'Failed to load service reminder overview.');
    } finally {
      setOverviewLoading(false);
    }
  }, [filterVehicleId, dueStatusFilter]);

  const loadRecords = useCallback(async () => {
    setRecordsLoading(true);
    setRecordsError('');
    try {
      const result = await listMaintenanceRecords({
        vehicleId: filterVehicleId || undefined,
        page,
        size: pageSize,
      });
      setRecordsData(result);
    } catch (err) {
      setRecordsError(err.message || 'Failed to load maintenance history.');
    } finally {
      setRecordsLoading(false);
    }
  }, [filterVehicleId, page]);

  useEffect(() => {
    loadOverview();
  }, [loadOverview]);

  useEffect(() => {
    loadRecords();
  }, [loadRecords]);

  function validateForm() {
    const errors = {};
    if (!form.vehicleId) {
      errors.vehicleId = 'Select a vehicle';
    }
    if (!isNonEmpty(form.serviceDate)) {
      errors.serviceDate = 'Service date is required';
    }
    if (!isNonNegativeNumber(form.odometerAtServiceKm)) {
      errors.odometerAtServiceKm = 'Odometer must be zero or greater';
    }
    if (!isNonEmpty(form.description)) {
      errors.description = 'Description is required';
    }
    if (!isNonNegativeNumber(form.cost)) {
      errors.cost = 'Cost must be zero or greater';
    }
    if (!isPositiveNumber(form.serviceIntervalKm)) {
      errors.serviceIntervalKm = 'Service interval must be greater than zero';
    }
    return errors;
  }

  async function handleCreateRecord(event) {
    event.preventDefault();
    setSubmitError('');
    const errors = validateForm();
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      await createMaintenanceRecord({
        vehicleId: Number(form.vehicleId),
        serviceDate: form.serviceDate,
        odometerAtServiceKm: Number(form.odometerAtServiceKm),
        description: form.description.trim(),
        cost: Number(form.cost),
        serviceIntervalKm: Number(form.serviceIntervalKm),
      });
      setForm((prev) => ({
        ...prev,
        serviceDate: todayDateInput(),
        description: '',
        cost: '',
      }));
      setPage(0);
      await Promise.all([loadOverview(), loadRecords()]);
    } catch (err) {
      setFieldErrors(err.fieldErrors || {});
      setSubmitError(err.message || 'Failed to save maintenance record.');
    } finally {
      setSubmitting(false);
    }
  }

  function handleClearFilters() {
    setFilterVehicleId('');
    setDueStatusFilter('');
    setPage(0);
  }

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Fleet Assets"
        title="Maintenance & Service Reminders"
        subtitle="Record completed vehicle services and track rule-based odometer service interval reminders."
        actions={<span className="sim-tag">Rule-Based Intervals</span>}
      />

      <div className="card">
        <h2>Add Maintenance Record</h2>
        {submitError && (
          <div className="state-box state-error" role="alert" style={{ marginBottom: '12px' }}>
            <span>{submitError}</span>
          </div>
        )}
        <form className="form-grid" onSubmit={handleCreateRecord} noValidate>
          <div className="form-field">
            <label htmlFor="m-vehicle">Vehicle *</label>
            <select
              id="m-vehicle"
              value={form.vehicleId}
              onChange={(e) => setForm((p) => ({ ...p, vehicleId: e.target.value }))}
              disabled={submitting}
            >
              <option value="">-- Select active vehicle --</option>
              {vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.registrationNumber} (cur {v.currentOdometerKm} km)
                </option>
              ))}
            </select>
            {fieldErrors.vehicleId && <span className="field-error">{fieldErrors.vehicleId}</span>}
          </div>

          <div className="form-field">
            <label htmlFor="m-date">Service Date *</label>
            <input
              id="m-date"
              type="date"
              value={form.serviceDate}
              onChange={(e) => setForm((p) => ({ ...p, serviceDate: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.serviceDate && (
              <span className="field-error">{fieldErrors.serviceDate}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="m-odo">Odometer at Service (km) *</label>
            <input
              id="m-odo"
              type="number"
              step="0.01"
              min="0"
              value={form.odometerAtServiceKm}
              onChange={(e) => setForm((p) => ({ ...p, odometerAtServiceKm: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.odometerAtServiceKm && (
              <span className="field-error">{fieldErrors.odometerAtServiceKm}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="m-interval">Next Service Interval (km) *</label>
            <input
              id="m-interval"
              type="number"
              step="0.01"
              min="1"
              value={form.serviceIntervalKm}
              onChange={(e) => setForm((p) => ({ ...p, serviceIntervalKm: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.serviceIntervalKm && (
              <span className="field-error">{fieldErrors.serviceIntervalKm}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="m-cost">Service Cost (INR) *</label>
            <input
              id="m-cost"
              type="number"
              step="0.01"
              min="0"
              value={form.cost}
              onChange={(e) => setForm((p) => ({ ...p, cost: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.cost && <span className="field-error">{fieldErrors.cost}</span>}
          </div>

          <div className="form-field status-full">
            <label htmlFor="m-desc">Service Description *</label>
            <input
              id="m-desc"
              type="text"
              placeholder="e.g. Periodic oil change, brake pad replacement"
              value={form.description}
              onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.description && (
              <span className="field-error">{fieldErrors.description}</span>
            )}
          </div>

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Saving...' : 'Save Service Record'}
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div className="section-header-inline">
          <h2>Rule-Based Service Interval Reminders</h2>
          <span className="muted tabular-nums">{overview.length} vehicles</span>
        </div>

        <div className="filter-bar" style={{ marginBottom: '16px' }}>
          <div className="form-field">
            <label htmlFor="filter-m-vehicle">Vehicle</label>
            <select
              id="filter-m-vehicle"
              value={filterVehicleId}
              onChange={(e) => {
                setFilterVehicleId(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Active Vehicles</option>
              {vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.registrationNumber}
                </option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="filter-m-due">Reminder State</label>
            <select
              id="filter-m-due"
              value={dueStatusFilter}
              onChange={(e) => setDueStatusFilter(e.target.value)}
            >
              <option value="">All States</option>
              <option value="OVERDUE">Overdue</option>
              <option value="DUE_SOON">Due soon</option>
              <option value="NOT_DUE">Not due</option>
              <option value="NO_SERVICE_RECORD">No service record</option>
            </select>
          </div>

          <div className="filter-actions">
            <button type="button" className="btn btn-secondary" onClick={handleClearFilters}>
              Clear Filters
            </button>
          </div>
        </div>

        {overviewLoading && <LoadingState message="Loading service reminder overview..." />}
        {!overviewLoading && overviewError && (
          <ErrorState
            title="Could not load service reminders"
            message={overviewError}
            onRetry={loadOverview}
          />
        )}
        {!overviewLoading && !overviewError && overview.length === 0 && (
          <EmptyState
            title="No vehicles match the selected maintenance filter"
            description="Add an active vehicle or adjust your reminder filters."
          />
        )}
        {!overviewLoading && !overviewError && overview.length > 0 && (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Vehicle</th>
                  <th className="num-col">Last Service Odometer</th>
                  <th className="num-col">Current Odometer</th>
                  <th className="num-col">Next Service Threshold</th>
                  <th className="num-col">Remaining Distance</th>
                  <th>Reminder Status</th>
                </tr>
              </thead>
              <tbody>
                {overview.map((item) => (
                  <tr key={item.vehicleId}>
                    <td>
                      <Link to={`/vehicles/${item.vehicleId}`} className="table-link mono-reg">
                        {item.vehicleRegistrationNumber}
                      </Link>
                    </td>
                    <td className="num-col tabular-nums">
                      {item.hasServiceRecord ? `${item.lastServiceOdometerKm} km` : '—'}
                    </td>
                    <td className="num-col tabular-nums">{item.currentOdometerKm} km</td>
                    <td className="num-col tabular-nums">
                      {item.hasServiceRecord ? `${item.nextServiceOdometerKm} km` : '—'}
                    </td>
                    <td
                      className="num-col tabular-nums"
                      style={{
                        color: remainingKmColor(item.dueStatus),
                        fontWeight: item.hasServiceRecord ? 600 : 400,
                      }}
                    >
                      {item.hasServiceRecord ? `${item.remainingKm} km` : '—'}
                    </td>
                    <td>
                      <StatusBadge
                        status={item.dueStatus}
                        label={DUE_STATUS_LABELS[item.dueStatus] || item.dueStatus}
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card">
        <div className="section-header-inline">
          <h2>Maintenance History</h2>
          <span className="muted tabular-nums">{recordsData.totalElements} records</span>
        </div>

        {recordsLoading && <LoadingState message="Loading maintenance history..." />}
        {!recordsLoading && recordsError && (
          <ErrorState
            title="Could not load maintenance history"
            message={recordsError}
            onRetry={loadRecords}
          />
        )}
        {!recordsLoading && !recordsError && recordsData.items.length === 0 && (
          <EmptyState
            title="No maintenance records found"
            description="Record a completed service above to start tracking service intervals."
          />
        )}
        {!recordsLoading && !recordsError && recordsData.items.length > 0 && (
          <>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Service Date</th>
                    <th>Vehicle</th>
                    <th className="num-col">Odometer (km)</th>
                    <th>Description</th>
                    <th className="num-col">Interval (km)</th>
                    <th className="num-col">Next Threshold (km)</th>
                    <th className="num-col">Cost</th>
                  </tr>
                </thead>
                <tbody>
                  {recordsData.items.map((rec) => (
                    <tr key={rec.id}>
                      <td className="tabular-nums">{rec.serviceDate}</td>
                      <td>
                        <Link to={`/vehicles/${rec.vehicleId}`} className="table-link mono-code">
                          {rec.vehicleRegistrationNumber || `Vehicle #${rec.vehicleId}`}
                        </Link>
                      </td>
                      <td className="num-col tabular-nums">{rec.odometerAtServiceKm}</td>
                      <td>{rec.description}</td>
                      <td className="num-col tabular-nums">{rec.serviceIntervalKm}</td>
                      <td className="num-col tabular-nums">{rec.nextServiceOdometerKm}</td>
                      <td className="num-col tabular-nums">{formatCurrencyInr(rec.cost)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <PaginationBar
              page={page}
              pageSize={pageSize}
              totalElements={recordsData.totalElements}
              onPageChange={setPage}
            />
          </>
        )}
      </div>
    </section>
  );
}
