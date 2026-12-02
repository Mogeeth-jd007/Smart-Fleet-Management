/**
 * Standardized page header with optional eyebrow tag, subtitle, and right-aligned actions.
 */
export function PageHeader({ eyebrow, title, subtitle, actions }) {
  return (
    <div className="page-header">
      <div>
        {eyebrow && <div className="page-eyebrow">{eyebrow}</div>}
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      {actions && <div className="row-actions">{actions}</div>}
    </div>
  );
}
