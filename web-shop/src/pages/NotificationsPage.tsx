import { useCallback, useEffect, useState } from 'react';
import { api, formatDate } from '../api/client';
import type { Notification, Page } from '../api/types';

export function NotificationsPage() {
  const [page, setPage] = useState(0);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [notifications, setNotifications] = useState<Page<Notification> | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    const params = new URLSearchParams({ page: String(page), size: '20', unreadOnly: String(unreadOnly) });
    api
      .get<Page<Notification>>(`/notifications?${params.toString()}`)
      .then((value) => {
        setNotifications(value);
        setError(null);
      })
      .catch((cause: Error) => setError(cause.message));
  }, [page, unreadOnly]);

  useEffect(() => {
    load();
  }, [load]);

  async function markRead(id: string) {
    try {
      await api.post(`/notifications/${id}/read`);
      load();
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  async function markAllRead() {
    try {
      await api.post('/notifications:read-all');
      load();
    } catch (cause) {
      setError((cause as Error).message);
    }
  }

  return (
    <section>
      <h1>Notifications</h1>
      <div className="filters">
        <label className="checkbox">
          <input type="checkbox" checked={unreadOnly} onChange={(event) => setUnreadOnly(event.target.checked)} />
          Unread only
        </label>
        <button type="button" onClick={() => void markAllRead()}>
          Mark all as read
        </button>
      </div>
      {error ? <p className="notice error">{error}</p> : null}
      {notifications ? (
        <>
          <ul className="notifications">
            {notifications.items.map((notification) => (
              <li key={notification.notificationId} className={notification.readAt ? 'read' : 'unread'}>
                <div className="notification-head">
                  <strong>{notification.title}</strong>
                  <span className="muted">{formatDate(notification.createdAt)}</span>
                </div>
                <p>{notification.body}</p>
                <span className="muted">{notification.type}</span>
                {notification.readAt ? null : (
                  <button type="button" className="link" onClick={() => void markRead(notification.notificationId)}>
                    Mark as read
                  </button>
                )}
              </li>
            ))}
          </ul>
          {notifications.items.length === 0 ? <p className="muted">No notifications.</p> : null}
          <div className="pagination">
            <button type="button" disabled={notifications.page <= 0} onClick={() => setPage(notifications.page - 1)}>
              Previous
            </button>
            <span>
              Page {notifications.page + 1} of {Math.max(notifications.totalPages, 1)}
            </span>
            <button
              type="button"
              disabled={notifications.page + 1 >= notifications.totalPages}
              onClick={() => setPage(notifications.page + 1)}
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
