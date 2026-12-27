import { createContext, useContext, useEffect, useState } from 'react';
import { api } from '../api/client.js';
import { clearSession, getSession, saveSession } from './session.js';

const AuthContext = createContext(null);

// Shares the logged-in user with every component inside it.
export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getSession()?.user ?? null);

  async function login(email, password) {
    const { data } = await api.post('/auth/login', { email, password });
    saveSession({ token: data.token, user: data.user });
    setUser(data.user);
  }

  function logout() {
    clearSession();
    setUser(null);
  }

  useEffect(() => {
    window.addEventListener('session-expired', logout);
    return () => window.removeEventListener('session-expired', logout);
  }, []);

  return <AuthContext.Provider value={{ user, login, logout }}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
