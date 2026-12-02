import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { PageHeader } from '../../components/common/PageHeader';
import { createVehicle, getVehicle, updateVehicle } from '../../services/vehicleService';
import { isNonEmpty, isNonNegativeNumber, isPositiveNumber } from '../../utils/validation';

const INITIAL_FORM = {
  registrationNumber: '',
  vehicleType: 'TRUCK',
  make: '',
  model: '',
  capacityKg: '',
  currentOdometerKm: '0',
  status: 'AVAILABLE',
};

const VEHICLE_TYPE_SUGGESTIONS = ['TRUCK', 'VAN', 'PICKUP', 'TEMPO', 'OTHER'];

export function VehicleFormPage() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();

  const [form, setForm] = useState(INITIAL_FORM);
  const [originalStatus, setOriginalStatus] = useState('AVAILABLE');
  const [isActive, setIsActive] = useState(true);
  const [loading, setLoading] = useState(isEdit);
  const [loadError, setLoadError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!isEdit) {
      return;
    }
    let cancelled = false;
    async function fetchVehicle() {
      setLoading(true);
      setLoadError('');
      try {
        const vehicle = await getVehicle(id);
        if (cancelled) {
          return;
        }
        setForm({
          registrationNumber: vehicle.registrationNumber || '',
          vehicleType: vehicle.vehicleType || '',
          make: vehicle.make || '',
          model: vehicle.model || '',
          capacityKg: String(vehicle.capacityKg ?? ''),
          currentOdometerKm: String(vehicle.currentOdometerKm ?? '0'),
          status: vehicle.status || 'AVAILABLE',
        });
        setOriginalStatus(vehicle.status);
        setIsActive(Boolean(vehicle.active));
      } catch (err) {
        if (!cancelled) {
          setLoadError(err.message || 'Failed to load vehicle details.');
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }
    fetchVehicle();
    return () => {
      cancelled = true;
    };
  }, [id, isEdit]);

  function validateForm() {
    const errors = {};
    if (!isNonEmpty(form.registrationNumber)) {
      errors.registrationNumber = 'Registration number is required';
    }
    if (!isNonEmpty(form.vehicleType)) {
      errors.vehicleType = 'Vehicle type is required';
    }
    if (!isNonEmpty(form.make)) {
      errors.make = 'Make is required';
    }
    if (!isNonEmpty(form.model)) {
      errors.model = 'Model is required';
    }
    if (!isPositiveNumber(form.capacityKg)) {
      errors.capacityKg = 'Capacity must be greater than zero';
    }
    if (!isNonNegativeNumber(form.currentOdometerKm)) {
      errors.currentOdometerKm = 'Odometer must be zero or greater';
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
    const payload = {
      registrationNumber: form.registrationNumber.trim(),
      vehicleType: form.vehicleType.trim(),
      make: form.make.trim(),
      model: form.model.trim(),
      capacityKg: Number(form.capacityKg),
      currentOdometerKm: Number(form.currentOdometerKm),
      status: form.status,
    };

    try {
      const saved = isEdit
        ? await updateVehicle(id, payload)
        : await createVehicle(payload);
      navigate(`/vehicles/${saved.id}`, { replace: true });
    } catch (err) {
      setFieldErrors(err.fieldErrors || {});
      setSubmitError(err.message || 'Failed to save vehicle.');
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return (
      <section className="page-section">
        <LoadingState message="Loading vehicle..." />
      </section>
    );
  }

  if (loadError) {
    return (
      <section className="page-section">
        <ErrorState title="Could not load vehicle" message={loadError} />
        <div>
          <Link to="/vehicles" className="btn btn-secondary">
            Back to Vehicles
          </Link>
        </div>
      </section>
    );
  }

  const statusLocked = !isActive || originalStatus === 'ON_DELIVERY';

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Fleet Register"
        title={isEdit ? `Edit Vehicle ${form.registrationNumber}` : 'Add Vehicle'}
        subtitle="Enter vehicle registration, specifications, payload capacity, and current odometer reading."
        actions={
          <Link to={isEdit ? `/vehicles/${id}` : '/vehicles'} className="btn btn-secondary">
            Cancel
          </Link>
        }
      />

      <div className="card form-card">
        <h2>{isEdit ? 'Vehicle Specifications' : 'New Vehicle Details'}</h2>

        {!isActive && (
          <div className="state-box state-error" role="alert" style={{ marginBottom: '12px' }}>
            <span>Inactive vehicles cannot be modified.</span>
          </div>
        )}
        {submitError && (
          <div className="state-box state-error" role="alert" style={{ marginBottom: '12px' }}>
            <span>{submitError}</span>
          </div>
        )}

        <form className="form-grid" onSubmit={handleSubmit} noValidate>
          <div className="form-field">
            <label htmlFor="v-reg">Registration Number *</label>
            <input
              id="v-reg"
              type="text"
              className="mono-code"
              placeholder="e.g. TN09AB1234"
              value={form.registrationNumber}
              onChange={(e) => setForm((p) => ({ ...p, registrationNumber: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.registrationNumber && (
              <span className="field-error">{fieldErrors.registrationNumber}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="v-type">Vehicle Type *</label>
            <input
              id="v-type"
              type="text"
              list="vehicle-type-suggestions"
              value={form.vehicleType}
              onChange={(e) => setForm((p) => ({ ...p, vehicleType: e.target.value }))}
              disabled={submitting || !isActive}
            />
            <datalist id="vehicle-type-suggestions">
              {VEHICLE_TYPE_SUGGESTIONS.map((type) => (
                <option key={type} value={type} />
              ))}
            </datalist>
            {fieldErrors.vehicleType && (
              <span className="field-error">{fieldErrors.vehicleType}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="v-make">Make *</label>
            <input
              id="v-make"
              type="text"
              placeholder="e.g. Tata"
              value={form.make}
              onChange={(e) => setForm((p) => ({ ...p, make: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.make && <span className="field-error">{fieldErrors.make}</span>}
          </div>

          <div className="form-field">
            <label htmlFor="v-model">Model *</label>
            <input
              id="v-model"
              type="text"
              placeholder="e.g. Ace Gold"
              value={form.model}
              onChange={(e) => setForm((p) => ({ ...p, model: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.model && <span className="field-error">{fieldErrors.model}</span>}
          </div>

          <div className="form-field">
            <label htmlFor="v-capacity">Capacity (kg) *</label>
            <input
              id="v-capacity"
              type="number"
              step="0.01"
              min="0.01"
              value={form.capacityKg}
              onChange={(e) => setForm((p) => ({ ...p, capacityKg: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.capacityKg && (
              <span className="field-error">{fieldErrors.capacityKg}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="v-odometer">Current Odometer (km) *</label>
            <input
              id="v-odometer"
              type="number"
              step="0.01"
              min="0"
              value={form.currentOdometerKm}
              onChange={(e) => setForm((p) => ({ ...p, currentOdometerKm: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.currentOdometerKm && (
              <span className="field-error">{fieldErrors.currentOdometerKm}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="v-status">Operational Status</label>
            <select
              id="v-status"
              value={form.status}
              onChange={(e) => setForm((p) => ({ ...p, status: e.target.value }))}
              disabled={submitting || statusLocked}
            >
              {originalStatus === 'ON_DELIVERY' && (
                <option value="ON_DELIVERY">ON_DELIVERY (managed by active delivery)</option>
              )}
              {originalStatus === 'INACTIVE' && (
                <option value="INACTIVE">INACTIVE</option>
              )}
              <option value="AVAILABLE">AVAILABLE</option>
              <option value="UNDER_MAINTENANCE">UNDER_MAINTENANCE</option>
            </select>
            {fieldErrors.status && <span className="field-error">{fieldErrors.status}</span>}
          </div>

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting || !isActive}>
              {submitting ? 'Saving...' : isEdit ? 'Save Changes' : 'Create Vehicle'}
            </button>
          </div>
        </form>
      </div>
    </section>
  );
}
