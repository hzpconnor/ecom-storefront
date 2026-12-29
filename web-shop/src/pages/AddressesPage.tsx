import { useCallback, useEffect, useState } from 'react';
import { api } from '../api/client';
import type { Address, AddressRequest } from '../api/types';

const EMPTY: AddressRequest = {
  recipientName: '',
  phone: '',
  province: '',
  city: '',
  district: '',
  detail: '',
  postalCode: '',
  isDefault: false
};

export function AddressesPage() {
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [form, setForm] = useState<AddressRequest>(EMPTY);
  const [editing, setEditing] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    api
      .get<Address[]>('/account/addresses')
      .then((value) => {
        setAddresses(value);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  function update(field: keyof AddressRequest, value: string | boolean) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function save() {
    try {
      if (editing) {
        await api.put<Address>(`/account/addresses/${editing}`, form);
      } else {
        await api.post<Address>('/account/addresses', form);
      }
      setForm(EMPTY);
      setEditing(null);
      load();
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  async function remove(id: string) {
    try {
      await api.del(`/account/addresses/${id}`);
      load();
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  async function makeDefault(id: string) {
    try {
      await api.post(`/account/addresses/${id}/default`);
      load();
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  function edit(address: Address) {
    setEditing(address.id);
    setForm({
      recipientName: address.recipientName,
      phone: address.phone,
      province: address.province,
      city: address.city,
      district: address.district,
      detail: address.detail,
      postalCode: address.postalCode ?? '',
      isDefault: Boolean(address.isDefault)
    });
  }

  return (
    <section>
      <h1>Addresses</h1>
      {error ? <p className="notice error">{error}</p> : null}
      <table className="table">
        <thead>
          <tr>
            <th>Recipient</th>
            <th>Address</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {addresses.map((address) => (
            <tr key={address.id}>
              <td>
                {address.recipientName}
                <div className="muted">{address.phone}</div>
                {address.isDefault ? <span className="badge">default</span> : null}
              </td>
              <td>
                {address.province} {address.city} {address.district} {address.detail}
                {address.postalCode ? ` (${address.postalCode})` : ''}
              </td>
              <td>
                <button type="button" className="link" onClick={() => edit(address)}>
                  Edit
                </button>
                <button type="button" className="link" onClick={() => void makeDefault(address.id)}>
                  Default
                </button>
                <button type="button" className="link" onClick={() => void remove(address.id)}>
                  Delete
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {addresses.length === 0 ? <p className="muted">No address yet.</p> : null}
      <h2>{editing ? 'Edit address' : 'New address'}</h2>
      <div className="form">
        <label>
          Recipient
          <input value={form.recipientName} maxLength={64} onChange={(event) => update('recipientName', event.target.value)} />
        </label>
        <label>
          Phone
          <input value={form.phone} maxLength={32} onChange={(event) => update('phone', event.target.value)} />
        </label>
        <label>
          Province
          <input value={form.province} maxLength={64} onChange={(event) => update('province', event.target.value)} />
        </label>
        <label>
          City
          <input value={form.city} maxLength={64} onChange={(event) => update('city', event.target.value)} />
        </label>
        <label>
          District
          <input value={form.district} maxLength={64} onChange={(event) => update('district', event.target.value)} />
        </label>
        <label>
          Detail
          <input value={form.detail} maxLength={255} onChange={(event) => update('detail', event.target.value)} />
        </label>
        <label>
          Postal code
          <input value={form.postalCode ?? ''} maxLength={16} onChange={(event) => update('postalCode', event.target.value)} />
        </label>
        <label className="checkbox">
          <input
            type="checkbox"
            checked={Boolean(form.isDefault)}
            onChange={(event) => update('isDefault', event.target.checked)}
          />
          Default address
        </label>
        <div className="actions">
          <button type="button" className="primary" onClick={() => void save()}>
            {editing ? 'Save changes' : 'Add address'}
          </button>
          {editing ? (
            <button
              type="button"
              onClick={() => {
                setEditing(null);
                setForm(EMPTY);
              }}
            >
              Cancel
            </button>
          ) : null}
        </div>
      </div>
    </section>
  );
}
