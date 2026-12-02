import { useEffect, useRef } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';

const DEFAULT_CENTER = [13.0827, 80.2707];
const DEFAULT_ZOOM = 11;

export function LeafletMap({
  markers = [],
  polyline = [],
  onMarkerClick,
  height = '420px',
}) {
  const containerRef = useRef(null);
  const mapRef = useRef(null);
  const layerGroupRef = useRef(null);
  const onMarkerClickRef = useRef(onMarkerClick);

  useEffect(() => {
    onMarkerClickRef.current = onMarkerClick;
  }, [onMarkerClick]);

  useEffect(() => {
    if (!containerRef.current || mapRef.current) {
      return undefined;
    }

    const map = L.map(containerRef.current).setView(DEFAULT_CENTER, DEFAULT_ZOOM);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors',
      maxZoom: 19,
    }).addTo(map);

    const layerGroup = L.layerGroup().addTo(map);
    mapRef.current = map;
    layerGroupRef.current = layerGroup;

    return () => {
      map.remove();
      mapRef.current = null;
      layerGroupRef.current = null;
    };
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    const layerGroup = layerGroupRef.current;
    if (!map || !layerGroup) {
      return;
    }

    layerGroup.clearLayers();
    const boundsPoints = [];

    if (polyline.length >= 2) {
      const line = L.polyline(polyline, {
        color: '#f59e0b',
        weight: 3,
        opacity: 0.9,
        dashArray: '6 4',
      }).addTo(layerGroup);
      polyline.forEach((pt) => boundsPoints.push(pt));
      line.bringToBack();
    }

    markers.forEach((marker) => {
      const latLng = [Number(marker.lat), Number(marker.lng)];
      if (Number.isNaN(latLng[0]) || Number.isNaN(latLng[1])) {
        return;
      }
      boundsPoints.push(latLng);

      const circle = L.circleMarker(latLng, {
        radius: marker.selected ? 10 : 8,
        color: marker.selected ? '#f59e0b' : '#0d1117',
        weight: marker.selected ? 3 : 2,
        fillColor: marker.color || '#58a6ff',
        fillOpacity: 0.92,
      }).addTo(layerGroup);

      if (marker.popupText) {
        circle.bindPopup(marker.popupText);
      }
      if (marker.tooltipText) {
        circle.bindTooltip(marker.tooltipText, { direction: 'top' });
      }
      if (onMarkerClickRef.current) {
        circle.on('click', () => onMarkerClickRef.current(marker.id));
      }
    });

    if (boundsPoints.length === 1) {
      map.setView(boundsPoints[0], 13);
    } else if (boundsPoints.length > 1) {
      map.fitBounds(L.latLngBounds(boundsPoints), { padding: [36, 36], maxZoom: 14 });
    }
  }, [markers, polyline]);

  return (
    <div
      ref={containerRef}
      style={{
        height,
        width: '100%',
        borderRadius: '6px',
        overflow: 'hidden',
        border: '1px solid var(--border-default)',
      }}
      aria-label="Fleet location map"
    />
  );
}
