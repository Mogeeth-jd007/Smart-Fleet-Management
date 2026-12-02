import { useCallback, useEffect, useMemo, useState } from 'react';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LeafletMap } from '../../components/common/LeafletMap';
import { LoadingState } from '../../components/common/LoadingState';
import { NavIcon } from '../../components/common/NavIcon';
import { PageHeader } from '../../components/common/PageHeader';
import { PaginationBar } from '../../components/common/PaginationBar';
import { StatusBadge } from '../../components/common/StatusBadge';
import {
  fetchLatestLocations,
  fetchVehicleLocationHistory,
  ingestSimulatedLocation,
} from '../../services/trackingService';
import { formatUtcToLocal } from '../../utils/date';

const STATUS_LABELS = {
  MOVING: 'Moving',
  STOPPED: 'Stopped',
  NO_RECENT_UPDATE: 'No recent update',
};

const STATUS_COLORS = {
  MOVING: '#3fb950',
  STOPPED: '#58a6ff',
  NO_RECENT_UPDATE: '#8b949e',
};

const DEFAULT_POLL_MS = Number(import.meta.env.VITE_TRACKING_POLL_MS || 10000);

export function TrackingPage() {
  const [vehicles, setVehicles] = useState([]);
  const [selectedVehicleId, setSelectedVehicleId] = useState(null);
  const [pollIntervalMs, setPollIntervalMs] = useState(DEFAULT_POLL_MS);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [historyData, setHistoryData] = useState({ items: [], page: 0, size: 10, totalElements: 0 });
  const [historyPage, setHistoryPage] = useState(0);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [historyError, setHistoryError] = useState('');

  const [pingLat, setPingLat] = useState('13.0827');
  const [pingLng, setPingLng] = useState('80.2707');
  const [pingSpeed, setPingSpeed] = useState('42');
  const [pingError, setPingError] = useState('');
  const [pingSubmitting, setPingSubmitting] = useState(false);

  const loadLatest = useCallback(async ({ silent = false } = {}) => {
    if (!silent) {
      setLoading(true);
    }
    setError('');
    try {
      const list = await fetchLatestLocations();
      setVehicles(list);
      setSelectedVehicleId((prev) => {
        if (prev && list.some((item) => item.vehicleId === prev)) {
          return prev;
        }
        return list.length > 0 ? list[0].vehicleId : null;
      });
    } catch (err) {
      setError(err.message || 'Failed to load latest vehicle positions.');
    } finally {
      if (!silent) {
        setLoading(false);
      }
    }
  }, []);

  const loadHistory = useCallback(async (vehicleId, page) => {
    if (!vehicleId) {
      setHistoryData({ items: [], page: 0, size: 10, totalElements: 0 });
      return;
    }
    setHistoryLoading(true);
    setHistoryError('');
    try {
      const result = await fetchVehicleLocationHistory(vehicleId, { page, size: 10 });
      setHistoryData(result);
    } catch (err) {
      setHistoryError(err.message || 'Failed to load vehicle location history.');
    } finally {
      setHistoryLoading(false);
    }
  }, []);

  useEffect(() => {
    loadLatest();
  }, [loadLatest]);

  useEffect(() => {
    if (!pollIntervalMs || pollIntervalMs <= 0) {
      return undefined;
    }
    const timer = setInterval(() => {
      loadLatest({ silent: true });
    }, pollIntervalMs);
    return () => clearInterval(timer);
  }, [pollIntervalMs, loadLatest]);

  useEffect(() => {
    loadHistory(selectedVehicleId, historyPage);
  }, [selectedVehicleId, historyPage, loadHistory]);

  const selectedVehicle = useMemo(
    () => vehicles.find((v) => v.vehicleId === selectedVehicleId) || null,
    [vehicles, selectedVehicleId]
  );

  const mapMarkers = useMemo(
    () =>
      vehicles
        .filter((v) => v.hasLocation && v.latitude !== null && v.longitude !== null)
        .map((v) => ({
          id: v.vehicleId,
          lat: v.latitude,
          lng: v.longitude,
          selected: v.vehicleId === selectedVehicleId,
          color: STATUS_COLORS[v.trackingStatus] || '#58a6ff',
          tooltipText: `${v.registrationNumber} — ${STATUS_LABELS[v.trackingStatus] || v.trackingStatus}`,
          popupText: `<strong>${v.registrationNumber}</strong><br/>Status: ${
            STATUS_LABELS[v.trackingStatus] || v.trackingStatus
          }<br/>Speed: ${v.speedKph} km/h<br/>Updated: ${formatUtcToLocal(
            v.lastUpdatedAt
          )}<br/><em>Source: Simulated GPS (MVP)</em>`,
        })),
    [vehicles, selectedVehicleId]
  );

  async function handleSimulatePing(event) {
    event.preventDefault();
    if (!selectedVehicleId) {
      return;
    }
    setPingError('');
    setPingSubmitting(true);
    try {
      await ingestSimulatedLocation({
        vehicleId: selectedVehicleId,
        latitude: Number(pingLat),
        longitude: Number(pingLng),
        speedKph: Number(pingSpeed),
      });
      setHistoryPage(0);
      await Promise.all([
        loadLatest({ silent: true }),
        loadHistory(selectedVehicleId, 0),
      ]);
    } catch (err) {
      setPingError(err.message || 'Failed to record simulated GPS ping.');
    } finally {
      setPingSubmitting(false);
    }
  }

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Simulated Telemetry (MVP)"
        title="Vehicle Tracking"
        subtitle="Displays simulated coordinates and stale-location freshness. Not connected to physical GPS hardware."
        actions={
          <>
            <label className="inline-control" htmlFor="poll-select">
              <span>Polling:</span>
              <select
                id="poll-select"
                value={String(pollIntervalMs)}
                onChange={(e) => setPollIntervalMs(Number(e.target.value))}
              >
                <option value="5000">Every 5s</option>
                <option value="10000">Every 10s</option>
                <option value="30000">Every 30s</option>
                <option value="0">Paused</option>
              </select>
            </label>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => {
                loadLatest();
                if (selectedVehicleId) {
                  loadHistory(selectedVehicleId, historyPage);
                }
              }}
            >
              <NavIcon name="refresh" size={15} />
              <span>Refresh Now</span>
            </button>
          </>
        }
      />

      {loading && <LoadingState message="Loading latest vehicle positions..." />}
      {!loading && error && (
        <ErrorState title="Unable to load tracking data" message={error} onRetry={() => loadLatest()} />
      )}
      {!loading && !error && vehicles.length === 0 && (
        <div className="card">
          <EmptyState
            title="No active vehicles available for tracking"
            description="Create an active vehicle first, then send or simulate GPS updates."
          />
        </div>
      )}

      {!loading && !error && vehicles.length > 0 && (
        <>
          <div className="tracking-grid">
            <div className="card tracking-map-card">
              <div className="section-header-inline">
                <h2>Fleet Position Map</h2>
                <span className="sim-tag">Simulated GPS Positions</span>
              </div>
              {mapMarkers.length === 0 ? (
                <EmptyState
                  title="No simulated GPS coordinates reported yet"
                  description="Select a vehicle on the right and send a simulated GPS ping below to plot markers on the map."
                />
              ) : (
                <LeafletMap
                  height="460px"
                  markers={mapMarkers}
                  onMarkerClick={(vid) => {
                    setSelectedVehicleId(vid);
                    setHistoryPage(0);
                  }}
                />
              )}
            </div>

            <div className="card">
              <div className="section-header-inline">
                <h2>Active Units</h2>
                <span className="muted tabular-nums">{vehicles.length} vehicles</span>
              </div>
              <div className="vehicle-selector-list">
                {vehicles.map((v) => {
                  const isSelected = v.vehicleId === selectedVehicleId;
                  return (
                    <button
                      key={v.vehicleId}
                      type="button"
                      className={`vehicle-selector-item ${
                        isSelected ? 'vehicle-selector-item-active' : ''
                      }`}
                      onClick={() => {
                        setSelectedVehicleId(v.vehicleId);
                        setHistoryPage(0);
                      }}
                    >
                      <div className="vehicle-selector-meta">
                        <strong className="mono-reg">{v.registrationNumber}</strong>
                        <div className="muted tabular-nums">
                          {v.hasLocation
                            ? `Updated ${formatUtcToLocal(v.lastUpdatedAt)}`
                            : 'No simulated GPS data yet'}
                        </div>
                        {v.hasLocation && (
                          <div className="selector-speed tabular-nums">
                            {v.speedKph} km/h
                          </div>
                        )}
                      </div>
                      <StatusBadge
                        status={v.trackingStatus}
                        label={STATUS_LABELS[v.trackingStatus] || v.trackingStatus}
                      />
                    </button>
                  );
                })}
              </div>
            </div>
          </div>

          {selectedVehicle && (
            <div className="card">
              <div className="section-header-inline">
                <h2>
                  Telemetry Detail:{' '}
                  <span className="mono-code">{selectedVehicle.registrationNumber}</span>
                </h2>
                <StatusBadge
                  status={selectedVehicle.trackingStatus}
                  label={
                    STATUS_LABELS[selectedVehicle.trackingStatus] || selectedVehicle.trackingStatus
                  }
                />
              </div>

              <dl className="status-grid">
                <div>
                  <dt>Speed</dt>
                  <dd className="tabular-nums">
                    {selectedVehicle.hasLocation ? `${selectedVehicle.speedKph} km/h` : '—'}
                  </dd>
                </div>
                <div>
                  <dt>Latitude</dt>
                  <dd className="mono-code">
                    {selectedVehicle.hasLocation ? selectedVehicle.latitude : '—'}
                  </dd>
                </div>
                <div>
                  <dt>Longitude</dt>
                  <dd className="mono-code">
                    {selectedVehicle.hasLocation ? selectedVehicle.longitude : '—'}
                  </dd>
                </div>
                <div>
                  <dt>Last Recorded (Local)</dt>
                  <dd className="tabular-nums">{formatUtcToLocal(selectedVehicle.recordedAt)}</dd>
                </div>
                <div>
                  <dt>Data Source</dt>
                  <dd>{selectedVehicle.source || 'SIMULATED'} (MVP Simulation)</dd>
                </div>
                <div>
                  <dt>Stale Threshold</dt>
                  <dd className="tabular-nums">{selectedVehicle.staleThresholdSeconds}s</dd>
                </div>
              </dl>

              <hr className="section-divider" />

              <h3>Send Simulated GPS Update</h3>
              {pingError && (
                <div className="state-box state-error" role="alert" style={{ marginBottom: '12px' }}>
                  <span>{pingError}</span>
                </div>
              )}
              <form className="filter-bar" onSubmit={handleSimulatePing}>
                <div className="form-field">
                  <label htmlFor="ping-lat">Latitude (-90 to 90)</label>
                  <input
                    id="ping-lat"
                    type="number"
                    step="0.000001"
                    className="mono-code"
                    value={pingLat}
                    onChange={(e) => setPingLat(e.target.value)}
                    disabled={pingSubmitting}
                  />
                </div>
                <div className="form-field">
                  <label htmlFor="ping-lng">Longitude (-180 to 180)</label>
                  <input
                    id="ping-lng"
                    type="number"
                    step="0.000001"
                    className="mono-code"
                    value={pingLng}
                    onChange={(e) => setPingLng(e.target.value)}
                    disabled={pingSubmitting}
                  />
                </div>
                <div className="form-field">
                  <label htmlFor="ping-speed">Speed (km/h)</label>
                  <input
                    id="ping-speed"
                    type="number"
                    step="0.1"
                    min="0"
                    value={pingSpeed}
                    onChange={(e) => setPingSpeed(e.target.value)}
                    disabled={pingSubmitting}
                  />
                </div>
                <div className="filter-actions">
                  <button type="submit" className="btn btn-primary" disabled={pingSubmitting}>
                    {pingSubmitting ? 'Sending...' : 'Record Simulated Ping'}
                  </button>
                </div>
              </form>

              <hr className="section-divider" />

              <div className="section-header-inline">
                <h3>Location History</h3>
                <span className="muted tabular-nums">{historyData.totalElements} pings</span>
              </div>

              {historyLoading && <LoadingState message="Loading location history..." />}
              {!historyLoading && historyError && (
                <ErrorState
                  title="Could not load history"
                  message={historyError}
                  onRetry={() => loadHistory(selectedVehicleId, historyPage)}
                />
              )}
              {!historyLoading && !historyError && historyData.items.length === 0 && (
                <EmptyState
                  title="No location history for this vehicle"
                  description="Record a simulated GPS update above to populate location history."
                />
              )}
              {!historyLoading && !historyError && historyData.items.length > 0 && (
                <>
                  <div className="table-wrap">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Recorded At (Local)</th>
                          <th className="num-col">Latitude</th>
                          <th className="num-col">Longitude</th>
                          <th className="num-col">Speed (km/h)</th>
                          <th>Source</th>
                        </tr>
                      </thead>
                      <tbody>
                        {historyData.items.map((item) => (
                          <tr key={item.id}>
                            <td className="tabular-nums">{formatUtcToLocal(item.recordedAt)}</td>
                            <td className="num-col mono-code">{item.latitude}</td>
                            <td className="num-col mono-code">{item.longitude}</td>
                            <td className="num-col tabular-nums">{item.speedKph}</td>
                            <td>
                              <StatusBadge status="NEUTRAL" label={item.source} showDot={false} />
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <PaginationBar
                    page={historyPage}
                    pageSize={10}
                    totalElements={historyData.totalElements}
                    onPageChange={setHistoryPage}
                  />
                </>
              )}
            </div>
          )}
        </>
      )}
    </section>
  );
}
