import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, formatDate, formatMoney } from '../api/client';
import type { OrderSummary, Page } from '../api/types';

const STATUSES = [
  '',
  'PENDING',
  'AWAITING_PAYMENT',
  'PAID',
  'SHIPPED',
  'COMPLETED',
  'CANCELLED',
  'REFUNDING',
  'REFUNDED'
];

export function OrdersPage() {
  const [orders, setOrders] = useState<Page<OrderSummary> | null>(null);
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    const params = new URLSearchParams({ page: String(page), size: '10' });
    if (status) {
      params.set('status', status);
    }
    api
      .get<Page<OrderSummary>>(`/orders?${params.toString()}`)
      .then((value) => {
        setOrders(value);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, [page, status]);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <section>
      <h1>Orders</h1>
      <label className="filter">
        Status
        <select
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
        >
          {STATUSES.map((value) => (
            <option key={value || 'all'} value={value}>
              {value || 'All'}
            </option>
          ))}
        </select>
      </label>
      {error ? <p className="notice error">{error}</p> : null}
      {orders ? (
        <>
          <table className="table">
            <thead>
              <tr>
                <th>Order</th>
                <th>Status</th>
                <th>Created</th>
                <th>Items</th>
                <th>Payable</th>
              </tr>
            </thead>
            <tbody>
              {orders.items.map((order) => (
                <tr key={order.orderId}>
                  <td>
                    <Link to={`/orders/${order.orderId}`}>{order.orderNo}</Link>
                  </td>
                  <td>{order.status}</td>
                  <td>{formatDate(order.createdAt)}</td>
                  <td>{order.items.reduce((total, item) => total + item.quantity, 0)}</td>
                  <td>{formatMoney(order.payableCents, order.currency)}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {orders.items.length === 0 ? <p className="muted">No orders yet.</p> : null}
          <div className="pagination">
            <button type="button" disabled={orders.page <= 0} onClick={() => setPage(orders.page - 1)}>
              Previous
            </button>
            <span>
              Page {orders.page + 1} of {Math.max(orders.totalPages, 1)}
            </span>
            <button
              type="button"
              disabled={orders.page + 1 >= orders.totalPages}
              onClick={() => setPage(orders.page + 1)}
            >
              Next
            </button>
          </div>
        </>
      ) : (
        <p className="muted">Loading...</p>
      )}
    </section>
  );
}
