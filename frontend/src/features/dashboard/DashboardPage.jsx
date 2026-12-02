import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { NavIcon } from '../../components/common/NavIcon';
import { PageHeader } from '../../components/common/PageHeader';
import { StatusBadge } from '../../components/common/StatusBadge';
import { fetchDashboardSummary } from '../../services/dashboardService';
import { formatCurrencyInr } from '../../utils/formatting';

const DELIVERY_STATUS_LABELS = {
  PENDING: 'Pending',
  ASSIGNED: 'Assigned',
  IN_TRANSIT: 'In Transit',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
};

const DELIVERY_STATUS_COLORS = {
  PENDING: 'var(--color-warning)',
  ASSIGNED: '#79b8ff',
  IN_TRANSIT: 'var(--color-info)',
  DELIVERED: 'var(--color-success)',
  CANCELLED: 'var(--color-danger)',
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

  const breakdownEntries = Object.entries(summary?.deliveries?.statusBreakdown || {});
  const totalStatusCount = breakdownEntries.reduce(
    (sum, [, count]) => sum + Number(count || 0),
    0
  );

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Operational Overview"
        title="Fleet Command Center"
        subtitle="Fleet readiness, delivery pipeline, fuel spend, and maintenance reminders from MySQL records."
        actions={
          <button
            type="button"
            className="btn btn-primary"
            onClick={loadSummary}
            disabled={loading}
          >
            <NavIcon name="refresh" size={15} />
            <span>{loading ? 'Refreshing...' : 'Refresh'}</span>
          </button>
        }
      />

      <div className="card dash-period-card">
        <div className="dash-period-row">
          <div className="dash-period-controls">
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
            <div className="dash-period-meta tabular-nums">
              <span>UTC Period:</span>
              <strong>
                {summary.dateFrom} to {summary.dateTo}
              </strong>
            </div>
          )}
        </div>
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

          <div className="fleet-strip" aria-label="Fleet status overview">
            <Link to="/vehicles?active=true" className="fleet-metric fleet-metric-amber">
              <span className="kpi-label">Total Active Vehicles</span>
              <strong className="kpi-value tabular-nums">{summary.vehicles.totalActive}</strong>
              <span className="kpi-link">View active vehicles →</span>
            </Link>

            <Link to="/vehicles?status=AVAILABLE" className="fleet-metric fleet-metric-success">
              <span className="kpi-label">Available Vehicles</span>
              <strong className="kpi-value tabular-nums">{summary.vehicles.available}</strong>
              <span className="kpi-link">Filter available →</span>
            </Link>

            <Link to="/vehicles?status=ON_DELIVERY" className="fleet-metric fleet-metric-info">
              <span className="kpi-label">Vehicles On Delivery</span>
              <strong className="kpi-value tabular-nums">{summary.vehicles.onDelivery}</strong>
              <span className="kpi-link">Filter on delivery →</span>
            </Link>

            <Link
              to="/vehicles?status=UNDER_MAINTENANCE"
              className="fleet-metric fleet-metric-warning"
            >
              <span className="kpi-label">Under Maintenance</span>
              <strong className="kpi-value tabular-nums">{summary.vehicles.underMaintenance}</strong>
              <span className="kpi-link">Filter maintenance →</span>
            </Link>
          </div>

          <div className="command-grid">
            <div className="card">
              <div className="section-header-inline">
                <h2>Delivery Operations</h2>
                <Link to="/deliveries" className="table-link">
                  All Deliveries
                </Link>
              </div>

              <div className="dash-submetrics">
                <Link to="/deliveries?status=IN_TRANSIT" className="submetric-tile">
                  <span className="kpi-label">Deliveries In Progress</span>
                  <strong className="submetric-value tabular-nums">
                    {summary.deliveries.inProgress}
                  </strong>
                  <span className="kpi-link">Assigned + In Transit →</span>
                </Link>

                <Link to="/deliveries?status=DELIVERED" className="submetric-tile">
                  <span className="kpi-label">Completed Deliveries</span>
                  <strong className="submetric-value tabular-nums">
                    {summary.deliveries.completedInPeriod}
                  </strong>
                  <span className="kpi-link">
                    {summary.dateFrom} to {summary.dateTo} →
                  </span>
                </Link>
              </div>

              <div className="dash-breakdown-header">
                <h3>Status Breakdown</h3>
                <span className="muted tabular-nums">{totalStatusCount} total orders</span>
              </div>

              {totalStatusCount > 0 && (
                <div className="stacked-bar" aria-label="Delivery status distribution">
                  {breakdownEntries.map(([statusKey, count]) => {
                    if (!count) {
                      return null;
                    }
                    const widthPct = (Number(count) / totalStatusCount) * 100;
                    return (
                      <div
                        key={statusKey}
                        className="stacked-bar-segment"
                        style={{
                          width: `${widthPct}%`,
                          backgroundColor: DELIVERY_STATUS_COLORS[statusKey] || 'var(--color-info)',
                        }}
                        title={`${DELIVERY_STATUS_LABELS[statusKey] || statusKey}: ${count}`}
                      />
                    );
                  })}
                </div>
              )}

              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Status</th>
                      <th>Distribution</th>
                      <th className="num-col">Count</th>
                    </tr>
                  </thead>
                  <tbody>
                    {breakdownEntries.map(([statusKey, count]) => {
                      const numericCount = Number(count || 0);
                      const widthPct =
                        totalStatusCount > 0 ? (numericCount / totalStatusCount) * 100 : 0;
                      return (
                        <tr key={statusKey}>
                          <td>
                            <Link to={`/deliveries?status=${statusKey}`} className="status-row-link">
                              <StatusBadge
                                status={statusKey}
                                label={DELIVERY_STATUS_LABELS[statusKey] || statusKey}
                              />
                            </Link>
                          </td>
                          <td>
                            <div className="bar-track" aria-hidden="true">
                              <div
                                className="bar-fill"
                                style={{
                                  width: `${widthPct}%`,
                                  backgroundColor:
                                    DELIVERY_STATUS_COLORS[statusKey] || 'var(--color-info)',
                                }}
                              />
                            </div>
                          </td>
                          <td className="num-col tabular-nums">
                            <strong>{numericCount}</strong>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>

            <div className="command-right-stack">
              <div className="card">
                <div className="section-header-inline">
                  <h2>Maintenance Overview</h2>
                  <Link to="/maintenance" className="table-link">
                    Open Maintenance
                  </Link>
                </div>
                <p className="muted" style={{ marginBottom: '12px' }}>
                  Rule-based odometer interval reminders across active fleet units.
                </p>
                <div className="alert-split">
                  <Link to="/maintenance?dueStatus=OVERDUE" className="kpi-card kpi-card-alert">
                    <span className="kpi-label">Overdue Service</span>
                    <strong className="kpi-value tabular-nums">
                      {summary.maintenance.overdueCount}
                    </strong>
                    <span className="kpi-link">View overdue vehicles →</span>
                  </Link>

                  <Link to="/maintenance?dueStatus=DUE_SOON" className="kpi-card kpi-card-warn">
                    <span className="kpi-label">
                      Due Soon (&le; {summary.maintenance.dueSoonThresholdKm} km)
                    </span>
                    <strong className="kpi-value tabular-nums">
                      {summary.maintenance.dueSoonCount}
                    </strong>
                    <span className="kpi-link">View due soon →</span>
                  </Link>
                </div>
              </div>

              <div className="card">
                <div className="section-header-inline">
                  <h2>Fuel Expenditure</h2>
                  <Link to="/fuel" className="table-link">
                    Open Fuel Records
                  </Link>
                </div>
                <p className="muted" style={{ marginBottom: '12px' }}>
                  Period: {summary.dateFrom} to {summary.dateTo}
                </p>

                <div className="fuel-total-panel">
                  <span className="kpi-label">Total Fuel Cost (INR)</span>
                  <strong className="fuel-total-value tabular-nums">
                    {formatCurrencyInr(summary.fuel.totalCostInPeriod)}
                  </strong>
                </div>

                <dl className="status-grid" style={{ marginTop: '14px' }}>
                  <div>
                    <dt>Fuel Entries</dt>
                    <dd className="tabular-nums">{summary.fuel.recordCountInPeriod}</dd>
                  </div>
                  <div>
                    <dt>Total Volume</dt>
                    <dd className="tabular-nums">{summary.fuel.totalLitresInPeriod} L</dd>
                  </div>
                </dl>
              </div>
            </div>
          </div>
        </>
      )}
    </section>
  );
}
