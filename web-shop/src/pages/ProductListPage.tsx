import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import type { CategoryNode, Page, ProductCard } from '../api/types';
import { ProductCardView } from '../components/ProductCardView';

const SIZE = 12;

function flatten(categories: CategoryNode[]): CategoryNode[] {
  return categories.flatMap((category) => [category, ...flatten(category.children)]);
}

export function ProductListPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const categoryId = searchParams.get('categoryId') ?? '';
  const query = searchParams.get('q') ?? '';
  const page = Number(searchParams.get('page') ?? '0');

  const [categories, setCategories] = useState<CategoryNode[]>([]);
  const [result, setResult] = useState<Page<ProductCard> | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState(query);

  useEffect(() => {
    api
      .get<CategoryNode[]>('/categories')
      .then(setCategories)
      .catch(() => setCategories([]));
  }, []);

  useEffect(() => {
    const params = new URLSearchParams();
    params.set('page', String(page));
    params.set('size', String(SIZE));
    if (categoryId) {
      params.set('categoryId', categoryId);
    }
    if (query) {
      params.set('q', query);
    }
    api
      .get<Page<ProductCard>>(`/products?${params.toString()}`)
      .then((value) => {
        setResult(value);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, [categoryId, query, page]);

  function update(changes: Record<string, string>) {
    const next = new URLSearchParams(searchParams);
    Object.entries(changes).forEach(([key, value]) => {
      if (value) {
        next.set(key, value);
      } else {
        next.delete(key);
      }
    });
    if (!('page' in changes)) {
      next.set('page', '0');
    }
    setSearchParams(next);
  }

  return (
    <section>
      <h1>Products</h1>
      <div className="filters">
        <label>
          Category
          <select value={categoryId} onChange={(event) => update({ categoryId: event.target.value })}>
            <option value="">All</option>
            {flatten(categories).map((category) => (
              <option key={category.id} value={category.id}>
                {category.name}
              </option>
            ))}
          </select>
        </label>
        <form
          className="search"
          onSubmit={(event) => {
            event.preventDefault();
            update({ q: search });
          }}
        >
          <label>
            Search
            <input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="keyword" />
          </label>
          <button type="submit">Search</button>
        </form>
      </div>
      {error ? <p className="notice error">{error}</p> : null}
      {result ? (
        <>
          <div className="grid">
            {result.items.map((product) => (
              <ProductCardView key={product.productId} product={product} />
            ))}
          </div>
          {result.items.length === 0 ? <p className="muted">No products found.</p> : null}
          <div className="pagination">
            <button type="button" disabled={result.page <= 0} onClick={() => update({ page: String(result.page - 1) })}>
              Previous
            </button>
            <span>
              Page {result.page + 1} of {Math.max(result.totalPages, 1)} ({result.totalElements} products)
            </span>
            <button
              type="button"
              disabled={result.page + 1 >= result.totalPages}
              onClick={() => update({ page: String(result.page + 1) })}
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
