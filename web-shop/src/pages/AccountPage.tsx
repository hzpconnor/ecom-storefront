import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { UserProfile } from '../api/types';

export function AccountPage() {
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [displayName, setDisplayName] = useState('');
  const [phone, setPhone] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<UserProfile>('/account/profile')
      .then((value) => {
        setProfile(value);
        setDisplayName(value.displayName);
        setPhone(value.phone ?? '');
      })
      .catch((cause: Error) => setError(cause.message));
  }, []);

  async function save() {
    try {
      const updated = await api.put<UserProfile>('/account/profile', { displayName, phone: phone || undefined });
      setProfile(updated);
      setMessage('Profile updated.');
      setError(null);
    } catch (cause) {
      setError((cause as Error).message);
      setMessage(null);
    }
  }

  if (error && !profile) {
    return <p className="notice error">{error}</p>;
  }
  if (!profile) {
    return <p className="muted">Loading...</p>;
  }

  return (
    <section>
      <h1>Account</h1>
      <nav className="subnav">
        <Link to="/account/addresses">Addresses</Link>
        <Link to="/account/coupons">Coupons</Link>
        <Link to="/account/notifications">Notifications</Link>
      </nav>
      <div className="form">
        <label>
          Email
          <input value={profile.email} readOnly />
        </label>
        <label>
          Display name
          <input value={displayName} maxLength={64} onChange={(event) => setDisplayName(event.target.value)} />
        </label>
        <label>
          Phone
          <input value={phone} maxLength={32} onChange={(event) => setPhone(event.target.value)} />
        </label>
        <button type="button" className="primary" onClick={() => void save()}>
          Save
        </button>
      </div>
      {message ? <p className="notice">{message}</p> : null}
      {error ? <p className="notice error">{error}</p> : null}
    </section>
  );
}
