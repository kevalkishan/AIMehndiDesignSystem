import { Link, useNavigate } from "react-router-dom";
import { useState } from "react";
import Navbar from "../components/Navbar";
import { api } from "../lib/api";
import { useAuth } from "../context/AuthContext";

function extractAuthPayload(response) {
  return {
    token: response.token || response.accessToken || response.jwt || "",
    user: response.user || {
      name: response.name,
      email: response.email
    }
  };
}

export default function LoginPage() {
  const navigate = useNavigate();
  const { login } = useAuth();
  const [form, setForm] = useState({ email: "", password: "" });
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState("");

  const onChange = (event) => {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setIsSubmitting(true);
    setError("");
    try {
      const response = await api.login(form);
      const { token, user } = extractAuthPayload(response);
      if (!token) {
        throw new Error("Login response missing token");
      }
      login(token, user);
      navigate("/");
    } catch (apiError) {
      setError(apiError.message || "Unable to login");
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-mehndi-radial text-zinc-100">
      <Navbar />
      <main className="mx-auto flex max-w-7xl items-center justify-center px-5 py-10">
        <form onSubmit={handleSubmit} className="w-full max-w-md rounded-3xl border border-white/10 bg-charcoal/70 p-6 shadow-glow">
          <h1 className="mb-1 font-['Cormorant_Garamond'] text-4xl font-bold text-mehndi-gold">Welcome Back</h1>
          <p className="mb-6 text-sm text-zinc-400">Login to access your dashboard and gallery.</p>

          <label className="mb-2 block text-sm text-zinc-300">Email</label>
          <input
            type="email"
            name="email"
            value={form.email}
            onChange={onChange}
            required
            className="mb-4 w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm outline-none focus:border-mehndi-pink/60"
          />

          <label className="mb-2 block text-sm text-zinc-300">Password</label>
          <input
            type="password"
            name="password"
            value={form.password}
            onChange={onChange}
            required
            className="mb-4 w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm outline-none focus:border-mehndi-pink/60"
          />

          {error ? <p className="mb-4 text-sm text-red-300">{error}</p> : null}

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full rounded-xl bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-4 py-2 text-sm font-semibold text-night disabled:opacity-60"
          >
            {isSubmitting ? "Logging in..." : "Login"}
          </button>

          <p className="mt-4 text-center text-sm text-zinc-400">
            New user?{" "}
            <Link to="/register" className="text-mehndi-gold hover:text-mehndi-rose">
              Register
            </Link>
          </p>
        </form>
      </main>
    </div>
  );
}
