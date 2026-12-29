import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { api, formatDate, formatMoney } from '../api/client';
import type { PaymentView } from '../api/types';

/**
 * Simulated cashier: the customer drives the outcome of a pending payment.
 */
export function CashierPage() {
  const { paymentId } = useParams();
  const navigate = useNavigate();
  const [payment, setPayment] = useState<PaymentView | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    if (!paymentId) {
      return;
    }
    api
      .get<PaymentView>(`/payments/${paymentId}`)
      .then((value) => {
        setPayment(value);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, [paymentId]);

  useEffect(() => {
    load();
  }, [load]);

  async function simulate(outcome: 'SUCCESS' | 'FAILURE' | 'EXPIRE') {
    try {
      const updated = await api.post<PaymentView>(`/payments/${paymentId}/simulate`, { outcome });
      setPayment(updated);
      setError(null);
      if (updated.status !== 'PENDING') {
        navigate(`/orders/${updated.orderId}`);
      }
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  if (error && !payment) {
    return <p className="notice error">{error}</p>;
  }
  if (!payment) {
    return <p className="muted">Loading...</p>;
  }

  return (
    <section className="cashier">
      <h1>Simulated cashier</h1>
      <p className="muted">Attempt {payment.attemptNo}</p>
      <p className="price">{formatMoney(payment.amountCents, payment.currency)}</p>
      <p>
        Status <strong>{payment.status}</strong>
      </p>
      <p className="muted">Expires {formatDate(payment.expiresAt)}</p>
      {error ? <p className="notice error">{error}</p> : null}
      <div className="actions">
        <button
          type="button"
          className="primary"
          disabled={payment.status !== 'PENDING'}
          onClick={() => void simulate('SUCCESS')}
        >
          Pay
        </button>
        <button type="button" disabled={payment.status !== 'PENDING'} onClick={() => void simulate('FAILURE')}>
          Fail
        </button>
        <button type="button" disabled={payment.status !== 'PENDING'} onClick={() => void simulate('EXPIRE')}>
          Expire
        </button>
      </div>
      <p className="muted">
        <a href={`/orders/${payment.orderId}`}>Back to the order</a>
      </p>
    </section>
  );
}
