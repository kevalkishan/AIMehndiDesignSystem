import { createContext, useContext, useMemo, useState } from "react";
import { clearAuthSession, getStoredToken, getStoredUser, saveAuthSession } from "../lib/auth";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(getStoredToken());
  const [user, setUser] = useState(getStoredUser());

  const login = (nextToken, nextUser) => {
    setToken(nextToken);
    setUser(nextUser ?? null);
    saveAuthSession(nextToken, nextUser);
  };

  const logout = () => {
    setToken(null);
    setUser(null);
    clearAuthSession();
  };

  const value = useMemo(
    () => ({
      token,
      user,
      isAuthenticated: Boolean(token),
      login,
      logout
    }),
    [token, user]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return context;
}
