import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { api, formatDate, formatMoney, specsLabel } from '../api/client';
import type { OrderDetail, PaymentView } from '../api/types';

export function OrderDetailPage() {
  const { orderId } = useParams();
  const navigate = useNavigate();
  const [order, setOrder] = useState<OrderDetail | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    if (!orderId) {
      return;
    }
    api
      .get<OrderDetail>(`/orders/${orderId}`)
      .then((value) => {
        setOrder(value);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, [orderId]);

  useEffect(() => {
    load();
  }, [load]);

  async function pay() {
    try {
      const payment = await api.post<PaymentView>(`/orders/${orderId}/pay`);
      navigate(payment.cashierPath || `/pay/${payment.paymentId}`);
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  async function cancel() {
    try {
      setOrder(await api.post<OrderDetail>(`/orders/${orderId}/cancel`, { reason: 'cancelled by the customer' }));
      setError(null);
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  if (error && !order) {
    return <p className="notice error">{error}</p>;
  }
  if (!order) {
    return <p className="muted">Loading...</p>;
  }

  const canPay = order.status === 'AWAITING_PAYMENT';
  const canCancel = order.status === 'PENDING' || order.status === 'AWAITING_PAYMENT';

  return (
    <section>
      <h1>Order {order.orderNo}</h1>
      <p className="muted">
        Status <strong>{order.status}</strong> - created {formatDate(order.createdAt)}
      </p>
      <table className="table">
        <thead>
          <tr>
            <th>Product</th>
            <th>Unit price</th>
            <th>Quantity</th>
            <th>Payable</th>
          </tr>
        </thead>
        <tbody>
          {order.items.map((item) => (
            <tr key={item.skuId}>
              <td>
                {item.productTitle}
                <div className="muted">
                  {item.skuCode} {specsLabel(item.specs)}
                </div>
              </td>
              <td>{formatMoney(item.unitPriceCents, order.currency)}</td>
              <td>{item.quantity}</td>
              <td>{formatMoney(item.linePayableCents, order.currency)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <div className="totals">
        <div>
          <span>Items</span>
          <strong>{formatMoney(order.itemsTotalCents, order.currency)}</strong>
        </div>
        <div>
          <span>Promotion</span>
          <strong>-{formatMoney(order.promotionDiscountCents, order.currency)}</strong>
        </div>
        <div>
          <span>Coupon</span>
          <strong>-{formatMoney(order.couponDiscountCents, order.currency)}</strong>
        </div>
        <div className="grand">
          <span>Payable</span>
          <strong>{formatMoney(order.payableCents, order.currency)}</strong>
        </div>
      </div>
      <h2>Delivery address</h2>
      <p>
        {order.shippingAddress.recipientName}, {order.shippingAddress.phone}
        <br />
        {order.shippingAddress.province} {order.shippingAddress.city} {order.shippingAddress.district}{' '}
        {order.shippingAddress.detail}
      </p>
      {order.remark ? <p className="muted">Remark: {order.remark}</p> : null}
      {order.cancelReason ? <p className="muted">Cancel reason: {order.cancelReason}</p> : null}
      <h2>Payment</h2>
      {order.payment ? (
        <p>
          {order.payment.status} - {formatMoney(order.payment.amountCents, order.payment.currency)} - attempt{' '}
          {order.payment.attemptNo}
          {order.payment.status === 'PENDING' ? (
            <>
              {' '}
              <a href={order.payment.cashierPath}>open the cashier</a>
            </>
          ) : null}
        </p>
      ) : (
        <p className="muted">No payment yet.</p>
      )}
      <h2>Shipment</h2>
      {order.shipment ? (
        <p>
          {order.shipment.status}
          {order.shipment.carrier ? ` - ${order.shipment.carrier} ${order.shipment.trackingNo}` : ''}
        </p>
      ) : (
        <p className="muted">No shipment yet.</p>
      )}
      <h2>History</h2>
      <ul className="history">
        {order.statusHistory.map((entry, index) => (
          <li key={`${entry.toStatus}-${index}`}>
            {formatDate(entry.createdAt)} - {entry.fromStatus ?? '-'} to {entry.toStatus}
            {entry.reason ? ` (${entry.reason})` : ''}
          </li>
        ))}
      </ul>
      {error ? <p className="notice error">{error}</p> : null}
      <div className="actions">
        {canPay ? (
          <button type="button" className="primary" onClick={() => void pay()}>
            Pay now
          </button>
        ) : null}
        {canCancel ? (
          <button type="button" onClick={() => void cancel()}>
            Cancel order
          </button>
        ) : null}
      </div>
    </section>
  );
}
