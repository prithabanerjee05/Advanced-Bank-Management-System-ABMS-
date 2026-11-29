import React, { createContext, useContext, useState, useEffect } from 'react';
import { AuthResponse, UserProfile, UserRole } from '../types';
import { apiClient } from '../services/api';

interface AuthContextType {
  token: string | null;
  user: UserProfile | null;
  role: UserRole | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (authData: AuthResponse) => Promise<void>;
  logout: () => void;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [token, setToken] = useState<string | null>(localStorage.getItem('abms_token'));
  const [user, setUser] = useState<UserProfile | null>(() => {
    const saved = localStorage.getItem('abms_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const fetchProfile = async (): Promise<void> => {
    try {
      const response = await apiClient.get<UserProfile>('/api/auth/me');
      setUser(response.data);
      localStorage.setItem('abms_user', JSON.stringify(response.data));
    } catch {
      logout();
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    if (token) {
      fetchProfile();
    } else {
      setIsLoading(false);
    }
  }, [token]);

  const login = async (authData: AuthResponse): Promise<void> => {
    setToken(authData.token);
    localStorage.setItem('abms_token', authData.token);
    await fetchProfile();
  };

  const logout = (): void => {
    setToken(null);
    setUser(null);
    localStorage.removeItem('abms_token');
    localStorage.removeItem('abms_user');
  };

  const role = user?.role || null;
  const isAuthenticated = !!token && !!user;

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        role,
        isAuthenticated,
        isLoading,
        login,
        logout,
        refreshProfile: fetchProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = (): AuthContextType => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
