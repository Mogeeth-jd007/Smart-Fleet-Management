export function EmptyState({ title = 'No data available', description }) {
  return (
    <div className="state-box state-empty">
      <strong>{title}</strong>
      {description && <p className="state-message">{description}</p>}
    </div>
  );
}
