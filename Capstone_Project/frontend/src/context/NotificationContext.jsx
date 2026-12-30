import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { notificationApi } from '../api/services';
import { tokenStore } from '../api/client';
import { useAuth } from './AuthContext';
import { useToast } from './ToastContext';

const NotificationContext = createContext(null);

export function NotificationProvider({ children }) {
  const { user } = useAuth();
  const toast = useToast();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [wsConnected, setWsConnected] = useState(false);
  const clientRef = useRef(null);

  const refresh = useCallback(async () => {
    if (!user) return;
    try {
      const [list, countRes] = await Promise.all([
        notificationApi.list(false),
        notificationApi.unreadCount(),
      ]);
      setNotifications(list);
      setUnreadCount(countRes.unreadCount ?? 0);
    } catch {
      // Notification service might be temporarily unavailable
    }
  }, [user]);

  useEffect(() => {
    if (!user) {
      setNotifications([]);
      setUnreadCount(0);
      setWsConnected(false);
      if (clientRef.current) {
        clientRef.current.deactivate();
        clientRef.current = null;
      }
      return;
    }

    refresh();

    const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin;
    const token = tokenStore.getAccess();
    const client = new Client({
      webSocketFactory: () => new SockJS(`${baseUrl}/ws`),
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      reconnectDelay: 5000,
      onConnect: () => {
        setWsConnected(true);
        client.subscribe('/user/queue/notifications', (message) => {
          try {
            const payload = JSON.parse(message.body);
            setNotifications((prev) => [payload, ...prev.filter((n) => n.id !== payload.id)]);
            setUnreadCount((c) => c + 1);
            toast.info(payload.title || 'New notification received');
          } catch {
            // ignore malformed message
          }
        });
        client.subscribe('/topic/announcements', (message) => {
          try {
            const payload = JSON.parse(message.body);
            toast.info(`Announcement: ${payload.title}`);
            refresh();
          } catch {
            // ignore malformed message
          }
        });
      },
      onDisconnect: () => setWsConnected(false),
      onStompError: () => setWsConnected(false),
      onWebSocketError: () => setWsConnected(false),
    });

    client.activate();
    clientRef.current = client;

    return () => {
      client.deactivate();
      clientRef.current = null;
    };
  }, [user, refresh, toast]);

  const markRead = async (id) => {
    const updated = await notificationApi.markRead(id);
    setNotifications((prev) => prev.map((n) => (n.id === id ? updated : n)));
    setUnreadCount((c) => Math.max(0, c - 1));
  };

  const markAllRead = async () => {
    await notificationApi.markAllRead();
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
    setUnreadCount(0);
  };

  const remove = async (id) => {
    const target = notifications.find((n) => n.id === id);
    await notificationApi.remove(id);
    setNotifications((prev) => prev.filter((n) => n.id !== id));
    if (target && !target.read) setUnreadCount((c) => Math.max(0, c - 1));
  };

  return (
    <NotificationContext.Provider
      value={{ notifications, unreadCount, wsConnected, refresh, markRead, markAllRead, remove }}
    >
      {children}
    </NotificationContext.Provider>
  );
}

export const useNotifications = () => useContext(NotificationContext);
