import { useCallback, useEffect, useState } from 'react';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { fetchSystemHealth } from '../../services/healthService';
import { formatUtcToLocal } from '../../utils/date';

export function DashboardPlaceholderPage() {
  const [health, setHealth] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadHealth = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchSystemHealth();
      setHealth(data);
    } catch (err) {
      setHealth(null);
      setError(err.message || 'Failed to verify backend health.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadHealth();
  }, [loadHealth]);

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>System Foundation Check (M0)</h1>
          <p className="muted">
            Verifies React API client connectivity to the Spring Boot REST API and MySQL database.
          </p>
        </div>
        <button type="button" className="btn btn-primary" onClick={loadHealth} disabled={loading}>
          {loading ? 'Checking...' : 'Recheck Connectivity'}
        </button>
      </div>

      <div className="card">
        <h2>Backend &amp; Database Status (GET /api/health)</h2>
        {loading && <LoadingState message="Checking Spring Boot backend and MySQL connection..." />}
        {!loading && error && (
          <ErrorState
            title="Backend health check failed"
            message={error}
            onRetry={loadHealth}
          />
        )}
        {!loading && !error && !health && (
          <EmptyState
            title="No health data returned"
            description="The backend did not return a health payload."
          />
        )}
        {!loading && !error && health && (
          <dl className="status-grid">
            <div>
              <dt>API Status</dt>
              <dd>{health.status}</dd>
            </div>
            <div>
              <dt>Service</dt>
              <dd>{health.service}</dd>
            </div>
            <div>
              <dt>MySQL Database</dt>
              <dd>{health.database}</dd>
            </div>
            <div>
              <dt>Checked At (Local)</dt>
              <dd>{formatUtcToLocal(health.timestamp)}</dd>
            </div>
            <div className="status-full">
              <dt>Message</dt>
              <dd>{health.message}</dd>
            </div>
          </dl>
        )}
      </div>

      <div className="card">
        <h2>Operational Dashboard</h2>
        <EmptyState
          title="Operational metrics not yet enabled"
          description="KPIs and summaries will populate in Milestone M6 once Vehicles, Drivers, Deliveries, Fuel, and Maintenance modules are implemented."
        />
      </div>
    </section>
  );
}
