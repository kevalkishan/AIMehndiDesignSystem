const fallbackPlans = [
  {
    id: "free",
    name: "Free",
    price: "$0",
    features: ["Limited generations", "Basic quality", "Community support"]
  },
  {
    id: "pro",
    name: "Pro",
    price: "$19/mo",
    features: ["More generations", "HD outputs", "Priority queue"]
  },
  {
    id: "premium",
    name: "Premium",
    price: "$49/mo",
    features: ["Unlimited generations", "Highest quality", "Early feature access"]
  }
];

export default function SubscriptionPlans({ plans = [], onSubscribe, allowFallback = false, actionLabel = "Subscribe" }) {
  const visiblePlans = plans.length ? plans : allowFallback ? fallbackPlans : [];

  if (!visiblePlans.length) {
    return (
      <div className="rounded-2xl border border-white/10 bg-charcoal/60 p-6 text-center text-sm text-zinc-300">
        No active subscription plans available right now.
      </div>
    );
  }

  return (
    <section className="grid grid-cols-1 gap-4 md:grid-cols-3">
      {visiblePlans.map((plan) => (
        <article
          key={plan.id || plan.code || plan.name}
          className="rounded-3xl border border-white/10 bg-charcoal/70 p-5 transition hover:-translate-y-1 hover:border-mehndi-pink/60"
        >
          <h3 className="mb-2 text-xl font-semibold text-zinc-100">{plan.name || plan.displayName}</h3>
          <p className="mb-4 text-2xl font-bold text-mehndi-gold">{plan.price || plan.priceLabel || "Contact"}</p>
          <ul className="mb-5 space-y-2 text-sm text-zinc-300">
            {(plan.features || []).map((feature) => (
              <li key={feature}>- {feature}</li>
            ))}
          </ul>
          <button
            type="button"
            onClick={() => onSubscribe?.(plan)}
            className="w-full rounded-xl bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-4 py-2 text-sm font-semibold text-night transition hover:opacity-90"
          >
            {actionLabel}
          </button>
        </article>
      ))}
    </section>
  );
}
