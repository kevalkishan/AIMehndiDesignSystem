import { QRCodeSVG } from "qrcode.react";

const RAZORPAY_SCRIPT_URL = "https://checkout.razorpay.com/v1/checkout.js";
const CUSTOM_QR_IMAGE_URL = import.meta.env.VITE_CUSTOM_PAYMENT_QR_IMAGE_URL ?? "";
const CUSTOM_QR_VALUE = import.meta.env.VITE_CUSTOM_PAYMENT_QR_VALUE ?? "https://razorpay.me/@kevalkishan";

function toQrPayload(order) {
  return JSON.stringify({
    orderRef: order?.orderRef,
    amountInr: order?.amountInr,
    planCode: order?.planCode,
    ts: Date.now()
  });
}

function loadRazorpayScript() {
  return new Promise((resolve, reject) => {
    if (window.Razorpay) {
      resolve(true);
      return;
    }
    const existing = document.querySelector(`script[src="${RAZORPAY_SCRIPT_URL}"]`);
    if (existing) {
      existing.addEventListener("load", () => resolve(true), { once: true });
      existing.addEventListener("error", () => reject(new Error("Failed to load Razorpay checkout")), { once: true });
      return;
    }
    const script = document.createElement("script");
    script.src = RAZORPAY_SCRIPT_URL;
    script.async = true;
    script.onload = () => resolve(true);
    script.onerror = () => reject(new Error("Failed to load Razorpay checkout"));
    document.body.appendChild(script);
  });
}

export default function PaymentQrModal({
  isOpen,
  order,
  onClose,
  onConfirmPayment,
  isConfirming,
  error
}) {
  if (!isOpen || !order) {
    return null;
  }
  const normalizedCustomQrValue = CUSTOM_QR_VALUE.trim();
  const hasCustomQrValue = normalizedCustomQrValue.length > 0;
  const hasCustomQrImage = CUSTOM_QR_IMAGE_URL.trim().length > 0;

  const canUseRazorpayCheckout =
    typeof order.razorpayOrderId === "string" &&
    order.razorpayOrderId.startsWith("order_") &&
    typeof order.razorpayKeyId === "string" &&
    order.razorpayKeyId !== "rzp_test_dummy";

  const startRazorpayCheckout = async () => {
    try {
      await loadRazorpayScript();
      const amountPaise = Math.round(Number(order.amountInr) * 100);
      const options = {
        key: order.razorpayKeyId,
        amount: amountPaise,
        currency: "INR",
        name: "MehdiAI",
        description: `Payment for ${order.planCode}`,
        order_id: order.razorpayOrderId,
        handler: (response) => onConfirmPayment?.(response),
        theme: {
          color: "#f59e0b"
        }
      };
      const razorpay = new window.Razorpay(options);
      razorpay.open();
    } catch (checkoutError) {
      onConfirmPayment?.(null, checkoutError);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 px-4">
      <div className="w-full max-w-md rounded-3xl border border-white/15 bg-charcoal p-6 shadow-glow">
        <div className="mb-3 flex items-center justify-between">
          <h3 className="text-lg font-semibold text-zinc-100">Complete Payment</h3>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg border border-white/15 px-2 py-1 text-xs text-zinc-300 transition hover:border-mehndi-pink hover:text-white"
          >
            Close
          </button>
        </div>

        <p className="mb-3 text-sm text-zinc-300">
          {canUseRazorpayCheckout
            ? "Use Razorpay Checkout for real UPI/Card payment."
            : "Demo mode is active. You can also use your own UPI QR below."}
        </p>

        {hasCustomQrValue ? (
          <div className="mb-4 flex justify-center rounded-2xl bg-white p-4">
            <QRCodeSVG value={normalizedCustomQrValue} size={220} />
          </div>
        ) : hasCustomQrImage ? (
          <div className="mb-4 flex justify-center rounded-2xl bg-white p-4">
            <img src={CUSTOM_QR_IMAGE_URL} alt="Custom payment QR" className="h-[220px] w-[220px] object-contain" />
          </div>
        ) : (
          <div className="mb-4 flex justify-center rounded-2xl bg-white p-4">
            <QRCodeSVG value={toQrPayload(order)} size={220} />
          </div>
        )}

        <div className="mb-4 rounded-xl border border-white/10 bg-night/50 p-3 text-xs text-zinc-300">
          <p>Order: {order.orderRef}</p>
          <p>Plan: {order.planCode}</p>
          <p>Amount: INR {order.amountInr}</p>
          <p>Credits on success: {order.creditsOnSuccess}</p>
        </div>

        {error ? (
          <div className="mb-3 rounded-xl border border-red-400/30 bg-red-500/10 px-3 py-2 text-xs text-red-200">
            {error}
          </div>
        ) : null}

        {canUseRazorpayCheckout ? (
          <button
            type="button"
            onClick={startRazorpayCheckout}
            disabled={isConfirming}
            className="w-full rounded-xl bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-4 py-2 text-sm font-semibold text-night transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isConfirming ? "Confirming..." : "Pay with Razorpay"}
          </button>
        ) : (
          <button
            type="button"
            onClick={() => onConfirmPayment?.()}
            disabled={isConfirming}
            className="w-full rounded-xl bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-4 py-2 text-sm font-semibold text-night transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isConfirming ? "Confirming..." : "Confirm Demo Payment"}
          </button>
        )}
      </div>
    </div>
  );
}
