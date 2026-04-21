import { Link } from "react-router-dom";
import { QRCodeSVG } from "qrcode.react";

export default function QRCodeModal({ isOpen, onClose, value }) {
  if (!isOpen) {
    return null;
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 px-4">
      <div className="w-full max-w-md rounded-3xl border border-white/15 bg-charcoal p-6 shadow-glow">
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-semibold text-zinc-100">Save Your Design</h3>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg border border-white/15 px-2 py-1 text-xs text-zinc-300 transition hover:border-mehndi-pink hover:text-white"
          >
            Close
          </button>
        </div>

        <p className="mb-4 text-sm text-zinc-300">
          Scan this QR to login/register and save this generated design to your gallery.
        </p>

        <div className="mb-4 flex justify-center rounded-2xl bg-white p-4">
          <QRCodeSVG value={value} size={220} />
        </div>

        <div className="flex gap-3">
          <Link
            to="/login"
            className="flex-1 rounded-xl border border-white/20 px-4 py-2 text-center text-sm text-zinc-100 transition hover:border-mehndi-gold/40"
          >
            Login
          </Link>
          <Link
            to="/register"
            className="flex-1 rounded-xl bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-4 py-2 text-center text-sm font-semibold text-night"
          >
            Register
          </Link>
        </div>
      </div>
    </div>
  );
}
