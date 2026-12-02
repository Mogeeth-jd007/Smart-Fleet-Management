import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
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
        <Link to="/deliveries" className="btn btn-secondary">
          Back to Deliveries
        </Link>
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
      <div className="page-header">
        <div>
          <h1>{delivery.deliveryNumber}</h1>
          <p className="muted">
            {delivery.pickup.label} → {delivery.destination.label}
          </p>
        </div>
        <div className="row-actions">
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
              className="btn btn-secondary"
              disabled={actionBusy}
              onClick={() => handleStatusTransition('CANCELLED', 'Cancelled')}
            >
              Cancel Delivery
            </button>
          )}
        </div>
      </div>

      {actionError && <ErrorState title="Operation could not be completed" message={actionError} />}

      <div className="card">
        <h2>Delivery Details</h2>
        <dl className="status-grid">
          <div>
            <dt>Reference</dt>
            <dd>{delivery.deliveryNumber}</dd>
          </div>
          <div>
            <dt>Current Status</dt>
            <dd>
              <span className={`pill delivery-pill-${delivery.status.toLowerCase()}`}>
                {delivery.status}
              </span>
            </dd>
          </div>
          <div>
            <dt>Weight (kg)</dt>
            <dd>{delivery.weightKg}</dd>
          </div>
          <div>
            <dt>Scheduled At (Local)</dt>
            <dd>{formatUtcToLocal(delivery.scheduledAt)}</dd>
          </div>
          <div>
            <dt>Pickup</dt>
            <dd>
              {delivery.pickup.label} — {delivery.pickup.address}
            </dd>
          </div>
          <div>
            <dt>Destination</dt>
            <dd>
              {delivery.destination.label} — {delivery.destination.address}
            </dd>
          </div>
          <div>
            <dt>Assigned Vehicle</dt>
            <dd>
              {delivery.assignedVehicleId ? (
                <Link to={`/vehicles/${delivery.assignedVehicleId}`} className="table-link">
                  {delivery.assignedVehicleRegistration || `Vehicle #${delivery.assignedVehicleId}`}
                </Link>
              ) : (
                'Not assigned'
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
                'Not assigned'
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
            Backend verifies vehicle availability, capacity ({delivery.weightKg} kg), and driver licence validity.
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
        <h2>Status History</h2>
        {(!delivery.statusHistory || delivery.statusHistory.length === 0) && (
          <EmptyState title="No status transitions recorded" />
        )}
        {delivery.statusHistory && delivery.statusHistory.length > 0 && (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>From</th>
                  <th>To</th>
                  <th>Changed By</th>
                  <th>Timestamp (Local)</th>
                </tr>
              </thead>
              <tbody>
                {delivery.statusHistory.map((entry) => (
                  <tr key={entry.id}>
                    <td>{entry.oldStatus || '—'}</td>
                    <td>
                      <span className={`pill delivery-pill-${entry.newStatus.toLowerCase()}`}>
                        {entry.newStatus}
                      </span>
                    </td>
                    <td>{entry.changedByName}</td>
                    <td>{formatUtcToLocal(entry.changedAt)}</td>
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
