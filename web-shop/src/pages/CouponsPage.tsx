import { useCallback, useEffect, useState } from 'react';
import { api, formatDate, formatMoney } from '../api/client';
import type { UserCoupon } from '../api/types';

const STATUSES = ['', 'AVAILABLE', 'RESERVED', 'REDEEMED', 'RELEASED', 'EXPIRED'];

export function CouponsPage() {
  const [coupons, setCoupons] = useState<UserCoupon[]>([]);
  const [status, setStatus] = useState('');
  const [code, setCode] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    const query = status ? `?status=${status}` : '';
    api
      .get<UserCoupon[]>(`/account/coupons${query}`)
      .then((value) => {
        setCoupons(value);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, [status]);

  useEffect(() => {
    load();
  }, [load]);

  async function claim() {
    try {
      const coupon = await api.post<UserCoupon>('/coupons/claim', { code });
      setMessage(`Coupon ${coupon.code} claimed.`);
      setCode('');
      setError(null);
      load();
    } catch (cause) {
      setMessage(null);
      setError((cause as Error).message);
    }
  }

  return (
    <section>
      <h1>Coupons</h1>
      <div className="filters">
        <label>
          Status
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            {STATUSES.map((value) => (
              <option key={value || 'all'} value={value}>
                {value || 'All'}
              </option>
            ))}
          </select>
        </label>
        <form
          className="search"
          onSubmit={(event) => {
            event.preventDefault();
            if (code.trim()) {
              void claim();
            }
          }}
        >
          <label>
            Claim a coupon
            <input value={code} maxLength={32} onChange={(event) => setCode(event.target.value)} placeholder="WELCOME50" />
          </label>
          <button type="submit">Claim</button>
        </form>
      </div>
      {message ? <p className="notice">{message}</p> : null}
      {error ? <p className="notice error">{error}</p> : null}
      <table className="table">
        <thead>
          <tr>
            <th>Code</th>
            <th>Name</th>
            <th>Discount</th>
            <th>Status</th>
            <th>Expires</th>
          </tr>
        </thead>
        <tbody>
          {coupons.map((coupon) => (
            <tr key={coupon.id}>
              <td>{coupon.code}</td>
              <td>{coupon.name}</td>
              <td>
                {coupon.discountCents !== undefined && coupon.discountCents !== null
                  ? formatMoney(coupon.discountCents)
                  : coupon.discountPercent !== undefined && coupon.discountPercent !== null
                    ? `${coupon.discountPercent}%`
                    : '-'}
                {coupon.thresholdCents ? <div className="muted">from {formatMoney(coupon.thresholdCents)}</div> : null}
              </td>
              <td>{coupon.status}</td>
              <td>{formatDate(coupon.expiresAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {coupons.length === 0 ? <p className="muted">No coupons.</p> : null}
    </section>
  );
}
