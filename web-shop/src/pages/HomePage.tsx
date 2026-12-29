import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { HomeView } from '../api/types';
import { ProductCardView } from '../components/ProductCardView';

export function HomePage() {
  const [home, setHome] = useState<HomeView | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<HomeView>('/home')
      .then(setHome)
      .catch((cause: Error) => setError(cause.message));
  }, []);

  if (error) {
    return <p className="notice error">{error}</p>;
  }
  if (!home) {
    return <p className="muted">Loading...</p>;
  }

  return (
    <section>
      <h1>Welcome</h1>
      <h2>Categories</h2>
      <ul className="category-list">
        {home.categories.map((category) => (
          <li key={category.id}>
            <Link to={`/products?categoryId=${category.id}`}>{category.name}</Link>
            {category.children.length > 0 ? (
              <ul>
                {category.children.map((child) => (
                  <li key={child.id}>
                    <Link to={`/products?categoryId=${child.id}`}>{child.name}</Link>
                  </li>
                ))}
              </ul>
            ) : null}
          </li>
        ))}
      </ul>
      <h2>Featured products</h2>
      <div className="grid">
        {home.featuredProducts.map((product) => (
          <ProductCardView key={product.productId} product={product} />
        ))}
      </div>
      {home.featuredProducts.length === 0 ? <p className="muted">No products yet.</p> : null}
    </section>
  );
}
