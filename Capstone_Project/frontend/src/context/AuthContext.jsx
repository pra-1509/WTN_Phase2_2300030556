import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/services';
import { tokenStore } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('smartassess_user');
    try {
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(Boolean(tokenStore.getAccess()));

  const clearSession = useCallback(() => {
    tokenStore.clear();
    setUser(null);
  }, []);

  useEffect(() => {
    const handleForceLogout = () => clearSession();
    window.addEventListener('smartassess:logout', handleForceLogout);
    return () => window.removeEventListener('smartassess:logout', handleForceLogout);
  }, [clearSession]);

  useEffect(() => {
    if (!tokenStore.getAccess()) {
      setLoading(false);
      return;
    }
    authApi
      .me()
      .then((profile) => {
        setUser(profile);
        localStorage.setItem('smartassess_user', JSON.stringify(profile));
      })
      .catch(() => clearSession())
      .finally(() => setLoading(false));
  }, [clearSession]);

  const login = async (email, password) => {
    const data = await authApi.login({ email, password });
    tokenStore.set(data.accessToken, data.refreshToken);
    setUser(data.user);
    localStorage.setItem('smartassess_user', JSON.stringify(data.user));
    return data.user;
  };

  const register = async (fullName, email, password) => {
    return authApi.register({ fullName, email, password });
  };

  const logout = async () => {
    const refresh = tokenStore.getRefresh();
    if (refresh) {
      try {
        await authApi.logout(refresh);
      } catch {
        // Ignore network errors during logout
      }
    }
    clearSession();
  };

  const hasRole = (role) => Boolean(user?.roles?.includes(role));
  const primaryRole = user?.roles?.includes('ADMIN')
    ? 'ADMIN'
    : user?.roles?.includes('FACULTY')
    ? 'FACULTY'
    : 'STUDENT';

  return (
    <AuthContext.Provider value={{ user, setUser, loading, login, register, logout, hasRole, primaryRole }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
