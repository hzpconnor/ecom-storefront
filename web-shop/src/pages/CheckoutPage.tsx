import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ApiError, api, formatMoney } from '../api/client';
import type { CheckoutView, OrderDetail } from '../api/types';

export function CheckoutPage() {
  const navigate = useNavigate();
  const [checkout, setCheckout] = useState<CheckoutView | null>(null);
  const [addressId, setAddressId] = useState('');
  const [couponCode, setCouponCode] = useState('');
  const [remark, setRemark] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const load = useCallback((code: string) => {
    const query = code ? `?couponCode=${encodeURIComponent(code)}` : '';
    api
      .get<CheckoutView>(`/checkout${query}`)
      .then((value) => {
        setCheckout(value);
        setAddressId((current) => current || value.defaultAddressId || value.addresses[0]?.id || '');
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, []);

  useEffect(() => {
    load('');
  }, [load]);

  async function placeOrder() {
    if (!addressId) {
      setError('Please choose an address.');
      return;
    }
    setSubmitting(true);
    try {
      const order = await api.post<OrderDetail>('/orders', {
        addressId,
        couponCode: couponCode || null,
        remark: remark || null
      }, { 'Idempotency-Key': crypto.randomUUID() });
      navigate(`/orders/${order.orderId}`);
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 401) {
        navigate('/login');
        return;
      }
      setError((cause as Error).message);
    } finally {
      setSubmitting(false);
    }
  }

  if (!checkout) {
    return error ? <p className="notice error">{error}</p> : <p className="muted">Loading...</p>;
  }

  return (
    <section>
      <h1>Checkout</h1>
      {checkout.cart.items.length === 0 ? <p className="muted">Your cart is empty.</p> : null}
      <h2>Address</h2>
      {checkout.addresses.length === 0 ? (
        <p className="notice">
          No address yet. <Link to="/account/addresses">Add an address</Link> first.
        </p>
      ) : (
        <select value={addressId} onChange={(event) => setAddressId(event.target.value)}>
          {checkout.addresses.map((address) => (
            <option key={address.id} value={address.id}>
              {address.recipientName} - {address.province} {address.city} {address.district} {address.detail}
              {address.isDefault ? ' (default)' : ''}
            </option>
          ))}
        </select>
      )}
      <h2>Coupon</h2>
      <select
        value={couponCode}
        onChange={(event) => {
          setCouponCode(event.target.value);
          load(event.target.value);
        }}
      >
        <option value="">No coupon</option>
        {checkout.coupons.map((coupon) => (
          <option key={coupon.id} value={coupon.code}>
            {coupon.code} - {coupon.name}
          </option>
        ))}
      </select>
      <h2>Remark</h2>
      <textarea
        maxLength={200}
        value={remark}
        onChange={(event) => setRemark(event.target.value)}
        placeholder="optional"
      />
      <div className="totals">
        <div>
          <span>Subtotal</span>
          <strong>{formatMoney(checkout.cart.subtotalCents, checkout.cart.currency)}</strong>
        </div>
        <div>
          <span>Discount</span>
          <strong>-{formatMoney(checkout.cart.discountTotalCents, checkout.cart.currency)}</strong>
        </div>
        <div className="grand">
          <span>Payable</span>
          <strong>{formatMoney(checkout.cart.payableCents, checkout.cart.currency)}</strong>
        </div>
      </div>
      {error ? <p className="notice error">{error}</p> : null}
      <div className="actions">
        <button
          type="button"
          className="primary"
          disabled={submitting || checkout.cart.items.length === 0 || !addressId}
          onClick={() => void placeOrder()}
        >
          {submitting ? 'Placing order...' : 'Place order'}
        </button>
      </div>
    </section>
  );
}
