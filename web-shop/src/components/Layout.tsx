import { useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { Link, NavLink } from 'react-router-dom';
import { api } from '../api/client';
import type { UnreadCount } from '../api/types';
import { useAuth } from '../context/AuthContext';

export function Layout({ children }: { children: ReactNode }) {
  const { user, login, logout } = useAuth();
  const [unread, setUnread] = useState(0);

  useEffect(() => {
    if (!user) {
      setUnread(0);
      return;
    }
    let cancelled = false;
    api
      .get<UnreadCount>('/notifications/unread-count')
      .then((result) => {
        if (!cancelled) {
          setUnread(result.count);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setUnread(0);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [user]);

  return (
    <div className="app">
      <header className="header">
        <Link className="brand" to="/">
          Shop
        </Link>
        <nav className="nav">
          <NavLink to="/products">Products</NavLink>
          {user ? (
            <>
              <NavLink to="/cart">Cart</NavLink>
              <NavLink to="/orders">Orders</NavLink>
              <NavLink to="/account">Account</NavLink>
              <NavLink to="/account/notifications">
                Notifications{unread > 0 ? ` (${unread})` : ''}
              </NavLink>
            </>
          ) : null}
        </nav>
        <div className="session">
          {user ? (
            <>
              <span className="muted">{user.displayName ?? user.email}</span>
              <button type="button" className="link" onClick={() => void logout()}>
                Sign out
              </button>
            </>
          ) : (
            <button type="button" className="primary" onClick={login}>
              Sign in
            </button>
          )}
        </div>
      </header>
      <main className="content">{children}</main>
      <footer className="footer">
        <span className="muted">Storefront demo - functional verification</span>
      </footer>
    </div>
  );
}
