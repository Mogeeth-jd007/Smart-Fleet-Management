export function EmptyState({ title = 'No data available', description, action }) {
  return (
    <div className="state-box state-empty">
      <strong>{title}</strong>
      {description && <p className="state-message">{description}</p>}
      {action && <div style={{ marginTop: '8px' }}>{action}</div>}
    </div>
  );
}
