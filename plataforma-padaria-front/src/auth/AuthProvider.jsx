import { useCallback, useEffect, useMemo, useState } from "react";
import { AuthContext } from "./AuthContext.js";

function readUser() {
  try {
    return JSON.parse(localStorage.getItem("gava.auth.user") || "null");
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(
    () => localStorage.getItem("gava.auth.token")
  );

  const [user, setUser] = useState(readUser);

  const signIn = useCallback((authResponse) => {
    localStorage.setItem("gava.auth.token", authResponse.token);
    localStorage.setItem(
      "gava.auth.user",
      JSON.stringify(authResponse.usuario)
    );

    setToken(authResponse.token);
    setUser(authResponse.usuario);
  }, []);

  const updateUser = useCallback((partial) => {
    setUser((current) => {
      const next = { ...(current || {}), ...partial };

      localStorage.setItem("gava.auth.user", JSON.stringify(next));

      return next;
    });
  }, []);

  const signOut = useCallback(() => {
    localStorage.removeItem("gava.auth.token");
    localStorage.removeItem("gava.auth.user");

    setToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    const handleUnauthorized = () => signOut();

    window.addEventListener("gava:unauthorized", handleUnauthorized);

    return () => {
      window.removeEventListener("gava:unauthorized", handleUnauthorized);
    };
  }, [signOut]);

  const value = useMemo(
    () => ({
      token,
      user,
      isAuthenticated: Boolean(token && user),
      signIn,
      updateUser,
      signOut,
    }),
    [token, user, signIn, updateUser, signOut]
  );

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}