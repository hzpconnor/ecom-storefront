import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ApiError, api, formatMoney, specsLabel } from '../api/client';
import type { CartView, ProductDetailView, SkuView } from '../api/types';
import { useAuth } from '../context/AuthContext';

export function ProductDetailPage() {
  const { productId } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const [product, setProduct] = useState<ProductDetailView | null>(null);
  const [selected, setSelected] = useState<SkuView | null>(null);
  const [quantity, setQuantity] = useState(1);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!productId) {
      return;
    }
    api
      .get<ProductDetailView>(`/products/${productId}`)
      .then((value) => {
        setProduct(value);
        setSelected(value.skus.find((sku) => sku.status === 'ACTIVE' && sku.inStock) ?? value.skus[0] ?? null);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, [productId]);

  async function addToCart() {
    if (!selected) {
      return;
    }
    try {
      const cart = await api.post<CartView>('/cart/items', { skuId: selected.skuId, quantity });
      setMessage(`Cart updated: ${cart.itemCount} unit(s).`);
      setError(null);
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 401) {
        navigate('/login');
        return;
      }
      setError((cause as Error).message);
    }
  }

  if (error && !product) {
    return <p className="notice error">{error}</p>;
  }
  if (!product) {
    return <p className="muted">Loading...</p>;
  }

  return (
    <section className="detail">
      <div className="detail-media">
        {product.images.length > 0 ? (
          <img src={product.images[0].url} alt={product.title} />
        ) : (
          <div className="thumbnail large">
            <span className="muted">No image</span>
          </div>
        )}
      </div>
      <div className="detail-body">
        <span className="muted">{product.categoryName}</span>
        <h1>{product.title}</h1>
        {product.subtitle ? <p className="muted">{product.subtitle}</p> : null}
        {product.description ? <p>{product.description}</p> : null}
        <p className="price">
          {selected && selected.priceCents !== null
            ? formatMoney(selected.priceCents, selected.currency)
            : product.minPriceCents !== undefined
              ? formatMoney(product.minPriceCents, product.currency)
              : '-'}
        </p>
        <h2>Choose a variant</h2>
        <div className="variants">
          {product.skus.map((sku) => (
            <button
              key={sku.skuId}
              type="button"
              className={selected?.skuId === sku.skuId ? 'variant selected' : 'variant'}
              onClick={() => setSelected(sku)}
            >
              <span>{sku.skuCode}</span>
              <span className="muted">{specsLabel(sku.specs)}</span>
              <span>{formatMoney(sku.priceCents, sku.currency)}</span>
              <span className="muted">
                {sku.status !== 'ACTIVE' ? 'unavailable' : sku.inStock ? `${sku.availableQty} in stock` : 'out of stock'}
              </span>
            </button>
          ))}
        </div>
        <div className="actions">
          <label>
            Quantity
            <input
              type="number"
              min={1}
              max={99}
              value={quantity}
              onChange={(event) => setQuantity(Math.max(1, Math.min(99, Number(event.target.value) || 1)))}
            />
          </label>
          <button
            type="button"
            className="primary"
            disabled={!selected || !selected.inStock || selected.status !== 'ACTIVE'}
            onClick={() => (user ? void addToCart() : navigate('/login'))}
          >
            Add to cart
          </button>
        </div>
        {message ? <p className="notice">{message}</p> : null}
        {error ? <p className="notice error">{error}</p> : null}
      </div>
    </section>
  );
}
