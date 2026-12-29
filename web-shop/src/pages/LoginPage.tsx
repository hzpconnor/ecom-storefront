import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { api } from '../api/client';
import type { UserProfile } from '../api/types';
import { useAuth } from '../context/AuthContext';

export function LoginPage() {
  const { user, login, refresh } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const from = (location.state as { from?: string } | null)?.from ?? '/';

  async function register() {
    try {
      const profile = await api.post<UserProfile>('/auth/register', { email, password, displayName });
      setMessage(`Account ${profile.email} created. You can sign in now.`);
      setError(null);
      await refresh();
    } catch (cause) {
      setMessage(null);
      setError((cause as Error).message);
    }
  }

  return (
    <section className="login">
      <h1>Sign in</h1>
      {user ? (
        <p className="notice">
          Signed in as {user.displayName ?? user.email}.{' '}
          <button type="button" className="link" onClick={() => navigate(from)}>
            Continue
          </button>
        </p>
      ) : (
        <p>
          <button type="button" className="primary" onClick={login}>
            Sign in with Keycloak
          </button>
        </p>
      )}
      <h2>Create an account</h2>
      <div className="form">
        <label>
          Email
          <input type="email" value={email} maxLength={254} onChange={(event) => setEmail(event.target.value)} />
        </label>
        <label>
          Password
          <input
            type="password"
            value={password}
            minLength={8}
            maxLength={128}
            onChange={(event) => setPassword(event.target.value)}
          />
        </label>
        <label>
          Display name
          <input value={displayName} maxLength={64} onChange={(event) => setDisplayName(event.target.value)} />
        </label>
        <button type="button" onClick={() => void register()} disabled={!email || password.length < 8 || !displayName}>
          Register
        </button>
      </div>
      {message ? <p className="notice">{message}</p> : null}
      {error ? <p className="notice error">{error}</p> : null}
    </section>
  );
}
