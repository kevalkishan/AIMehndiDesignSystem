import { useEffect, useState } from "react";
import Navbar from "../components/Navbar";
import SubscriptionPlans from "../components/SubscriptionPlans";
import { api } from "../lib/api";
import { useAuth } from "../context/AuthContext";

function mapApiPlans(payload) {
  if (Array.isArray(payload)) {
    return payload
      .filter((plan) => plan.planType === "SUBSCRIPTION")
      .map((plan) => ({
        id: plan.code || plan.id || plan.name,
        code: plan.code || plan.id || plan.name,
        name: plan.displayName || plan.name,
        price: plan.price || (plan.priceInr ? `INR ${plan.priceInr}` : "Contact"),
        features:
          plan.features ||
          [
            `${plan.creditsPerCycle || "Flexible"} generations`,
            plan.priority ? "Priority queue" : "Standard queue"
          ]
      }));
  }
  return [];
}

export default function SubscriptionPage() {
  const { token } = useAuth();
  const [plans, setPlans] = useState([]);
  const [successMessage, setSuccessMessage] = useState("");
  const [isCreatingOrder, setIsCreatingOrder] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let mounted = true;
    const loadPlans = async () => {
      try {
        const payload = await api.getPublicPlans();
        if (mounted) {
          const mapped = mapApiPlans(payload);
          setPlans(mapped);
        }
      } catch (apiError) {
        if (mounted) {
          setError(apiError.message || "Failed to fetch subscription plans");
        }
      }
    };
    loadPlans();
    return () => {
      mounted = false;
    };
  }, [token]);

  const handleSubscribe = async (plan) => {
    const planCode = plan.code || plan.id;
    if (!planCode) {
      setError("Invalid plan selected");
      return;
    }

    setError("");
    setSuccessMessage("");
    setIsCreatingOrder(true);
    try {
      const order = await api.createSubscriptionOrder(planCode, token);
      const response = await api.confirmUserPayment(token, {
        orderRef: order.orderRef,
        razorpayPaymentId: `demo_sub_${Date.now()}`
      });
      setSuccessMessage(`Subscription activated. Credits balance: ${response.creditsBalance}`);
    } catch (apiError) {
      setError(apiError.message || "Unable to activate subscription");
    } finally {
      setIsCreatingOrder(false);
    }
  };

  return (
    <div className="min-h-screen bg-mehndi-radial text-zinc-100">
      <Navbar />
      <main className="mx-auto max-w-7xl px-5 py-10">
        <section className="mb-8 text-center">
          <h1 className="mb-2 font-['Cormorant_Garamond'] text-5xl font-bold text-mehndi-gold">Subscription Plans</h1>
          <p className="text-zinc-300">Choose the best tier for your mehndi generation needs.</p>
        </section>

        {error ? (
          <div className="mb-5 rounded-xl border border-red-400/30 bg-red-500/10 px-4 py-3 text-sm text-red-200">{error}</div>
        ) : null}
        {successMessage ? (
          <div className="mb-5 rounded-xl border border-emerald-400/30 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-200">
            {successMessage}
          </div>
        ) : null}

        <SubscriptionPlans plans={plans} onSubscribe={handleSubscribe} />
        {isCreatingOrder ? <p className="mt-4 text-center text-sm text-zinc-300">Activating plan...</p> : null}
      </main>

    </div>
  );
}
