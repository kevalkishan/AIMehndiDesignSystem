import { Link, NavLink } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Navbar() {
  const { isAuthenticated, user, logout } = useAuth();
  const secondaryNavClassName = ({ isActive }) =>
    `rounded-full border px-4 py-2 text-sm transition ${
      isActive
        ? "border-mehndi-gold/50 bg-mehndi-gold/10 text-white"
        : "border-white/15 text-mehndi-ink hover:border-mehndi-gold/40 hover:text-white"
    }`;

  return (
    <header className="sticky top-0 z-30 border-b border-white/10 bg-night/80 backdrop-blur-xl">
      <nav className="mx-auto flex max-w-7xl items-center justify-between px-5 py-4">
        <Link to="/" className="group flex items-center gap-3">
          <span className="inline-block h-3 w-3 rounded-full bg-mehndi-pink shadow-[0_0_16px_rgba(240,92,164,0.9)]" />
          <span className="font-['Cormorant_Garamond'] text-3xl font-bold tracking-wide text-mehndi-gold group-hover:text-mehndi-rose">
            MehdiAI
          </span>
        </Link>

        <div className="flex items-center gap-3">
          <NavLink to="/" end className={secondaryNavClassName}>
            Home
          </NavLink>
          {isAuthenticated ? (
            <>
              <span className="hidden text-sm text-zinc-400 sm:inline">
                {user?.name || user?.email || "Logged in"}
              </span>
              <button
                type="button"
                onClick={logout}
                className="rounded-full bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-4 py-2 text-sm font-semibold text-night transition hover:opacity-90"
              >
                Logout
              </button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={secondaryNavClassName}>
                Login
              </NavLink>
              <NavLink
                to="/register"
                className="rounded-full bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-4 py-2 text-sm font-semibold text-night transition hover:opacity-90"
              >
                Register
              </NavLink>
            </>
          )}
        </div>
      </nav>
    </header>
  );
}
