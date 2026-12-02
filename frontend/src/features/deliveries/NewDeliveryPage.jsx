import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { PageHeader } from '../../components/common/PageHeader';
import { createDelivery } from '../../services/deliveryService';
import { isNonEmpty, isNonNegativeNumber } from '../../utils/validation';

const INITIAL_FORM = {
  pickupLabel: '',
  pickupAddress: '',
  destinationLabel: '',
  destinationAddress: '',
  packageDescription: '',
  weightKg: '',
  scheduledAtLocal: '',
};

export function NewDeliveryPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState(INITIAL_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  function validateForm() {
    const errors = {};
    if (!isNonEmpty(form.pickupLabel)) {
      errors['pickup.label'] = 'Pickup label is required';
    }
    if (!isNonEmpty(form.pickupAddress)) {
      errors['pickup.address'] = 'Pickup address is required';
    }
    if (!isNonEmpty(form.destinationLabel)) {
      errors['destination.label'] = 'Destination label is required';
    }
    if (!isNonEmpty(form.destinationAddress)) {
      errors['destination.address'] = 'Destination address is required';
    }
    if (!isNonEmpty(form.packageDescription)) {
      errors.packageDescription = 'Package description is required';
    }
    if (!isNonNegativeNumber(form.weightKg)) {
      errors.weightKg = 'Weight must be zero or greater';
    }
    if (!isNonEmpty(form.scheduledAtLocal)) {
      errors.scheduledAt = 'Scheduled date/time is required';
    } else if (Number.isNaN(new Date(form.scheduledAtLocal).getTime())) {
      errors.scheduledAt = 'Scheduled date/time is invalid';
    }
    return errors;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitError('');
    const errors = validateForm();
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      const created = await createDelivery({
        pickup: {
          label: form.pickupLabel.trim(),
          address: form.pickupAddress.trim(),
        },
        destination: {
          label: form.destinationLabel.trim(),
          address: form.destinationAddress.trim(),
        },
        packageDescription: form.packageDescription.trim(),
        weightKg: Number(form.weightKg),
        scheduledAt: new Date(form.scheduledAtLocal).toISOString(),
      });
      navigate(`/deliveries/${created.id}`, { replace: true });
    } catch (err) {
      setFieldErrors(err.fieldErrors || {});
      setSubmitError(err.message || 'Failed to create delivery.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Delivery Operations"
        title="New Delivery"
        subtitle="Delivery reference number is generated automatically by the backend."
        actions={
          <Link to="/deliveries" className="btn btn-secondary">
            Cancel
          </Link>
        }
      />

      <div className="card form-card">
        <h2>Shipment Order Details</h2>

        {submitError && (
          <div className="state-box state-error" role="alert" style={{ marginBottom: '12px' }}>
            <span>{submitError}</span>
          </div>
        )}

        <form className="form-stack" onSubmit={handleSubmit} noValidate>
          <div className="form-subsection">
            <h3>Pickup &amp; Destination</h3>
            <div className="form-grid">
              <div className="form-field">
                <label htmlFor="pickup-label">Pickup Label *</label>
                <input
                  id="pickup-label"
                  type="text"
                  placeholder="e.g. Central Warehouse"
                  value={form.pickupLabel}
                  onChange={(e) => setForm((p) => ({ ...p, pickupLabel: e.target.value }))}
                  disabled={submitting}
                />
                {fieldErrors['pickup.label'] && (
                  <span className="field-error">{fieldErrors['pickup.label']}</span>
                )}
              </div>

              <div className="form-field">
                <label htmlFor="pickup-address">Pickup Address *</label>
                <input
                  id="pickup-address"
                  type="text"
                  value={form.pickupAddress}
                  onChange={(e) => setForm((p) => ({ ...p, pickupAddress: e.target.value }))}
                  disabled={submitting}
                />
                {fieldErrors['pickup.address'] && (
                  <span className="field-error">{fieldErrors['pickup.address']}</span>
                )}
              </div>

              <div className="form-field">
                <label htmlFor="dest-label">Destination Label *</label>
                <input
                  id="dest-label"
                  type="text"
                  placeholder="e.g. Customer Hub"
                  value={form.destinationLabel}
                  onChange={(e) => setForm((p) => ({ ...p, destinationLabel: e.target.value }))}
                  disabled={submitting}
                />
                {fieldErrors['destination.label'] && (
                  <span className="field-error">{fieldErrors['destination.label']}</span>
                )}
              </div>

              <div className="form-field">
                <label htmlFor="dest-address">Destination Address *</label>
                <input
                  id="dest-address"
                  type="text"
                  value={form.destinationAddress}
                  onChange={(e) => setForm((p) => ({ ...p, destinationAddress: e.target.value }))}
                  disabled={submitting}
                />
                {fieldErrors['destination.address'] && (
                  <span className="field-error">{fieldErrors['destination.address']}</span>
                )}
              </div>
            </div>
          </div>

          <hr className="section-divider" />

          <div className="form-subsection">
            <h3>Cargo &amp; Schedule</h3>
            <div className="form-grid">
              <div className="form-field">
                <label htmlFor="del-weight">Package Weight (kg) *</label>
                <input
                  id="del-weight"
                  type="number"
                  step="0.01"
                  min="0"
                  value={form.weightKg}
                  onChange={(e) => setForm((p) => ({ ...p, weightKg: e.target.value }))}
                  disabled={submitting}
                />
                {fieldErrors.weightKg && <span className="field-error">{fieldErrors.weightKg}</span>}
              </div>

              <div className="form-field">
                <label htmlFor="del-scheduled">Scheduled Date &amp; Time *</label>
                <input
                  id="del-scheduled"
                  type="datetime-local"
                  value={form.scheduledAtLocal}
                  onChange={(e) => setForm((p) => ({ ...p, scheduledAtLocal: e.target.value }))}
                  disabled={submitting}
                />
                {fieldErrors.scheduledAt && (
                  <span className="field-error">{fieldErrors.scheduledAt}</span>
                )}
              </div>

              <div className="form-field status-full">
                <label htmlFor="del-desc">Package Description *</label>
                <input
                  id="del-desc"
                  type="text"
                  value={form.packageDescription}
                  onChange={(e) => setForm((p) => ({ ...p, packageDescription: e.target.value }))}
                  disabled={submitting}
                />
                {fieldErrors.packageDescription && (
                  <span className="field-error">{fieldErrors.packageDescription}</span>
                )}
              </div>

              <div className="form-actions">
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Creating...' : 'Create Delivery'}
                </button>
              </div>
            </div>
          </div>
        </form>
      </div>
    </section>
  );
}
