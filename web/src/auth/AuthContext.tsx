import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { apiRequest, registerSessionExpiredHandler, tokenStorage } from '../api/client';
import { useI18n } from '../i18n/I18nContext';
import { AuthResponse, UserDto } from '../types/api';

interface AuthContextValue {
  user: UserDto | null;
  loading: boolean;
  unreadCount: number;
  refreshUnreadCount: () => Promise<void>;
  refreshUser: () => Promise<void>;
  setAuthSession: (auth: AuthResponse) => void;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [unreadCount, setUnreadCount] = useState(0);
  const { setLang } = useI18n();

  const refreshUnreadCount = useCallback(async () => {
    if (!tokenStorage.getAccessToken()) {
      setUnreadCount(0);
      return;
    }
    try {
      const data = await apiRequest<{ count: number }>('/api/v1/notifications/unread-count');
      setUnreadCount(data.count);
    } catch {
      setUnreadCount(0);
    }
  }, []);

  const refreshUser = useCallback(async () => {
    if (!tokenStorage.getAccessToken()) {
      setUser(null);
      setUnreadCount(0);
      return;
    }
    try {
      const me = await apiRequest<UserDto>('/api/v1/users/me');
      setUser(me);
      await refreshUnreadCount();
    } catch {
      tokenStorage.clear();
      setUser(null);
      setUnreadCount(0);
    }
  }, [refreshUnreadCount]);

  useEffect(() => {
    registerSessionExpiredHandler(() => {
      setUser(null);
      setUnreadCount(0);
    });
    (async () => {
      await refreshUser();
      setLoading(false);
    })();
  }, [refreshUser]);

  const setAuthSession = (auth: AuthResponse) => {
    tokenStorage.setTokens(auth.accessToken, auth.refreshToken);
    setUser(auth.user);
    if (auth.user.preferredLanguage === 'ar' || auth.user.preferredLanguage === 'en') {
      setLang(auth.user.preferredLanguage);
    }
    void refreshUnreadCount();
  };

  const logout = async () => {
    const rt = tokenStorage.getRefreshToken();
    try {
      if (rt) {
        await apiRequest<void>('/api/v1/auth/logout', {
          method: 'POST',
          body: { refreshToken: rt },
          auth: false,
        });
      }
    } catch {
      // ignore logout transport errors
    } finally {
      tokenStorage.clear();
      setUser(null);
      setUnreadCount(0);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        unreadCount,
        refreshUnreadCount,
        refreshUser,
        setAuthSession,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
