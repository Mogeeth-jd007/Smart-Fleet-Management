import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { listDeliveries } from '../../services/deliveryService';
import { deactivateDriver, getDriver } from '../../services/driverService';
import { formatUtcToLocal } from '../../utils/date';

export function DriverDetailsPage() {
  const { id } = useParams();
  const [driver, setDriver] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [deactivating, setDeactivating] = useState(false);

  const [deliveries, setDeliveries] = useState([]);
  const [deliveriesLoading, setDeliveriesLoading] = useState(true);
  const [deliveriesError, setDeliveriesError] = useState('');

  const loadDriver = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await getDriver(id);
      setDriver(data);
    } catch (err) {
      setError(err.message || 'Failed to load driver details.');
    } finally {
      setLoading(false);
    }
  }, [id]);

  const loadDeliveries = useCallback(async () => {
    setDeliveriesLoading(true);
    setDeliveriesError('');
    try {
      const res = await listDeliveries({ driverId: id, size: 10 });
      setDeliveries(res.items || []);
    } catch (err) {
      setDeliveriesError(err.message || 'Failed to load driver delivery history.');
    } finally {
      setDeliveriesLoading(false);
    }
  }, [id]);

  useEffect(() => {
    loadDriver();
    loadDeliveries();
  }, [loadDriver, loadDeliveries]);

  async function handleDeactivate() {
    if (!driver) {
      return;
    }
    const confirmed = window.confirm(
      `Deactivate driver ${driver.fullName} (${driver.licenceNumber})? Historical delivery references will be preserved.`
    );
    if (!confirmed) {
      return;
    }

    setDeactivating(true);
    setError('');
    try {
      const updated = await deactivateDriver(driver.id);
      setDriver(updated);
    } catch (err) {
      setError(err.message || 'Failed to deactivate driver.');
    } finally {
      setDeactivating(false);
    }
  }

  if (loading) {
    return (
      <section className="page-section">
        <LoadingState message="Loading driver details..." />
      </section>
    );
  }

  if (error && !driver) {
    return (
      <section className="page-section">
        <ErrorState title="Could not load driver" message={error} onRetry={loadDriver} />
        <Link to="/drivers" className="btn btn-secondary">
          Back to Drivers
        </Link>
      </section>
    );
  }

  if (!driver) {
    return (
      <section className="page-section">
        <EmptyState title="Driver not found" />
      </section>
    );
  }

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>{driver.fullName}</h1>
          <p className="muted">Licence: {driver.licenceNumber}</p>
        </div>
        <div className="row-actions">
          <Link to="/drivers" className="btn btn-secondary">
            Back to List
          </Link>
          {driver.active && (
            <Link to={`/drivers/${driver.id}/edit`} className="btn btn-primary">
              Edit Driver
            </Link>
          )}
          <button
            type="button"
            className="btn btn-secondary"
            disabled={!driver.active || deactivating}
            onClick={handleDeactivate}
          >
            {deactivating ? 'Deactivating...' : 'Deactivate'}
          </button>
        </div>
      </div>

      {error && <ErrorState title="Action failed" message={error} />}

      <div className="card">
        <h2>Driver Information</h2>
        <dl className="status-grid">
          <div>
            <dt>Full Name</dt>
            <dd>{driver.fullName}</dd>
          </div>
          <div>
            <dt>Phone</dt>
            <dd>{driver.phone}</dd>
          </div>
          <div>
            <dt>Licence Number</dt>
            <dd>{driver.licenceNumber}</dd>
          </div>
          <div>
            <dt>Licence Expiry</dt>
            <dd>
              {driver.licenceExpiryDate}{' '}
              {driver.licenceExpired ? '(Expired)' : '(Valid)'}
            </dd>
          </div>
          <div>
            <dt>Active</dt>
            <dd>{driver.active ? 'Yes' : 'No (Deactivated)'}</dd>
          </div>
          <div>
            <dt>Assignment Eligibility</dt>
            <dd>
              <span
                className={`pill ${
                  driver.eligibleForAssignment
                    ? 'status-pill-available'
                    : 'status-pill-inactive'
                }`}
              >
                {driver.eligibleForAssignment ? 'Eligible' : 'Not Eligible'}
              </span>
            </dd>
          </div>
          <div>
            <dt>Last Updated (Local)</dt>
            <dd>{formatUtcToLocal(driver.updatedAt)}</dd>
          </div>
        </dl>
      </div>

      <div className="card">
        <div className="section-header-inline">
          <h2>Assigned &amp; Historical Deliveries</h2>
          <Link to="/deliveries" className="table-link">
            Open Deliveries
          </Link>
        </div>
        {deliveriesLoading && <LoadingState message="Loading delivery history..." />}
        {!deliveriesLoading && deliveriesError && (
          <ErrorState
            title="Could not load delivery history"
            message={deliveriesError}
            onRetry={loadDeliveries}
          />
        )}
        {!deliveriesLoading && !deliveriesError && deliveries.length === 0 && (
          <EmptyState
            title="No deliveries assigned to this driver"
            description="Deliveries assigned to this driver will appear here."
          />
        )}
        {!deliveriesLoading && !deliveriesError && deliveries.length > 0 && (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Reference</th>
                  <th>Route</th>
                  <th>Vehicle</th>
                  <th>Scheduled</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {deliveries.map((d) => (
                  <tr key={d.id}>
                    <td>
                      <Link to={`/deliveries/${d.id}`} className="table-link">
                        {d.deliveryNumber}
                      </Link>
                    </td>
                    <td>
                      {d.pickup.label} → {d.destination.label}
                    </td>
                    <td>{d.assignedVehicleRegistration || '—'}</td>
                    <td>{formatUtcToLocal(d.scheduledAt)}</td>
                    <td>
                      <span className={`pill delivery-pill-${d.status.toLowerCase()}`}>
                        {d.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}
