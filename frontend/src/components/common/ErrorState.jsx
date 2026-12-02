export function ErrorState({ title = 'Something went wrong', message, onRetry }) {
  return (
    <div className="state-box state-error" role="alert">
      <div>
        <strong>{title}</strong>
        {message && <p className="state-message">{message}</p>}
      </div>
      {onRetry && (
        <button type="button" className="btn btn-secondary btn-sm" onClick={onRetry}>
          Retry
        </button>
      )}
    </div>
  );
}
