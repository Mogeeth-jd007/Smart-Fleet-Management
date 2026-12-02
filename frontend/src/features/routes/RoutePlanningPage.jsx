import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LeafletMap } from '../../components/common/LeafletMap';
import { LoadingState } from '../../components/common/LoadingState';
import { PageHeader } from '../../components/common/PageHeader';
import { StatusBadge } from '../../components/common/StatusBadge';
import { getDelivery, listDeliveries } from '../../services/deliveryService';
import {
  getRoutePlanByDelivery,
  optimizeRoute,
  saveRoutePlan,
} from '../../services/routeService';
import { listVehicles } from '../../services/vehicleService';
import { formatUtcToLocal } from '../../utils/date';
import { isNonEmpty } from '../../utils/validation';

function emptyStop(index) {
  return {
    stopId: `stop-${Date.now()}-${index}`,
    label: '',
    address: '',
    latitude: '',
    longitude: '',
  };
}

export function RoutePlanningPage() {
  const [searchParams] = useSearchParams();
  const initialDeliveryId = searchParams.get('deliveryId') || '';

  const [vehicles, setVehicles] = useState([]);
  const [deliveries, setDeliveries] = useState([]);
  const [loadingInit, setLoadingInit] = useState(true);
  const [initError, setInitError] = useState('');

  const [vehicleId, setVehicleId] = useState('');
  const [deliveryId, setDeliveryId] = useState(initialDeliveryId);
  const [origin, setOrigin] = useState({
    label: '',
    address: '',
    latitude: '',
    longitude: '',
  });
  const [stops, setStops] = useState([emptyStop(1), emptyStop(2)]);

  const [fieldErrors, setFieldErrors] = useState({});
  const [actionError, setActionError] = useState('');
  const [optimizing, setOptimizing] = useState(false);
  const [saving, setSaving] = useState(false);

  const [proposal, setProposal] = useState(null);
  const [savedPlan, setSavedPlan] = useState(null);

  const loadDeliveryContext = useCallback(async (selectedDelId) => {
    if (!selectedDelId) {
      return;
    }
    try {
      const del = await getDelivery(selectedDelId);
      if (del.assignedVehicleId) {
        setVehicleId(String(del.assignedVehicleId));
      }
      setOrigin((prev) => ({
        label: prev.label || del.pickup.label || '',
        address: prev.address || del.pickup.address || '',
        latitude: prev.latitude,
        longitude: prev.longitude,
      }));
      try {
        const existingRoute = await getRoutePlanByDelivery(selectedDelId);
        setSavedPlan(existingRoute);
      } catch {
        setSavedPlan(null);
      }
    } catch {
      // Ignore if delivery lookup fails; user can still select manually
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    async function init() {
      setLoadingInit(true);
      setInitError('');
      try {
        const [vehiclesRes, deliveriesRes] = await Promise.all([
          listVehicles({ active: true, size: 100 }),
          listDeliveries({ size: 50 }),
        ]);
        if (cancelled) {
          return;
        }
        const activeVehicles = vehiclesRes.items || [];
        setVehicles(activeVehicles);
        setDeliveries(deliveriesRes.items || []);
        if (activeVehicles.length > 0 && !initialDeliveryId) {
          setVehicleId(String(activeVehicles[0].id));
        }
        if (initialDeliveryId) {
          await loadDeliveryContext(initialDeliveryId);
        }
      } catch (err) {
        if (!cancelled) {
          setInitError(err.message || 'Failed to load vehicles and deliveries.');
        }
      } finally {
        if (!cancelled) {
          setLoadingInit(false);
        }
      }
    }
    init();
    return () => {
      cancelled = true;
    };
  }, [initialDeliveryId, loadDeliveryContext]);

  function handleStopChange(index, field, value) {
    setStops((prev) =>
      prev.map((stop, idx) => (idx === index ? { ...stop, [field]: value } : stop))
    );
  }

  function handleAddStop() {
    setStops((prev) => [...prev, emptyStop(prev.length + 1)]);
  }

  function handleRemoveStop(index) {
    setStops((prev) => prev.filter((_, idx) => idx !== index));
  }

  function handleMoveStop(index, delta) {
    const target = index + delta;
    if (target < 0 || target >= stops.length) {
      return;
    }
    setStops((prev) => {
      const copy = [...prev];
      const [item] = copy.splice(index, 1);
      copy.splice(target, 0, item);
      return copy;
    });
  }

  function toPayloadPoint(point, index) {
    return {
      stopId: point.stopId || (index !== undefined ? `stop-${index + 1}` : 'origin'),
      label: point.label.trim(),
      address: point.address.trim(),
      latitude: point.latitude !== '' ? Number(point.latitude) : null,
      longitude: point.longitude !== '' ? Number(point.longitude) : null,
    };
  }

  function validateInputs() {
    const errors = {};
    if (!vehicleId) {
      errors.vehicleId = 'Select an active vehicle';
    }
    if (!isNonEmpty(origin.label)) {
      errors['origin.label'] = 'Origin label is required';
    }
    if (!isNonEmpty(origin.address)) {
      errors['origin.address'] = 'Origin address is required';
    }
    if ((origin.latitude !== '') !== (origin.longitude !== '')) {
      errors.origin = 'Provide both origin latitude and longitude, or leave both blank';
    }
    if (stops.length === 0) {
      errors.stops = 'Add at least one stop';
    }
    stops.forEach((s, idx) => {
      if (!isNonEmpty(s.label)) {
        errors[`stops[${idx}].label`] = 'Stop label is required';
      }
      if (!isNonEmpty(s.address)) {
        errors[`stops[${idx}].address`] = 'Stop address is required';
      }
      if ((s.latitude !== '') !== (s.longitude !== '')) {
        errors[`stops[${idx}]`] = 'Provide both latitude and longitude, or leave both blank';
      }
    });
    return errors;
  }

  async function handleOptimize(event) {
    event.preventDefault();
    setActionError('');
    const errors = validateInputs();
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setOptimizing(true);
    try {
      const result = await optimizeRoute({
        vehicleId: Number(vehicleId),
        deliveryId: deliveryId ? Number(deliveryId) : null,
        origin: toPayloadPoint(origin),
        stops: stops.map((s, idx) => toPayloadPoint(s, idx)),
      });
      setProposal(result);
    } catch (err) {
      setFieldErrors(err.fieldErrors || {});
      setActionError(err.message || 'Failed to compute route order.');
    } finally {
      setOptimizing(false);
    }
  }

  async function handleSaveOrder(useProposed) {
    if (!proposal) {
      return;
    }
    setActionError('');
    setSaving(true);
    try {
      const chosenStops = useProposed
        ? proposal.optimizedStopOrder
        : proposal.originalStops;
      const method = useProposed
        ? proposal.calculationMethod
        : 'ORIGINAL_ORDER_PRESERVED';

      const saved = await saveRoutePlan({
        vehicleId: Number(vehicleId),
        deliveryId: deliveryId ? Number(deliveryId) : null,
        origin: proposal.origin,
        stops: chosenStops,
        calculationMethod: method,
      });
      setSavedPlan(saved);
    } catch (err) {
      setActionError(err.message || 'Failed to save route plan.');
    } finally {
      setSaving(false);
    }
  }

  const activeMapData = useMemo(() => {
    const sourcePlan = proposal
      ? {
          origin: proposal.origin,
          stops: proposal.optimizedStopOrder,
          hasCoords: proposal.coordinatesAvailable,
        }
      : savedPlan
        ? {
            origin: savedPlan.origin,
            stops: savedPlan.stops,
            hasCoords:
              savedPlan.origin?.latitude !== null &&
              savedPlan.stops.every((s) => s.latitude !== null && s.longitude !== null),
          }
        : null;

    if (!sourcePlan || !sourcePlan.hasCoords) {
      return { markers: [], polyline: [] };
    }

    const markers = [
      {
        id: 'origin',
        lat: sourcePlan.origin.latitude,
        lng: sourcePlan.origin.longitude,
        color: '#3fb950',
        selected: true,
        tooltipText: `Origin: ${sourcePlan.origin.label}`,
        popupText: `<strong>Origin: ${sourcePlan.origin.label}</strong><br/>${sourcePlan.origin.address}`,
      },
      ...sourcePlan.stops.map((s, idx) => ({
        id: s.stopId || `stop-${idx + 1}`,
        lat: s.latitude,
        lng: s.longitude,
        color: '#58a6ff',
        tooltipText: `Stop ${idx + 1}: ${s.label}`,
        popupText: `<strong>Stop ${idx + 1}: ${s.label}</strong><br/>${s.address}`,
      })),
    ];

    const polyline = [
      [Number(sourcePlan.origin.latitude), Number(sourcePlan.origin.longitude)],
      ...sourcePlan.stops.map((s) => [Number(s.latitude), Number(s.longitude)]),
    ];

    return { markers, polyline };
  }, [proposal, savedPlan]);

  if (loadingInit) {
    return (
      <section className="page-section">
        <LoadingState message="Loading vehicles and deliveries..." />
      </section>
    );
  }

  if (initError) {
    return (
      <section className="page-section">
        <ErrorState title="Could not initialize Route Planning" message={initError} />
      </section>
    );
  }

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Routing Workspace (MVP)"
        title="Route Planning & Stop Ordering"
        subtitle="Single-vehicle multi-stop ordering using a nearest-neighbour + 2-opt heuristic on straight-line (Haversine) distances. Not a traffic-aware or road-routing optimizer."
        actions={<span className="sim-tag">Haversine Straight-Line</span>}
      />

      {actionError && <ErrorState title="Route planning error" message={actionError} />}

      <div className="card">
        <div className="section-header-inline">
          <h2>Route Configuration</h2>
          <span className="muted tabular-nums">{stops.length} stops configured</span>
        </div>

        <form className="form-stack" onSubmit={handleOptimize} noValidate>
          <div className="form-grid">
            <div className="form-field">
              <label htmlFor="route-vehicle">Vehicle *</label>
              <select
                id="route-vehicle"
                value={vehicleId}
                onChange={(e) => setVehicleId(e.target.value)}
              >
                <option value="">-- Select active vehicle --</option>
                {vehicles.map((v) => (
                  <option key={v.id} value={v.id}>
                    {v.registrationNumber} ({v.vehicleType})
                  </option>
                ))}
              </select>
              {fieldErrors.vehicleId && (
                <span className="field-error">{fieldErrors.vehicleId}</span>
              )}
            </div>

            <div className="form-field">
              <label htmlFor="route-delivery">Linked Delivery (optional)</label>
              <select
                id="route-delivery"
                value={deliveryId}
                onChange={(e) => {
                  const val = e.target.value;
                  setDeliveryId(val);
                  if (val) {
                    loadDeliveryContext(val);
                  } else {
                    setSavedPlan(null);
                  }
                }}
              >
                <option value="">-- Standalone route --</option>
                {deliveries.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.deliveryNumber} ({d.pickup.label} → {d.destination.label})
                  </option>
                ))}
              </select>
            </div>
          </div>

          <hr className="section-divider" />

          <div className="form-subsection">
            <h3>Origin Point</h3>
            {fieldErrors.origin && <span className="field-error">{fieldErrors.origin}</span>}
            <div className="form-grid">
              <div className="form-field">
                <label htmlFor="origin-label">Origin Label *</label>
                <input
                  id="origin-label"
                  type="text"
                  placeholder="e.g. Chennai Depot"
                  value={origin.label}
                  onChange={(e) => setOrigin((p) => ({ ...p, label: e.target.value }))}
                />
                {fieldErrors['origin.label'] && (
                  <span className="field-error">{fieldErrors['origin.label']}</span>
                )}
              </div>
              <div className="form-field">
                <label htmlFor="origin-addr">Origin Address *</label>
                <input
                  id="origin-addr"
                  type="text"
                  value={origin.address}
                  onChange={(e) => setOrigin((p) => ({ ...p, address: e.target.value }))}
                />
                {fieldErrors['origin.address'] && (
                  <span className="field-error">{fieldErrors['origin.address']}</span>
                )}
              </div>
              <div className="form-field">
                <label htmlFor="origin-lat">Latitude (optional)</label>
                <input
                  id="origin-lat"
                  type="number"
                  step="0.000001"
                  className="mono-code"
                  placeholder="e.g. 13.0827"
                  value={origin.latitude}
                  onChange={(e) => setOrigin((p) => ({ ...p, latitude: e.target.value }))}
                />
              </div>
              <div className="form-field">
                <label htmlFor="origin-lng">Longitude (optional)</label>
                <input
                  id="origin-lng"
                  type="number"
                  step="0.000001"
                  className="mono-code"
                  placeholder="e.g. 80.2707"
                  value={origin.longitude}
                  onChange={(e) => setOrigin((p) => ({ ...p, longitude: e.target.value }))}
                />
              </div>
            </div>
          </div>

          <hr className="section-divider" />

          <div className="section-header-inline">
            <h3>Destination Stops ({stops.length})</h3>
            <button type="button" className="btn btn-secondary btn-sm" onClick={handleAddStop}>
              + Add Stop
            </button>
          </div>
          {fieldErrors.stops && <span className="field-error">{fieldErrors.stops}</span>}

          <div className="stops-stack">
            {stops.map((stop, idx) => (
              <div key={stop.stopId} className="stop-card">
                <div className="section-header-inline">
                  <div className="stop-title-row">
                    <span className="stop-index-chip tabular-nums">#{idx + 1}</span>
                    <strong>Stop {idx + 1}</strong>
                  </div>
                  <div className="row-actions">
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      disabled={idx === 0}
                      onClick={() => handleMoveStop(idx, -1)}
                    >
                      Up
                    </button>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      disabled={idx === stops.length - 1}
                      onClick={() => handleMoveStop(idx, 1)}
                    >
                      Down
                    </button>
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      disabled={stops.length <= 1}
                      onClick={() => handleRemoveStop(idx)}
                    >
                      Remove
                    </button>
                  </div>
                </div>
                {fieldErrors[`stops[${idx}]`] && (
                  <span className="field-error">{fieldErrors[`stops[${idx}]`]}</span>
                )}
                <div className="form-grid">
                  <div className="form-field">
                    <label>Stop Label *</label>
                    <input
                      type="text"
                      value={stop.label}
                      onChange={(e) => handleStopChange(idx, 'label', e.target.value)}
                    />
                    {fieldErrors[`stops[${idx}].label`] && (
                      <span className="field-error">{fieldErrors[`stops[${idx}].label`]}</span>
                    )}
                  </div>
                  <div className="form-field">
                    <label>Stop Address *</label>
                    <input
                      type="text"
                      value={stop.address}
                      onChange={(e) => handleStopChange(idx, 'address', e.target.value)}
                    />
                    {fieldErrors[`stops[${idx}].address`] && (
                      <span className="field-error">{fieldErrors[`stops[${idx}].address`]}</span>
                    )}
                  </div>
                  <div className="form-field">
                    <label>Latitude (optional)</label>
                    <input
                      type="number"
                      step="0.000001"
                      className="mono-code"
                      value={stop.latitude}
                      onChange={(e) => handleStopChange(idx, 'latitude', e.target.value)}
                    />
                  </div>
                  <div className="form-field">
                    <label>Longitude (optional)</label>
                    <input
                      type="number"
                      step="0.000001"
                      className="mono-code"
                      value={stop.longitude}
                      onChange={(e) => handleStopChange(idx, 'longitude', e.target.value)}
                    />
                  </div>
                </div>
              </div>
            ))}
          </div>

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={optimizing}>
              {optimizing ? 'Calculating...' : 'Calculate Proposed Order'}
            </button>
          </div>
        </form>
      </div>

      {proposal && (
        <div className="card">
          <div className="page-header" style={{ marginBottom: '16px' }}>
            <div>
              <h2 style={{ margin: '0 0 4px 0' }}>Proposed vs. Original Order</h2>
              <p className="muted">{proposal.note}</p>
            </div>
            <div className="row-actions">
              <button
                type="button"
                className="btn btn-primary"
                disabled={saving}
                onClick={() => handleSaveOrder(true)}
              >
                {saving ? 'Saving...' : 'Accept & Save Proposed Order'}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                disabled={saving}
                onClick={() => handleSaveOrder(false)}
              >
                Keep &amp; Save Original Order
              </button>
            </div>
          </div>

          <div className="detail-stat-strip">
            <div>
              <span className="kpi-label">Calculation Method</span>
              <strong>{proposal.calculationMethod}</strong>
            </div>
            <div>
              <span className="kpi-label">Distance Type</span>
              <strong>{proposal.distanceType}</strong>
            </div>
            <div>
              <span className="kpi-label">Original Straight-Line Estimate</span>
              <strong className="tabular-nums">
                {proposal.originalEstimatedDistanceKm !== null
                  ? `${proposal.originalEstimatedDistanceKm} km`
                  : 'Unavailable (missing coords)'}
              </strong>
            </div>
            <div>
              <span className="kpi-label">Proposed Straight-Line Estimate</span>
              <strong className="tabular-nums" style={{ color: 'var(--accent-primary)' }}>
                {proposal.estimatedDistanceKm !== null
                  ? `${proposal.estimatedDistanceKm} km`
                  : 'Unavailable (missing coords)'}
              </strong>
            </div>
          </div>

          <div className="comparison-grid">
            <div className="comparison-panel">
              <h3>Original Order</h3>
              <ol className="stop-list">
                {proposal.originalStops.map((s) => (
                  <li key={s.stopId}>
                    <strong>{s.label}</strong> — <span className="muted">{s.address}</span>
                  </li>
                ))}
              </ol>
            </div>
            <div className="comparison-panel comparison-panel-proposed">
              <h3>Proposed Order</h3>
              <ol className="stop-list">
                {proposal.optimizedStopOrder.map((s) => (
                  <li key={s.stopId}>
                    <strong>{s.label}</strong> — <span className="muted">{s.address}</span>{' '}
                    <span className="stop-was-tag tabular-nums">(was #{s.originalOrder})</span>
                  </li>
                ))}
              </ol>
            </div>
          </div>
        </div>
      )}

      {(proposal || savedPlan) && (
        <div className="card">
          <div className="section-header-inline">
            <h2>Route Map Preview</h2>
            <span className="muted">Straight-line stop sequence</span>
          </div>
          {activeMapData.markers.length === 0 ? (
            <EmptyState
              title="Map preview unavailable"
              description="Provide latitude and longitude on the origin and all stops to visualize the straight-line route on the map. Road-routing geometry is not included in the MVP."
            />
          ) : (
            <LeafletMap
              height="420px"
              markers={activeMapData.markers}
              polyline={activeMapData.polyline}
            />
          )}
        </div>
      )}

      {savedPlan && (
        <div className="card">
          <div className="section-header-inline">
            <h2>
              Saved Route Plan <span className="mono-code">#{savedPlan.id}</span>
            </h2>
            <StatusBadge status="AVAILABLE" label="Saved" />
          </div>
          <dl className="status-grid">
            <div>
              <dt>Vehicle</dt>
              <dd className="mono-code">
                {savedPlan.vehicleRegistrationNumber || `Vehicle #${savedPlan.vehicleId}`}
              </dd>
            </div>
            <div>
              <dt>Linked Delivery</dt>
              <dd>
                {savedPlan.deliveryId ? (
                  <Link to={`/deliveries/${savedPlan.deliveryId}`} className="table-link mono-code">
                    Delivery #{savedPlan.deliveryId}
                  </Link>
                ) : (
                  <span className="muted">Standalone</span>
                )}
              </dd>
            </div>
            <div>
              <dt>Method / Distance Type</dt>
              <dd>
                {savedPlan.calculationMethod} ({savedPlan.distanceType})
              </dd>
            </div>
            <div>
              <dt>Estimated Distance</dt>
              <dd className="tabular-nums">
                {savedPlan.estimatedDistanceKm !== null
                  ? `${savedPlan.estimatedDistanceKm} km (straight-line)`
                  : 'Unavailable'}
              </dd>
            </div>
            <div>
              <dt>Saved At (Local)</dt>
              <dd className="tabular-nums">{formatUtcToLocal(savedPlan.createdAt)}</dd>
            </div>
          </dl>
          <hr className="section-divider" />
          <h3>Saved Stop Sequence</h3>
          <ol className="stop-list">
            {savedPlan.stops.map((s) => (
              <li key={s.stopId}>
                <strong>{s.label}</strong> — <span className="muted">{s.address}</span>
              </li>
            ))}
          </ol>
        </div>
      )}
    </section>
  );
}
