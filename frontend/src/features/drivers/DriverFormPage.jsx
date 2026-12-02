import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ErrorState } from '../../components/common/ErrorState';
import { LoadingState } from '../../components/common/LoadingState';
import { PageHeader } from '../../components/common/PageHeader';
import { createDriver, getDriver, updateDriver } from '../../services/driverService';
import { isNonEmpty } from '../../utils/validation';

const INITIAL_FORM = {
  fullName: '',
  phone: '',
  licenceNumber: '',
  licenceExpiryDate: '',
};

export function DriverFormPage() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();

  const [form, setForm] = useState(INITIAL_FORM);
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
    async function fetchDriver() {
      setLoading(true);
      setLoadError('');
      try {
        const driver = await getDriver(id);
        if (cancelled) {
          return;
        }
        setForm({
          fullName: driver.fullName || '',
          phone: driver.phone || '',
          licenceNumber: driver.licenceNumber || '',
          licenceExpiryDate: driver.licenceExpiryDate || '',
        });
        setIsActive(Boolean(driver.active));
      } catch (err) {
        if (!cancelled) {
          setLoadError(err.message || 'Failed to load driver details.');
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }
    fetchDriver();
    return () => {
      cancelled = true;
    };
  }, [id, isEdit]);

  function validateForm() {
    const errors = {};
    if (!isNonEmpty(form.fullName)) {
      errors.fullName = 'Full name is required';
    }
    if (!isNonEmpty(form.phone)) {
      errors.phone = 'Phone number is required';
    } else if (!/^[+]?[0-9\s()-]{7,20}$/.test(form.phone.trim())) {
      errors.phone = 'Phone number format is invalid';
    }
    if (!isNonEmpty(form.licenceNumber)) {
      errors.licenceNumber = 'Licence number is required';
    }
    if (!isNonEmpty(form.licenceExpiryDate)) {
      errors.licenceExpiryDate = 'Licence expiry date is required';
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
      fullName: form.fullName.trim(),
      phone: form.phone.trim(),
      licenceNumber: form.licenceNumber.trim(),
      licenceExpiryDate: form.licenceExpiryDate,
    };

    try {
      const saved = isEdit
        ? await updateDriver(id, payload)
        : await createDriver(payload);
      navigate(`/drivers/${saved.id}`, { replace: true });
    } catch (err) {
      setFieldErrors(err.fieldErrors || {});
      setSubmitError(err.message || 'Failed to save driver.');
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return (
      <section className="page-section">
        <LoadingState message="Loading driver..." />
      </section>
    );
  }

  if (loadError) {
    return (
      <section className="page-section">
        <ErrorState title="Could not load driver" message={loadError} />
        <div>
          <Link to="/drivers" className="btn btn-secondary">
            Back to Drivers
          </Link>
        </div>
      </section>
    );
  }

  return (
    <section className="page-section">
      <PageHeader
        eyebrow="Driver Directory"
        title={isEdit ? `Edit Driver ${form.fullName}` : 'Add Driver'}
        subtitle="Enter driver contact details and driving licence validity."
        actions={
          <Link to={isEdit ? `/drivers/${id}` : '/drivers'} className="btn btn-secondary">
            Cancel
          </Link>
        }
      />

      <div className="card form-card">
        <h2>{isEdit ? 'Driver Details' : 'New Driver Details'}</h2>

        {!isActive && (
          <div className="state-box state-error" role="alert" style={{ marginBottom: '12px' }}>
            <span>Inactive drivers cannot be modified.</span>
          </div>
        )}
        {submitError && (
          <div className="state-box state-error" role="alert" style={{ marginBottom: '12px' }}>
            <span>{submitError}</span>
          </div>
        )}

        <form className="form-grid" onSubmit={handleSubmit} noValidate>
          <div className="form-field">
            <label htmlFor="d-name">Full Name *</label>
            <input
              id="d-name"
              type="text"
              value={form.fullName}
              onChange={(e) => setForm((p) => ({ ...p, fullName: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.fullName && <span className="field-error">{fieldErrors.fullName}</span>}
          </div>

          <div className="form-field">
            <label htmlFor="d-phone">Phone Number *</label>
            <input
              id="d-phone"
              type="tel"
              className="tabular-nums"
              placeholder="e.g. +91 9876543210"
              value={form.phone}
              onChange={(e) => setForm((p) => ({ ...p, phone: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.phone && <span className="field-error">{fieldErrors.phone}</span>}
          </div>

          <div className="form-field">
            <label htmlFor="d-licence">Licence Number *</label>
            <input
              id="d-licence"
              type="text"
              className="mono-code"
              value={form.licenceNumber}
              onChange={(e) => setForm((p) => ({ ...p, licenceNumber: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.licenceNumber && (
              <span className="field-error">{fieldErrors.licenceNumber}</span>
            )}
          </div>

          <div className="form-field">
            <label htmlFor="d-expiry">Licence Expiry Date *</label>
            <input
              id="d-expiry"
              type="date"
              value={form.licenceExpiryDate}
              onChange={(e) => setForm((p) => ({ ...p, licenceExpiryDate: e.target.value }))}
              disabled={submitting || !isActive}
            />
            {fieldErrors.licenceExpiryDate && (
              <span className="field-error">{fieldErrors.licenceExpiryDate}</span>
            )}
          </div>

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting || !isActive}>
              {submitting ? 'Saving...' : isEdit ? 'Save Changes' : 'Create Driver'}
            </button>
          </div>
        </form>
      </div>
    </section>
  );
}
