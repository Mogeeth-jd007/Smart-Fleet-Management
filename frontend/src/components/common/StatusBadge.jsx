const STATUS_META = {
  // Vehicle statuses
  AVAILABLE: { label: 'Available', tone: 'success' },
  ON_DELIVERY: { label: 'On Delivery', tone: 'info' },
  UNDER_MAINTENANCE: { label: 'Under Maintenance', tone: 'warning' },
  INACTIVE: { label: 'Inactive', tone: 'neutral' },

  // Delivery statuses
  PENDING: { label: 'Pending', tone: 'warning' },
  ASSIGNED: { label: 'Assigned', tone: 'info' },
  IN_TRANSIT: { label: 'In Transit', tone: 'info' },
  DELIVERED: { label: 'Delivered', tone: 'success' },
  CANCELLED: { label: 'Cancelled', tone: 'danger' },

  // Tracking statuses
  MOVING: { label: 'Moving', tone: 'success' },
  STOPPED: { label: 'Stopped', tone: 'info' },
  NO_RECENT_UPDATE: { label: 'No recent update', tone: 'neutral' },

  // Maintenance due statuses
  NOT_DUE: { label: 'Not due', tone: 'success' },
  DUE_SOON: { label: 'Due soon', tone: 'warning' },
  OVERDUE: { label: 'Overdue', tone: 'danger' },
  NO_SERVICE_RECORD: { label: 'No service record', tone: 'neutral' },

  // Driver & account statuses
  ACTIVE: { label: 'Active', tone: 'success' },
  ELIGIBLE: { label: 'Eligible', tone: 'success' },
  NOT_ELIGIBLE: { label: 'Not Eligible', tone: 'neutral' },
  LICENCE_EXPIRED: { label: 'Licence Expired', tone: 'warning' },
  ADMIN: { label: 'Admin', tone: 'warning' },
  FLEET_MANAGER: { label: 'Fleet Manager', tone: 'info' },
};

/**
 * Renders a semantic status badge with accessible contrast and clear visual indicator dot.
 * Keeps display label formatting decoupled from raw backend status enum values.
 */
export function StatusBadge({ status, label, tone, showDot = true, className = '' }) {
  const meta = STATUS_META[status] || {};
  const resolvedLabel = label || meta.label || status || 'Unknown';
  const resolvedTone = tone || meta.tone || 'neutral';

  return (
    <span className={`status-badge status-badge-${resolvedTone} ${className}`.trim()}>
      {showDot && <span className="status-badge-dot" aria-hidden="true" />}
      <span>{resolvedLabel}</span>
    </span>
  );
}
