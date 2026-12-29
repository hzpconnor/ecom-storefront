import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, formatMoney, specsLabel } from '../api/client';
import type { CartView } from '../api/types';

export function CartPage() {
  const [cart, setCart] = useState<CartView | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    api
      .get<CartView>('/cart')
      .then((value) => {
        setCart(value);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function change(skuId: string, quantity: number) {
    try {
      if (quantity <= 0) {
        setCart(await api.del<CartView>(`/cart/items/${skuId}`));
      } else {
        setCart(await api.put<CartView>(`/cart/items/${skuId}`, { quantity }));
      }
      setError(null);
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  async function clear() {
    try {
      await api.del('/cart');
      load();
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  if (error) {
    return <p className="notice error">{error}</p>;
  }
  if (!cart) {
    return <p className="muted">Loading...</p>;
  }
  if (cart.items.length === 0) {
    return (
      <section>
        <h1>Cart</h1>
        <p className="muted">Your cart is empty.</p>
        <Link to="/products">Browse products</Link>
      </section>
    );
  }

  return (
    <section>
      <h1>Cart</h1>
      <table className="table">
        <thead>
          <tr>
            <th>Product</th>
            <th>Unit price</th>
            <th>Quantity</th>
            <th>Line total</th>
            <th>Payable</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {cart.items.map((line) => (
            <tr key={line.skuId}>
              <td>
                <Link to={`/products/${line.productId}`}>{line.productTitle}</Link>
                <div className="muted">
                  {line.skuCode} {specsLabel(line.specs)}
                </div>
                {line.purchasable ? null : <div className="notice error">not purchasable</div>}
              </td>
              <td>{formatMoney(line.unitPriceCents, cart.currency)}</td>
              <td>
                <div className="quantity">
                  <button type="button" onClick={() => void change(line.skuId, line.quantity - 1)}>
                    -
                  </button>
                  <span>{line.quantity}</span>
                  <button
                    type="button"
                    disabled={line.quantity >= 99}
                    onClick={() => void change(line.skuId, line.quantity + 1)}
                  >
                    +
                  </button>
                </div>
              </td>
              <td>{formatMoney(line.lineTotalCents, cart.currency)}</td>
              <td>{formatMoney(line.linePayableCents, cart.currency)}</td>
              <td>
                <button type="button" className="link" onClick={() => void change(line.skuId, 0)}>
                  Remove
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      <div className="totals">
        <div>
          <span>Subtotal</span>
          <strong>{formatMoney(cart.subtotalCents, cart.currency)}</strong>
        </div>
        <div>
          <span>Promotion{ cart.appliedPromotion ? ` (${cart.appliedPromotion.name})` : '' }</span>
          <strong>-{formatMoney(cart.promotionDiscountCents, cart.currency)}</strong>
        </div>
        <div>
          <span>Coupon{ cart.appliedCoupon ? ` (${cart.appliedCoupon.code})` : '' }</span>
          <strong>-{formatMoney(cart.couponDiscountCents, cart.currency)}</strong>
        </div>
        <div className="grand">
          <span>Payable</span>
          <strong>{formatMoney(cart.payableCents, cart.currency)}</strong>
        </div>
      </div>
      <div className="actions">
        <button type="button" onClick={() => void clear()}>
          Clear cart
        </button>
        <Link className="primary button" to="/checkout">
          Proceed to checkout
        </Link>
      </div>
    </section>
  );
}
