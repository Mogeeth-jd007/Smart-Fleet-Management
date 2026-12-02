import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { PageHeader } from '../../components/common/PageHeader';
import { StatusBadge } from '../../components/common/StatusBadge';
import {
  assignDelivery,
  getDelivery,
  updateDeliveryStatus,
} from '../../services/deliveryService';
import { listDrivers } from '../../services/driverService';
import { listVehicles } from '../../services/vehicleService';
import { formatUtcToLocal } from '../../utils/date';

export function DeliveryDetailsPage() {
  const { id } = useParams();
  const [delivery, setDelivery] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [vehicles, setVehicles] = useState([]);
  const [drivers, setDrivers] = useState([]);
  const [optionsLoading, setOptionsLoading] = useState(false);

  const [selectedVehicleId, setSelectedVehicleId] = useState('');
  const [selectedDriverId, setSelectedDriverId] = useState('');
  const [assignFieldErrors, setAssignFieldErrors] = useState({});
  const [actionError, setActionError] = useState('');
  const [actionBusy, setActionBusy] = useState(false);

  const loadEligibilityOptions = useCallback(async () => {
    setOptionsLoading(true);
    try {
      const [vehiclesRes, driversRes] = await Promise.all([
        listVehicles({ active: true, status: 'AVAILABLE', size: 100 }),
        listDrivers({ eligibleOnly: true, size: 100 }),
      ]);
      setVehicles(vehiclesRes.items || []);
      setDrivers(driversRes.items || []);
    } catch (err) {
      setActionError(err.message || 'Failed to load eligible vehicles and drivers.');
    } finally {
      setOptionsLoading(false);
    }
  }, []);

  const loadDelivery = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await getDelivery(id);
      setDelivery(result);
      if (result.status === 'PENDING') {
        loadEligibilityOptions();
      }
    } catch (err) {
      setError(err.message || 'Failed to load delivery details.');
    } finally {
      setLoading(false);
    }
  }, [id, loadEligibilityOptions]);

  useEffect(() => {
    loadDelivery();
  }, [loadDelivery]);

  async function handleAssign(event) {
    event.preventDefault();
    setActionError('');
    const errors = {};
    if (!selectedVehicleId) {
      errors.vehicleId = 'Select an eligible vehicle';
    }
    if (!selectedDriverId) {
      errors.driverId = 'Select an eligible driver';
    }
    if (Object.keys(errors).length > 0) {
      setAssignFieldErrors(errors);
      return;
    }

    setAssignFieldErrors({});
    setActionBusy(true);
    try {
      const updated = await assignDelivery(delivery.id, {
        vehicleId: selectedVehicleId,
        driverId: selectedDriverId,
      });
      setDelivery(updated);
    } catch (err) {
      setAssignFieldErrors(err.fieldErrors || {});
      setActionError(err.message || 'Assignment failed.');
      await loadEligibilityOptions();
    } finally {
      setActionBusy(false);
    }
  }

  async function handleStatusTransition(nextStatus, label) {
    const confirmed = window.confirm(
      `Confirm status change for ${delivery.deliveryNumber} from ${delivery.status} to ${nextStatus}?`
    );
    if (!confirmed) {
      return;
    }

    setActionBusy(true);
    setActionError('');
    try {
      const updated = await updateDeliveryStatus(delivery.id, nextStatus);
      setDelivery(updated);
    } catch (err) {
      setActionError(err.message || `Failed to mark delivery as ${label}.`);
    } finally {
      setActionBusy(false);
    }
  }

  if (loading) {
    return (
      <section className="page-section">
        <LoadingState message="Loading delivery details..." />
      </section>
    );
  }

  if (error && !delivery) {
    return (
      <section className="page-section">
        <ErrorState title="Could not load delivery" message={error} onRetry={loadDelivery} />
        <div>
          <Link to="/deliveries" className="btn btn-secondary">
            Back to Deliveries
          </Link>
        </div>
      </section>
    );
  }

  if (!delivery) {
    return (
      <section className="page-section">
        <EmptyState title="Delivery not found" />
      </section>
    );
  }

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Shipment Order"
        title={<span className="mono-code">{delivery.deliveryNumber}</span>}
        subtitle={`${delivery.pickup.label} → ${delivery.destination.label}`}
        actions={
          <>
            <Link to="/deliveries" className="btn btn-secondary">
              Back to List
            </Link>
            <Link to={`/routes?deliveryId=${delivery.id}`} className="btn btn-secondary">
              Plan / View Route
            </Link>
            {delivery.status === 'ASSIGNED' && (
              <button
                type="button"
                className="btn btn-primary"
                disabled={actionBusy}
                onClick={() => handleStatusTransition('IN_TRANSIT', 'In Transit')}
              >
                Start Transit (In Transit)
              </button>
            )}
            {delivery.status === 'IN_TRANSIT' && (
              <button
                type="button"
                className="btn btn-primary"
                disabled={actionBusy}
                onClick={() => handleStatusTransition('DELIVERED', 'Delivered')}
              >
                Mark Delivered
              </button>
            )}
            {(delivery.status === 'PENDING' ||
              delivery.status === 'ASSIGNED' ||
              delivery.status === 'IN_TRANSIT') && (
              <button
                type="button"
                className="btn btn-danger"
                disabled={actionBusy}
                onClick={() => handleStatusTransition('CANCELLED', 'Cancelled')}
              >
                Cancel Delivery
              </button>
            )}
          </>
        }
      />

      {actionError && <ErrorState title="Operation could not be completed" message={actionError} />}

      <div className="card">
        <div className="section-header-inline">
          <h2>Delivery Overview</h2>
          <StatusBadge status={delivery.status} />
        </div>

        <div className="route-endpoints">
          <div className="route-endpoint-box">
            <span className="kpi-label">Pickup Location</span>
            <strong>{delivery.pickup.label}</strong>
            <span className="muted">{delivery.pickup.address}</span>
          </div>
          <div className="route-endpoint-box">
            <span className="kpi-label">Destination Location</span>
            <strong>{delivery.destination.label}</strong>
            <span className="muted">{delivery.destination.address}</span>
          </div>
        </div>

        <dl className="status-grid">
          <div>
            <dt>Reference</dt>
            <dd className="mono-code">{delivery.deliveryNumber}</dd>
          </div>
          <div>
            <dt>Weight</dt>
            <dd className="tabular-nums">{delivery.weightKg} kg</dd>
          </div>
          <div>
            <dt>Scheduled At (Local)</dt>
            <dd className="tabular-nums">{formatUtcToLocal(delivery.scheduledAt)}</dd>
          </div>
          <div>
            <dt>Assigned Vehicle</dt>
            <dd>
              {delivery.assignedVehicleId ? (
                <Link to={`/vehicles/${delivery.assignedVehicleId}`} className="table-link mono-code">
                  {delivery.assignedVehicleRegistration || `Vehicle #${delivery.assignedVehicleId}`}
                </Link>
              ) : (
                <span className="muted">Not assigned</span>
              )}
            </dd>
          </div>
          <div>
            <dt>Assigned Driver</dt>
            <dd>
              {delivery.assignedDriverId ? (
                <Link to={`/drivers/${delivery.assignedDriverId}`} className="table-link">
                  {delivery.assignedDriverName || `Driver #${delivery.assignedDriverId}`}
                </Link>
              ) : (
                <span className="muted">Not assigned</span>
              )}
            </dd>
          </div>
          <div className="status-full">
            <dt>Package Description</dt>
            <dd>{delivery.packageDescription}</dd>
          </div>
        </dl>
      </div>

      {delivery.status === 'PENDING' && (
        <div className="card">
          <h2>Assign Vehicle &amp; Driver</h2>
          <p className="muted">
            Backend verifies vehicle availability, payload capacity ({delivery.weightKg} kg), and
            driver licence validity.
          </p>
          {optionsLoading ? (
            <LoadingState message="Loading eligible vehicles and drivers..." />
          ) : (
            <form className="form-grid" onSubmit={handleAssign} noValidate>
              <div className="form-field">
                <label htmlFor="assign-vehicle">Eligible Vehicle *</label>
                <select
                  id="assign-vehicle"
                  value={selectedVehicleId}
                  onChange={(e) => setSelectedVehicleId(e.target.value)}
                  disabled={actionBusy}
                >
                  <option value="">-- Select available vehicle --</option>
                  {vehicles.map((v) => (
                    <option key={v.id} value={v.id}>
                      {v.registrationNumber} ({v.vehicleType}, cap {v.capacityKg} kg)
                    </option>
                  ))}
                </select>
                {assignFieldErrors.vehicleId && (
                  <span className="field-error">{assignFieldErrors.vehicleId}</span>
                )}
              </div>

              <div className="form-field">
                <label htmlFor="assign-driver">Eligible Driver *</label>
                <select
                  id="assign-driver"
                  value={selectedDriverId}
                  onChange={(e) => setSelectedDriverId(e.target.value)}
                  disabled={actionBusy}
                >
                  <option value="">-- Select active driver --</option>
                  {drivers.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.fullName} (Licence {d.licenceNumber}, exp {d.licenceExpiryDate})
                    </option>
                  ))}
                </select>
                {assignFieldErrors.driverId && (
                  <span className="field-error">{assignFieldErrors.driverId}</span>
                )}
              </div>

              <div className="form-actions">
                <button type="submit" className="btn btn-primary" disabled={actionBusy}>
                  {actionBusy ? 'Assigning...' : 'Assign Delivery'}
                </button>
              </div>
            </form>
          )}
        </div>
      )}

      <div className="card">
        <div className="section-header-inline">
          <h2>Status History</h2>
          <span className="muted tabular-nums">
            {delivery.statusHistory ? delivery.statusHistory.length : 0} events
          </span>
        </div>

        {(!delivery.statusHistory || delivery.statusHistory.length === 0) && (
          <EmptyState title="No status transitions recorded" />
        )}

        {delivery.statusHistory && delivery.statusHistory.length > 0 && (
          <ol className="status-timeline">
            {delivery.statusHistory.map((entry) => (
              <li key={entry.id} className="timeline-item">
                <span className="timeline-marker" aria-hidden="true" />
                <div className="timeline-content">
                  <div className="timeline-top">
                    <div className="timeline-statuses">
                      <StatusBadge status={entry.newStatus} />
                      <span className="muted">
                        {entry.oldStatus ? `from ${entry.oldStatus}` : 'Initial status'}
                      </span>
                    </div>
                    <span className="muted tabular-nums timeline-time">
                      {formatUtcToLocal(entry.changedAt)}
                    </span>
                  </div>
                  <div className="timeline-meta">
                    Changed by <strong>{entry.changedByName}</strong>
                  </div>
                </div>
              </li>
            ))}
          </ol>
        )}
      </div>
    </section>
  );
}
