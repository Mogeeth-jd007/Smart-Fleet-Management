import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { PageHeader } from '../../components/common/PageHeader';
import { StatusBadge } from '../../components/common/StatusBadge';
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
        <div>
          <Link to="/vehicles" className="btn btn-secondary">
            Back to Vehicles
          </Link>
        </div>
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
      <PageHeader
        eyebrow="Vehicle Profile"
        title={<span className="mono-code">{vehicle.registrationNumber}</span>}
        subtitle={`${vehicle.make} ${vehicle.model} (${vehicle.vehicleType})`}
        actions={
          <>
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
              className="btn btn-danger"
              disabled={!vehicle.active || vehicle.status === 'ON_DELIVERY' || deactivating}
              onClick={handleDeactivate}
            >
              {deactivating ? 'Deactivating...' : 'Deactivate'}
            </button>
          </>
        }
      />

      {error && <ErrorState title="Action failed" message={error} />}

      <div className="card">
        <div className="section-header-inline">
          <h2>Vehicle Information</h2>
          <StatusBadge status={vehicle.status} />
        </div>
        <dl className="status-grid">
          <div>
            <dt>Registration Number</dt>
            <dd className="mono-reg">{vehicle.registrationNumber}</dd>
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
            <dt>Capacity</dt>
            <dd className="tabular-nums">{vehicle.capacityKg} kg</dd>
          </div>
          <div>
            <dt>Current Odometer</dt>
            <dd className="tabular-nums">{vehicle.currentOdometerKm} km</dd>
          </div>
          <div>
            <dt>Account Active</dt>
            <dd>
              <StatusBadge
                status={vehicle.active ? 'ACTIVE' : 'INACTIVE'}
                label={vehicle.active ? 'Active' : 'Deactivated'}
              />
            </dd>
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
                      <Link to={`/deliveries/${d.id}`} className="table-link mono-code">
                        {d.deliveryNumber}
                      </Link>
                    </td>
                    <td>
                      {d.pickup.label} → {d.destination.label}
                    </td>
                    <td>{d.assignedDriverName || '—'}</td>
                    <td>{formatUtcToLocal(d.scheduledAt)}</td>
                    <td>
                      <StatusBadge status={d.status} />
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
              <div className="detail-stat-strip">
                <div>
                  <span className="kpi-label">Total Fuel</span>
                  <strong className="tabular-nums">{fuelSummary.totalFuelLitres} L</strong>
                </div>
                <div>
                  <span className="kpi-label">Total Cost</span>
                  <strong className="tabular-nums">
                    {formatCurrencyInr(fuelSummary.totalCost)}
                  </strong>
                </div>
                {fuelSummary.mileageAvailable && (
                  <>
                    <div>
                      <span className="kpi-label">Mileage</span>
                      <strong className="tabular-nums">
                        {fuelSummary.mileageKmPerLitre} km/L
                      </strong>
                    </div>
                    <div>
                      <span className="kpi-label">Cost per km</span>
                      <strong className="tabular-nums">
                        {formatCurrencyInr(fuelSummary.costPerKm)} / km
                      </strong>
                    </div>
                  </>
                )}
              </div>
            )}
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Recorded At (Local)</th>
                    <th className="num-col">Odometer (km)</th>
                    <th className="num-col">Fuel (L)</th>
                    <th className="num-col">Total Cost</th>
                  </tr>
                </thead>
                <tbody>
                  {fuelRecords.map((rec) => (
                    <tr key={rec.id}>
                      <td>{formatUtcToLocal(rec.recordedAt)}</td>
                      <td className="num-col tabular-nums">{rec.odometerKm}</td>
                      <td className="num-col tabular-nums">{rec.fuelLitres}</td>
                      <td className="num-col tabular-nums">{formatCurrencyInr(rec.totalCost)}</td>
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
              <div className="detail-stat-strip">
                <div>
                  <span className="kpi-label">Reminder Status</span>
                  <div>
                    <StatusBadge status={maintenanceReminder.dueStatus} />
                  </div>
                </div>
                <div>
                  <span className="kpi-label">Next Service Odometer</span>
                  <strong className="tabular-nums">
                    {maintenanceReminder.nextServiceOdometerKm} km
                  </strong>
                </div>
                <div>
                  <span className="kpi-label">Remaining Distance</span>
                  <strong className="tabular-nums">{maintenanceReminder.remainingKm} km</strong>
                </div>
              </div>
            )}
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Service Date</th>
                    <th className="num-col">Odometer (km)</th>
                    <th>Description</th>
                    <th className="num-col">Interval (km)</th>
                    <th className="num-col">Cost</th>
                  </tr>
                </thead>
                <tbody>
                  {maintenanceRecords.map((rec) => (
                    <tr key={rec.id}>
                      <td className="tabular-nums">{rec.serviceDate}</td>
                      <td className="num-col tabular-nums">{rec.odometerAtServiceKm}</td>
                      <td>{rec.description}</td>
                      <td className="num-col tabular-nums">{rec.serviceIntervalKm}</td>
                      <td className="num-col tabular-nums">{formatCurrencyInr(rec.cost)}</td>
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
