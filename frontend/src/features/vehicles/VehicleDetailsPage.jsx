import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { listDeliveries } from '../../services/deliveryService';
import { getVehicleFuelSummary, listFuelRecords } from '../../services/fuelService';
import {
  getMaintenanceOverview,
  listMaintenanceRecords,
} from '../../services/maintenanceService';
import { deactivateVehicle, getVehicle } from '../../services/vehicleService';
import { formatUtcToLocal } from '../../utils/date';
import { formatCurrencyInr } from '../../utils/formatting';

export function VehicleDetailsPage() {
  const { id } = useParams();
  const [vehicle, setVehicle] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [deactivating, setDeactivating] = useState(false);

  const [deliveries, setDeliveries] = useState([]);
  const [deliveriesLoading, setDeliveriesLoading] = useState(true);
  const [deliveriesError, setDeliveriesError] = useState('');

  const [fuelRecords, setFuelRecords] = useState([]);
  const [fuelSummary, setFuelSummary] = useState(null);
  const [fuelLoading, setFuelLoading] = useState(true);
  const [fuelError, setFuelError] = useState('');

  const [maintenanceRecords, setMaintenanceRecords] = useState([]);
  const [maintenanceReminder, setMaintenanceReminder] = useState(null);
  const [maintenanceLoading, setMaintenanceLoading] = useState(true);
  const [maintenanceError, setMaintenanceError] = useState('');

  const loadVehicle = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await getVehicle(id);
      setVehicle(data);
    } catch (err) {
      setError(err.message || 'Failed to load vehicle details.');
    } finally {
      setLoading(false);
    }
  }, [id]);

  const loadDeliveries = useCallback(async () => {
    setDeliveriesLoading(true);
    setDeliveriesError('');
    try {
      const res = await listDeliveries({ vehicleId: id, size: 10 });
      setDeliveries(res.items || []);
    } catch (err) {
      setDeliveriesError(err.message || 'Failed to load vehicle delivery history.');
    } finally {
      setDeliveriesLoading(false);
    }
  }, [id]);

  const loadFuel = useCallback(async () => {
    setFuelLoading(true);
    setFuelError('');
    try {
      const [recordsRes, summaryRes] = await Promise.all([
        listFuelRecords({ vehicleId: id, size: 10 }),
        getVehicleFuelSummary(id),
      ]);
      setFuelRecords(recordsRes.items || []);
      setFuelSummary(summaryRes);
    } catch (err) {
      setFuelError(err.message || 'Failed to load vehicle fuel history.');
    } finally {
      setFuelLoading(false);
    }
  }, [id]);

  const loadMaintenance = useCallback(async () => {
    setMaintenanceLoading(true);
    setMaintenanceError('');
    try {
      const [recordsRes, overviewRes] = await Promise.all([
        listMaintenanceRecords({ vehicleId: id, size: 10 }),
        getMaintenanceOverview({ vehicleId: id }),
      ]);
      setMaintenanceRecords(recordsRes.items || []);
      setMaintenanceReminder(overviewRes[0] || null);
    } catch (err) {
      setMaintenanceError(err.message || 'Failed to load maintenance history.');
    } finally {
      setMaintenanceLoading(false);
    }
  }, [id]);

  useEffect(() => {
    loadVehicle();
    loadDeliveries();
    loadFuel();
    loadMaintenance();
  }, [loadVehicle, loadDeliveries, loadFuel, loadMaintenance]);

  async function handleDeactivate() {
    if (!vehicle) {
      return;
    }
    const confirmed = window.confirm(
      `Deactivate vehicle ${vehicle.registrationNumber}? Historical records will be preserved.`
    );
    if (!confirmed) {
      return;
    }

    setDeactivating(true);
    setError('');
    try {
      const updated = await deactivateVehicle(vehicle.id);
      setVehicle(updated);
    } catch (err) {
      setError(err.message || 'Failed to deactivate vehicle.');
    } finally {
      setDeactivating(false);
    }
  }

  if (loading) {
    return (
      <section className="page-section">
        <LoadingState message="Loading vehicle details..." />
      </section>
    );
  }

  if (error && !vehicle) {
    return (
      <section className="page-section">
        <ErrorState title="Could not load vehicle" message={error} onRetry={loadVehicle} />
        <Link to="/vehicles" className="btn btn-secondary">
          Back to Vehicles
        </Link>
      </section>
    );
  }

  if (!vehicle) {
    return (
      <section className="page-section">
        <EmptyState title="Vehicle not found" />
      </section>
    );
  }

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>{vehicle.registrationNumber}</h1>
          <p className="muted">
            {vehicle.make} {vehicle.model} ({vehicle.vehicleType})
          </p>
        </div>
        <div className="row-actions">
          <Link to="/vehicles" className="btn btn-secondary">
            Back to List
          </Link>
          {vehicle.active && (
            <Link to={`/vehicles/${vehicle.id}/edit`} className="btn btn-primary">
              Edit Vehicle
            </Link>
          )}
          <button
            type="button"
            className="btn btn-secondary"
            disabled={!vehicle.active || vehicle.status === 'ON_DELIVERY' || deactivating}
            onClick={handleDeactivate}
          >
            {deactivating ? 'Deactivating...' : 'Deactivate'}
          </button>
        </div>
      </div>

      {error && <ErrorState title="Action failed" message={error} />}

      <div className="card">
        <h2>Vehicle Information</h2>
        <dl className="status-grid">
          <div>
            <dt>Registration Number</dt>
            <dd>{vehicle.registrationNumber}</dd>
          </div>
          <div>
            <dt>Vehicle Type</dt>
            <dd>{vehicle.vehicleType}</dd>
          </div>
          <div>
            <dt>Make / Model</dt>
            <dd>
              {vehicle.make} {vehicle.model}
            </dd>
          </div>
          <div>
            <dt>Capacity (kg)</dt>
            <dd>{vehicle.capacityKg}</dd>
          </div>
          <div>
            <dt>Current Odometer (km)</dt>
            <dd>{vehicle.currentOdometerKm}</dd>
          </div>
          <div>
            <dt>Status</dt>
            <dd>
              <span className={`pill status-pill-${vehicle.status.toLowerCase()}`}>
                {vehicle.status}
              </span>
            </dd>
          </div>
          <div>
            <dt>Active</dt>
            <dd>{vehicle.active ? 'Yes' : 'No (Deactivated)'}</dd>
          </div>
          <div>
            <dt>Last Updated (Local)</dt>
            <dd>{formatUtcToLocal(vehicle.updatedAt)}</dd>
          </div>
        </dl>
      </div>

      <div className="card">
        <div className="section-header-inline">
          <h2>Delivery History</h2>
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
            title="No deliveries recorded for this vehicle"
            description="Deliveries assigned to this vehicle will appear here."
          />
        )}
        {!deliveriesLoading && !deliveriesError && deliveries.length > 0 && (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Reference</th>
                  <th>Route</th>
                  <th>Driver</th>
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
                    <td>{d.assignedDriverName || '—'}</td>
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

      <div className="card">
        <div className="section-header-inline">
          <h2>Fuel History</h2>
          <Link to="/fuel" className="table-link">
            Open Fuel Records
          </Link>
        </div>
        {fuelLoading && <LoadingState message="Loading fuel history..." />}
        {!fuelLoading && fuelError && (
          <ErrorState title="Could not load fuel history" message={fuelError} onRetry={loadFuel} />
        )}
        {!fuelLoading && !fuelError && fuelRecords.length === 0 && (
          <EmptyState
            title="No fuel records for this vehicle"
            description="Fuel entries and mileage metrics will appear here once recorded."
          />
        )}
        {!fuelLoading && !fuelError && fuelRecords.length > 0 && (
          <>
            {fuelSummary && (
              <dl className="status-grid" style={{ marginBottom: '1rem' }}>
                <div>
                  <dt>Total Fuel</dt>
                  <dd>{fuelSummary.totalFuelLitres} L</dd>
                </div>
                <div>
                  <dt>Total Cost</dt>
                  <dd>{formatCurrencyInr(fuelSummary.totalCost)}</dd>
                </div>
                {fuelSummary.mileageAvailable && (
                  <>
                    <div>
                      <dt>Mileage</dt>
                      <dd>{fuelSummary.mileageKmPerLitre} km/L</dd>
                    </div>
                    <div>
                      <dt>Cost per km</dt>
                      <dd>{formatCurrencyInr(fuelSummary.costPerKm)} / km</dd>
                    </div>
                  </>
                )}
              </dl>
            )}
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Recorded At (Local)</th>
                    <th>Odometer (km)</th>
                    <th>Fuel (L)</th>
                    <th>Total Cost</th>
                  </tr>
                </thead>
                <tbody>
                  {fuelRecords.map((rec) => (
                    <tr key={rec.id}>
                      <td>{formatUtcToLocal(rec.recordedAt)}</td>
                      <td>{rec.odometerKm}</td>
                      <td>{rec.fuelLitres}</td>
                      <td>{formatCurrencyInr(rec.totalCost)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </div>

      <div className="card">
        <div className="section-header-inline">
          <h2>Maintenance History</h2>
          <Link to="/maintenance" className="table-link">
            Open Maintenance
          </Link>
        </div>
        {maintenanceLoading && <LoadingState message="Loading maintenance history..." />}
        {!maintenanceLoading && maintenanceError && (
          <ErrorState
            title="Could not load maintenance history"
            message={maintenanceError}
            onRetry={loadMaintenance}
          />
        )}
        {!maintenanceLoading && !maintenanceError && maintenanceRecords.length === 0 && (
          <EmptyState
            title="No maintenance records for this vehicle"
            description="Completed services and rule-based service interval reminders will appear here."
          />
        )}
        {!maintenanceLoading && !maintenanceError && maintenanceRecords.length > 0 && (
          <>
            {maintenanceReminder && maintenanceReminder.hasServiceRecord && (
              <dl className="status-grid" style={{ marginBottom: '1rem' }}>
                <div>
                  <dt>Reminder Status</dt>
                  <dd>
                    <span className={`pill due-pill-${maintenanceReminder.dueStatus.toLowerCase()}`}>
                      {maintenanceReminder.dueStatus}
                    </span>
                  </dd>
                </div>
                <div>
                  <dt>Next Service Odometer</dt>
                  <dd>{maintenanceReminder.nextServiceOdometerKm} km</dd>
                </div>
                <div>
                  <dt>Remaining Distance</dt>
                  <dd>{maintenanceReminder.remainingKm} km</dd>
                </div>
              </dl>
            )}
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Service Date</th>
                    <th>Odometer (km)</th>
                    <th>Description</th>
                    <th>Interval (km)</th>
                    <th>Cost</th>
                  </tr>
                </thead>
                <tbody>
                  {maintenanceRecords.map((rec) => (
                    <tr key={rec.id}>
                      <td>{rec.serviceDate}</td>
                      <td>{rec.odometerAtServiceKm}</td>
                      <td>{rec.description}</td>
                      <td>{rec.serviceIntervalKm}</td>
                      <td>{formatCurrencyInr(rec.cost)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </div>
    </section>
  );
}
