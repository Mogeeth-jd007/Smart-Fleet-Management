import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { fetchDashboardSummary } from '../../services/dashboardService';
import { formatCurrencyInr } from '../../utils/formatting';

const DELIVERY_STATUS_LABELS = {
  PENDING: 'Pending',
  ASSIGNED: 'Assigned',
  IN_TRANSIT: 'In Transit',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
};

function defaultDateRange() {
  const to = new Date();
  const from = new Date(to);
  from.setDate(to.getDate() - 29);
  const toIso = (d) => {
    const offsetMs = d.getTimezoneOffset() * 60000;
    return new Date(d.getTime() - offsetMs).toISOString().slice(0, 10);
  };
  return { dateFrom: toIso(from), dateTo: toIso(to) };
}

export function DashboardPage() {
  const initialRange = defaultDateRange();
  const [dateFrom, setDateFrom] = useState(initialRange.dateFrom);
  const [dateTo, setDateTo] = useState(initialRange.dateTo);

  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadSummary = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await fetchDashboardSummary({ dateFrom, dateTo });
      setSummary(data);
    } catch (err) {
      setError(err.message || 'Failed to load dashboard metrics.');
    } finally {
      setLoading(false);
    }
  }, [dateFrom, dateTo]);

  useEffect(() => {
    loadSummary();
  }, [loadSummary]);

  function handleResetRange() {
    const defaults = defaultDateRange();
    setDateFrom(defaults.dateFrom);
    setDateTo(defaults.dateTo);
  }

  const isEmptyFleet =
    summary &&
    summary.vehicles.totalActive === 0 &&
    Object.values(summary.deliveries.statusBreakdown || {}).every((v) => v === 0) &&
    summary.fuel.recordCountInPeriod === 0;

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>Fleet Overview Dashboard</h1>
          <p className="muted">
            Live operational counts and period summaries from MySQL records.
          </p>
        </div>
        <button type="button" className="btn btn-primary" onClick={loadSummary} disabled={loading}>
          {loading ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      <div className="card">
        <div className="filter-bar">
          <div className="form-field">
            <label htmlFor="dash-from">Period From</label>
            <input
              id="dash-from"
              type="date"
              value={dateFrom}
              onChange={(e) => setDateFrom(e.target.value)}
            />
          </div>
          <div className="form-field">
            <label htmlFor="dash-to">Period To</label>
            <input
              id="dash-to"
              type="date"
              value={dateTo}
              onChange={(e) => setDateTo(e.target.value)}
            />
          </div>
          <div className="filter-actions">
            <button type="button" className="btn btn-secondary" onClick={handleResetRange}>
              Last 30 Days
            </button>
          </div>
        </div>
        {summary && (
          <p className="muted" style={{ marginTop: '0.65rem' }}>
            Showing period-based metrics for UTC dates{' '}
            <strong>{summary.dateFrom}</strong> to <strong>{summary.dateTo}</strong>.
          </p>
        )}
      </div>

      {loading && <LoadingState message="Loading fleet operational summary..." />}
      {!loading && error && (
        <ErrorState title="Could not load dashboard summary" message={error} onRetry={loadSummary} />
      )}

      {!loading && !error && summary && (
        <>
          {isEmptyFleet && (
            <div className="card">
              <EmptyState
                title="No fleet activity recorded yet"
                description="Add vehicles, drivers, deliveries, fuel logs, or maintenance records to populate operational activity."
              />
            </div>
          )}

          <div className="kpi-grid">
            <Link to="/vehicles?active=true" className="kpi-card">
              <span className="kpi-label">Total Active Vehicles</span>
              <strong className="kpi-value">{summary.vehicles.totalActive}</strong>
              <span className="kpi-link">View active vehicles →</span>
            </Link>

            <Link to="/vehicles?status=AVAILABLE" className="kpi-card">
              <span className="kpi-label">Available Vehicles</span>
              <strong className="kpi-value">{summary.vehicles.available}</strong>
              <span className="kpi-link">Filter available →</span>
            </Link>

            <Link to="/vehicles?status=ON_DELIVERY" className="kpi-card">
              <span className="kpi-label">Vehicles On Delivery</span>
              <strong className="kpi-value">{summary.vehicles.onDelivery}</strong>
              <span className="kpi-link">Filter on delivery →</span>
            </Link>

            <Link to="/vehicles?status=UNDER_MAINTENANCE" className="kpi-card">
              <span className="kpi-label">Under Maintenance</span>
              <strong className="kpi-value">{summary.vehicles.underMaintenance}</strong>
              <span className="kpi-link">Filter maintenance →</span>
            </Link>

            <Link to="/deliveries?status=IN_TRANSIT" className="kpi-card">
              <span className="kpi-label">Deliveries In Progress</span>
              <strong className="kpi-value">{summary.deliveries.inProgress}</strong>
              <span className="kpi-link">Assigned + In Transit →</span>
            </Link>

            <Link to="/deliveries?status=DELIVERED" className="kpi-card">
              <span className="kpi-label">Completed Deliveries</span>
              <strong className="kpi-value">{summary.deliveries.completedInPeriod}</strong>
              <span className="kpi-link">
                {summary.dateFrom} to {summary.dateTo} →
              </span>
            </Link>

            <Link to="/maintenance?dueStatus=OVERDUE" className="kpi-card kpi-card-alert">
              <span className="kpi-label">Overdue Service Reminders</span>
              <strong className="kpi-value">{summary.maintenance.overdueCount}</strong>
              <span className="kpi-link">View overdue vehicles →</span>
            </Link>

            <Link to="/maintenance?dueStatus=DUE_SOON" className="kpi-card kpi-card-warn">
              <span className="kpi-label">
                Due Soon (&le; {summary.maintenance.dueSoonThresholdKm} km)
              </span>
              <strong className="kpi-value">{summary.maintenance.dueSoonCount}</strong>
              <span className="kpi-link">View due soon →</span>
            </Link>
          </div>

          <div className="comparison-grid">
            <div className="card">
              <div className="section-header-inline">
                <h2>Delivery Status Breakdown</h2>
                <Link to="/deliveries" className="table-link">
                  All Deliveries
                </Link>
              </div>
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Status</th>
                      <th>Count</th>
                    </tr>
                  </thead>
                  <tbody>
                    {Object.entries(summary.deliveries.statusBreakdown || {}).map(
                      ([statusKey, count]) => (
                        <tr key={statusKey}>
                          <td>
                            <Link to={`/deliveries?status=${statusKey}`} className="table-link">
                              {DELIVERY_STATUS_LABELS[statusKey] || statusKey}
                            </Link>
                          </td>
                          <td>{count}</td>
                        </tr>
                      )
                    )}
                  </tbody>
                </table>
              </div>
            </div>

            <div className="card">
              <div className="section-header-inline">
                <h2>Fuel Cost Summary</h2>
                <Link to="/fuel" className="table-link">
                  Open Fuel Records
                </Link>
              </div>
              <p className="muted" style={{ marginBottom: '0.85rem' }}>
                Period: {summary.dateFrom} to {summary.dateTo}
              </p>
              <dl className="status-grid">
                <div>
                  <dt>Fuel Entries</dt>
                  <dd>{summary.fuel.recordCountInPeriod}</dd>
                </div>
                <div>
                  <dt>Total Fuel</dt>
                  <dd>{summary.fuel.totalLitresInPeriod} L</dd>
                </div>
                <div>
                  <dt>Total Fuel Cost</dt>
                  <dd>{formatCurrencyInr(summary.fuel.totalCostInPeriod)}</dd>
                </div>
              </dl>
            </div>
          </div>
        </>
      )}
    </section>
  );
}
