import { useCallback, useEffect, useMemo, useState } from 'react';
import { EmptyState } from '../../components/common/EmptyState';
import { ErrorState } from '../../components/common/ErrorState';
import { LeafletMap } from '../../components/common/LeafletMap';
import { LoadingState } from '../../components/common/LoadingState';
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
  MOVING: '#16a34a',
  STOPPED: '#2563eb',
  NO_RECENT_UPDATE: '#94a3b8',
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
          color: STATUS_COLORS[v.trackingStatus] || '#2563eb',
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

  const totalHistoryPages = Math.max(1, Math.ceil(historyData.totalElements / 10));

  return (
    <section className="page-section">
      <div className="page-header">
        <div>
          <h1>Vehicle Tracking (Simulated GPS MVP)</h1>
          <p className="muted">
            Displays simulated coordinates and update freshness. Not connected to physical GPS hardware.
          </p>
        </div>
        <div className="row-actions">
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
            Refresh Now
          </button>
        </div>
      </div>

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
            <div className="card">
              <h2>Fleet Map (Simulated Positions)</h2>
              {mapMarkers.length === 0 ? (
                <EmptyState
                  title="No GPS coordinates reported yet"
                  description="Select a vehicle and send a simulated GPS ping below to view markers on the map."
                />
              ) : (
                <LeafletMap
                  markers={mapMarkers}
                  onMarkerClick={(vid) => {
                    setSelectedVehicleId(vid);
                    setHistoryPage(0);
                  }}
                />
              )}
            </div>

            <div className="card">
              <h2>Active Vehicles ({vehicles.length})</h2>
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
                      <div>
                        <strong>{v.registrationNumber}</strong>
                        <div className="muted">
                          {v.hasLocation
                            ? `Updated ${formatUtcToLocal(v.lastUpdatedAt)}`
                            : 'No GPS data yet'}
                        </div>
                      </div>
                      <span className={`pill tracking-pill-${v.trackingStatus.toLowerCase()}`}>
                        {STATUS_LABELS[v.trackingStatus] || v.trackingStatus}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>

          {selectedVehicle && (
            <div className="card">
              <h2>Selected Vehicle: {selectedVehicle.registrationNumber}</h2>
              <dl className="status-grid">
                <div>
                  <dt>Tracking Status</dt>
                  <dd>{STATUS_LABELS[selectedVehicle.trackingStatus] || selectedVehicle.trackingStatus}</dd>
                </div>
                <div>
                  <dt>Latitude</dt>
                  <dd>{selectedVehicle.hasLocation ? selectedVehicle.latitude : '—'}</dd>
                </div>
                <div>
                  <dt>Longitude</dt>
                  <dd>{selectedVehicle.hasLocation ? selectedVehicle.longitude : '—'}</dd>
                </div>
                <div>
                  <dt>Speed (km/h)</dt>
                  <dd>{selectedVehicle.hasLocation ? selectedVehicle.speedKph : '—'}</dd>
                </div>
                <div>
                  <dt>Last Recorded (Local)</dt>
                  <dd>{formatUtcToLocal(selectedVehicle.recordedAt)}</dd>
                </div>
                <div>
                  <dt>Source / Timeout</dt>
                  <dd>
                    {selectedVehicle.source} (stale after {selectedVehicle.staleThresholdSeconds}s)
                  </dd>
                </div>
              </dl>

              <hr className="section-divider" />

              <h3>Send Simulated GPS Update</h3>
              {pingError && (
                <div className="state-box state-error" role="alert">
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

              <h3>Recent Location History ({historyData.totalElements})</h3>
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
                          <th>Latitude</th>
                          <th>Longitude</th>
                          <th>Speed (km/h)</th>
                          <th>Source</th>
                        </tr>
                      </thead>
                      <tbody>
                        {historyData.items.map((item) => (
                          <tr key={item.id}>
                            <td>{formatUtcToLocal(item.recordedAt)}</td>
                            <td>{item.latitude}</td>
                            <td>{item.longitude}</td>
                            <td>{item.speedKph}</td>
                            <td>{item.source}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <div className="pagination-bar">
                    <span className="muted">
                      Page {historyPage + 1} of {totalHistoryPages}
                    </span>
                    <div className="row-actions">
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        disabled={historyPage === 0}
                        onClick={() => setHistoryPage((p) => Math.max(0, p - 1))}
                      >
                        Previous
                      </button>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        disabled={historyPage + 1 >= totalHistoryPages}
                        onClick={() => setHistoryPage((p) => p + 1)}
                      >
                        Next
                      </button>
                    </div>
                  </div>
                </>
              )}
            </div>
          )}
        </>
      )}
    </section>
  );
}
