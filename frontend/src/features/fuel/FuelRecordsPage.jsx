import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import {
  createFuelRecord,
  getVehicleFuelSummary,
  listFuelRecords,
} from '../../services/fuelService';
import { listVehicles } from '../../services/vehicleService';
import { formatUtcToLocal } from '../../utils/date';
import { formatCurrencyInr } from '../../utils/formatting';
import { isNonNegativeNumber, isPositiveNumber } from '../../utils/validation';

function currentLocalDateTimeInput() {
  const now = new Date();
  const offsetMs = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offsetMs).toISOString().slice(0, 16);
}

export function FuelRecordsPage() {
  const [vehicles, setVehicles] = useState([]);
  const [filterVehicleId, setFilterVehicleId] = useState('');
  const [dateFrom, setDateFrom] = useState('');
  const [dateTo, setDateTo] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 20;

  const [recordsData, setRecordsData] = useState({ items: [], page: 0, size: pageSize, totalElements: 0 });
  const [recordsLoading, setRecordsLoading] = useState(true);
  const [recordsError, setRecordsError] = useState('');

  const [summary, setSummary] = useState(null);
  const [summaryLoading, setSummaryLoading] = useState(false);
  const [summaryError, setSummaryError] = useState('');

  const [form, setForm] = useState({
    vehicleId: '',
    recordedAtLocal: currentLocalDateTimeInput(),
    odometerKm: '',
    fuelLitres: '',
    totalCost: '',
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
          setForm((prev) => ({ ...prev, vehicleId: prev.vehicleId || String(items[0].id) }));
        }
      } catch {
        // Vehicle load errors surface via records/summary if auth/network fails
      }
    }
    loadVehicles();
    return () => {
      cancelled = true;
    };
  }, []);

  const loadRecords = useCallback(async () => {
    setRecordsLoading(true);
    setRecordsError('');
    try {
      const result = await listFuelRecords({
        vehicleId: filterVehicleId || undefined,
        dateFrom,
        dateTo,
        page,
        size: pageSize,
      });
      setRecordsData(result);
    } catch (err) {
      setRecordsError(err.message || 'Failed to load fuel records.');
    } finally {
      setRecordsLoading(false);
    }
  }, [filterVehicleId, dateFrom, dateTo, page]);

  const loadSummary = useCallback(async () => {
    if (!filterVehicleId) {
      setSummary(null);
      setSummaryError('');
      return;
    }
    setSummaryLoading(true);
    setSummaryError('');
    try {
      const result = await getVehicleFuelSummary(filterVehicleId, { dateFrom, dateTo });
      setSummary(result);
    } catch (err) {
      setSummary(null);
      setSummaryError(err.message || 'Failed to load vehicle fuel summary.');
    } finally {
      setSummaryLoading(false);
    }
  }, [filterVehicleId, dateFrom, dateTo]);

  useEffect(() => {
    loadRecords();
  }, [loadRecords]);

  useEffect(() => {
    loadSummary();
  }, [loadSummary]);

  function validateForm() {
    const errors = {};
    if (!form.vehicleId) {
      errors.vehicleId = 'Select a vehicle';
    }
    if (!form.recordedAtLocal || Number.isNaN(new Date(form.recordedAtLocal).getTime())) {
      errors.recordedAt = 'Valid date/time is required';
    }
    if (!isNonNegativeNumber(form.odometerKm)) {
      errors.odometerKm = 'Odometer must be zero or greater';
    }
    if (!isPositiveNumber(form.fuelLitres)) {
      errors.fuelLitres = 'Fuel quantity must be greater than zero';
    }
    if (!isNonNegativeNumber(form.totalCost)) {
      errors.totalCost = 'Total cost must be zero or greater';
    }
    return errors;
  }

  async function handleCreateFuel(event) {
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
      await createFuelRecord({
        vehicleId: Number(form.vehicleId),
        recordedAt: new Date(form.recordedAtLocal).toISOString(),
        odometerKm: Number(form.odometerKm),
        fuelLitres: Number(form.fuelLitres),
        totalCost: Number(form.totalCost),
      });
      setForm((prev) => ({
        ...prev,
        recordedAtLocal: currentLocalDateTimeInput(),
        odometerKm: '',
        fuelLitres: '',
        totalCost: '',
      }));
      setPage(0);
      await Promise.all([loadRecords(), loadSummary()]);
    } catch (err) {
      setFieldErrors(err.fieldErrors || {});
      setSubmitError(err.message || 'Failed to record fuel entry.');
    } finally {
      setSubmitting(false);
    }
  }

  function handleClearFilters() {
    setFilterVehicleId('');
    setDateFrom('');
    setDateTo('');
    setPage(0);
  }

  const totalPages = Math.max(1, Math.ceil(recordsData.totalElements / pageSize));

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>Fuel Monitoring &amp; Mileage</h1>
          <p className="muted">
            Record fuel purchases (INR) and inspect interval-based mileage when sufficient odometer history exists.
          </p>
        </div>
      </div>

      <div className="card">
        <h2>Add Fuel Record</h2>
        {submitError && (
          <div className="state-box state-error" role="alert">
            <span>{submitError}</span>
          </div>
        )}
        <form className="form-grid" onSubmit={handleCreateFuel} noValidate>
          <div className="form-field">
            <label htmlFor="fuel-vehicle">Vehicle *</label>
            <select
              id="fuel-vehicle"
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
            <label htmlFor="fuel-time">Date &amp; Time *</label>
            <input
              id="fuel-time"
              type="datetime-local"
              value={form.recordedAtLocal}
              onChange={(e) => setForm((p) => ({ ...p, recordedAtLocal: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.recordedAt && (
              <span className="field-error">{fieldErrors.recordedAt}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="fuel-odometer">Odometer Reading (km) *</label>
            <input
              id="fuel-odometer"
              type="number"
              step="0.01"
              min="0"
              value={form.odometerKm}
              onChange={(e) => setForm((p) => ({ ...p, odometerKm: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.odometerKm && (
              <span className="field-error">{fieldErrors.odometerKm}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="fuel-litres">Fuel Quantity (litres) *</label>
            <input
              id="fuel-litres"
              type="number"
              step="0.01"
              min="0.01"
              value={form.fuelLitres}
              onChange={(e) => setForm((p) => ({ ...p, fuelLitres: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.fuelLitres && (
              <span className="field-error">{fieldErrors.fuelLitres}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="fuel-cost">Total Cost (INR) *</label>
            <input
              id="fuel-cost"
              type="number"
              step="0.01"
              min="0"
              value={form.totalCost}
              onChange={(e) => setForm((p) => ({ ...p, totalCost: e.target.value }))}
              disabled={submitting}
            />
            {fieldErrors.totalCost && <span className="field-error">{fieldErrors.totalCost}</span>}
          </div>

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Saving...' : 'Add Fuel Record'}
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <h2>Filters &amp; Vehicle Fuel Summary</h2>
        <div className="filter-bar">
          <div className="form-field">
            <label htmlFor="filter-fuel-vehicle">Vehicle</label>
            <select
              id="filter-fuel-vehicle"
              value={filterVehicleId}
              onChange={(e) => {
                setFilterVehicleId(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Vehicles</option>
              {vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.registrationNumber}
                </option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="filter-fuel-from">From Date</label>
            <input
              id="filter-fuel-from"
              type="date"
              value={dateFrom}
              onChange={(e) => {
                setDateFrom(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <div className="form-field">
            <label htmlFor="filter-fuel-to">To Date</label>
            <input
              id="filter-fuel-to"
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
        </div>

        <hr className="section-divider" />

        {!filterVehicleId && (
          <EmptyState
            title="Select a vehicle above to view its mileage & fuel summary"
            description="Mileage and cost per km are computed per vehicle across valid odometer intervals."
          />
        )}
        {filterVehicleId && summaryLoading && <LoadingState message="Calculating vehicle fuel summary..." />}
        {filterVehicleId && !summaryLoading && summaryError && (
          <ErrorState title="Could not load summary" message={summaryError} onRetry={loadSummary} />
        )}
        {filterVehicleId && !summaryLoading && !summaryError && summary && (
          <div>
            <dl className="status-grid">
              <div>
                <dt>Vehicle</dt>
                <dd>{summary.vehicleRegistrationNumber}</dd>
              </div>
              <div>
                <dt>Records in Period</dt>
                <dd>{summary.recordCount}</dd>
              </div>
              <div>
                <dt>Total Fuel</dt>
                <dd>{summary.totalFuelLitres} L</dd>
              </div>
              <div>
                <dt>Total Fuel Cost</dt>
                <dd>{formatCurrencyInr(summary.totalCost)}</dd>
              </div>
              {summary.mileageAvailable && (
                <>
                  <div>
                    <dt>Interval Distance</dt>
                    <dd>{summary.intervalDistanceKm} km</dd>
                  </div>
                  <div>
                    <dt>Calculated Mileage</dt>
                    <dd>{summary.mileageKmPerLitre} km/L</dd>
                  </div>
                  <div>
                    <dt>Fuel Cost per km</dt>
                    <dd>{formatCurrencyInr(summary.costPerKm)} / km</dd>
                  </div>
                </>
              )}
            </dl>
            <p className="muted" style={{ marginTop: '0.75rem' }}>
              {summary.mileageNote}
            </p>
          </div>
        )}
      </div>

      <div className="card">
        <h2>Fuel History ({recordsData.totalElements})</h2>
        {recordsLoading && <LoadingState message="Loading fuel records..." />}
        {!recordsLoading && recordsError && (
          <ErrorState title="Unable to load fuel records" message={recordsError} onRetry={loadRecords} />
        )}
        {!recordsLoading && !recordsError && recordsData.items.length === 0 && (
          <EmptyState
            title="No fuel records found"
            description="Record a fuel entry above or adjust your vehicle/date filters."
          />
        )}
        {!recordsLoading && !recordsError && recordsData.items.length > 0 && (
          <>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Date / Time (Local)</th>
                    <th>Vehicle</th>
                    <th>Odometer (km)</th>
                    <th>Fuel (L)</th>
                    <th>Total Cost</th>
                  </tr>
                </thead>
                <tbody>
                  {recordsData.items.map((rec) => (
                    <tr key={rec.id}>
                      <td>{formatUtcToLocal(rec.recordedAt)}</td>
                      <td>
                        <Link to={`/vehicles/${rec.vehicleId}`} className="table-link">
                          {rec.vehicleRegistrationNumber || `Vehicle #${rec.vehicleId}`}
                        </Link>
                      </td>
                      <td>{rec.odometerKm}</td>
                      <td>{rec.fuelLitres}</td>
                      <td>{formatCurrencyInr(rec.totalCost)}</td>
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
