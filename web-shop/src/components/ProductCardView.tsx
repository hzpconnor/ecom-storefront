import { Link } from 'react-router-dom';
import { formatMoney } from '../api/client';
import type { ProductCard } from '../api/types';

export function ProductCardView({ product }: { product: ProductCard }) {
  const samePrice = product.minPriceCents === product.maxPriceCents;
  return (
    <Link className="card product-card" to={`/products/${product.productId}`}>
      <div className="thumbnail">
        {product.mainImageUrl ? (
          <img src={product.mainImageUrl} alt={product.title} />
        ) : (
          <span className="muted">No image</span>
        )}
      </div>
      <div className="product-card-body">
        <span className="muted">{product.categoryName}</span>
        <strong>{product.title}</strong>
        <span className="price">
          {samePrice
            ? formatMoney(product.minPriceCents, product.currency)
            : `${formatMoney(product.minPriceCents, product.currency)} - ${formatMoney(product.maxPriceCents, product.currency)}`}
        </span>
      </div>
    </Link>
  );
}
