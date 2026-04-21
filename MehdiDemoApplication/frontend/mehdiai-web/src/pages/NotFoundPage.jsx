import { Link } from "react-router-dom";

export default function NotFoundPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-mehndi-radial px-5 text-zinc-100">
      <h1 className="mb-2 font-['Cormorant_Garamond'] text-6xl font-bold text-mehndi-gold">404</h1>
      <p className="mb-5 text-zinc-300">Page not found.</p>
      <Link
        to="/"
        className="rounded-xl bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-5 py-2 text-sm font-semibold text-night"
      >
        Back to Home
      </Link>
    </div>
  );
}
