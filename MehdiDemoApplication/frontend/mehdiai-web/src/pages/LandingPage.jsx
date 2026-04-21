import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Navbar from "../components/Navbar";
import ImageUploader from "../components/ImageUploader";
import ImagePreview from "../components/ImagePreview";
import Gallery from "../components/Gallery";
import SubscriptionPlans from "../components/SubscriptionPlans";
import { api } from "../lib/api";
import { useAuth } from "../context/AuthContext";

const guestSampleItems = [
  {
    id: "sample-1",
    prompt: "Bridal floral composition with layered fingertips and dense detailing",
    style: "Bridal",
    area: "Full Hands",
    complexity: "Heavy",
    imageUrl: "/sampleimage1.png",
    createdAt: "2026-03-12T10:30:00"
  },
  {
    id: "sample-2",
    prompt: "Arabic flow with bold negative space and trailing paisley curves",
    style: "Arabic",
    area: "Back Hand",
    complexity: "Medium",
    imageUrl: "/SampleImage2.png",
    createdAt: "2026-03-09T17:10:00"
  },
  {
    id: "sample-3",
    prompt: "Minimal floral engagement look with crisp linework and open spacing",
    style: "Minimalist",
    area: "Half Hands",
    complexity: "Simple",
    imageUrl: "/SAMPLEimage3.png",
    createdAt: "2026-03-04T14:20:00"
  }
];

function mapPublicPlans(payload) {
  if (!Array.isArray(payload)) {
    return [];
  }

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

export default function LandingPage() {
  const navigate = useNavigate();
  const { token, isAuthenticated } = useAuth();
  const [isGenerating, setIsGenerating] = useState(false);
  const [generated, setGenerated] = useState(null);
  const [error, setError] = useState("");
  const [profile, setProfile] = useState(null);
  const [designOptions, setDesignOptions] = useState(null);
  const [publicPlans, setPublicPlans] = useState([]);

  useEffect(() => {
    let mounted = true;
    const loadOptions = async () => {
      try {
        const [options, plans] = await Promise.all([
          api.getDesignOptions(),
          api.getPublicPlans()
        ]);
        if (mounted) {
          setDesignOptions(options);
          setPublicPlans(mapPublicPlans(plans));
        }
      } catch {
        if (mounted) {
          setDesignOptions(null);
          setPublicPlans([]);
        }
      }
    };
    loadOptions();
    return () => {
      mounted = false;
    };
  }, []);

  useEffect(() => {
    let mounted = true;

    if (!isAuthenticated) {
      setProfile(null);
      return () => {
        mounted = false;
      };
    }

    const loadProfile = async () => {
      try {
        const payload = await api.getProfile(token);
        if (mounted) {
          setProfile(payload);
        }
      } catch {
        if (mounted) {
          setProfile(null);
        }
      }
    };

    loadProfile();
    return () => {
      mounted = false;
    };
  }, [isAuthenticated, token]);

  const handleGenerate = async (payload) => {
    setIsGenerating(true);
    setError("");
    try {
      if (isAuthenticated) {
        const response = await api.generateUserImage(payload, token);
        setGenerated({
          imageUrl: response.imageUrl,
          createdAt: response.createdAt || new Date().toISOString()
        });
        setProfile((current) => {
          if (!current || typeof current.credits !== "number") {
            return current;
          }
          return {
            ...current,
            credits: Math.max(current.credits - 1, 0)
          };
        });
        return;
      }

      const order = await api.createGuestOrder(1);
      await api.confirmPayment({
        orderRef: order.orderRef,
        razorpayPaymentId: `demo_guest_${Date.now()}`
      });
      const response = await api.generateGuestImage(payload);
      setGenerated({
        imageUrl: response.imageUrl,
        createdAt: response.createdAt || new Date().toISOString()
      });
    } catch (apiError) {
      setError(apiError.message || "Failed to generate image");
    } finally {
      setIsGenerating(false);
    }
  };

  const handleGuestPlanSelect = () => {
    navigate("/register");
  };

  return (
    <div className="min-h-screen bg-mehndi-radial text-zinc-100">
      <Navbar />

      <main className="mx-auto max-w-7xl px-5 pb-12 pt-12">
        <section className="mb-10 text-center">
          <h1 className="mx-auto mb-4 max-w-4xl font-['Cormorant_Garamond'] text-5xl font-bold leading-tight text-zinc-100 md:text-6xl">
            Create Beautiful AI Mehndi Designs Instantly
          </h1>
          <p className="mx-auto max-w-2xl text-sm text-zinc-300 md:text-base">
            Upload your hand reference, describe your style, and generate custom mehndi design previews in seconds.
          </p>
        </section>

        {isAuthenticated ? (
          <section className="mb-8 flex flex-col gap-3 rounded-3xl border border-white/10 bg-charcoal/65 p-6 md:flex-row md:items-end md:justify-between">
            <div>
              <h2 className="font-['Cormorant_Garamond'] text-4xl font-bold text-mehndi-gold">Your Workspace</h2>
              <p className="text-sm text-zinc-300">Create new mehndi designs here, view your saved gallery, and keep track of your credits.</p>
            </div>
            <div className="flex flex-col gap-3 sm:flex-row">
              <div className="rounded-2xl border border-white/10 bg-night/70 px-4 py-3 text-sm">
                <p className="text-zinc-400">Available Credits</p>
                <p className="font-semibold text-zinc-100">
                  {typeof profile?.credits === "number" ? `${profile.credits} Credits` : "Loading..."}
                </p>
              </div>
              <Link
                to="/gallery"
                className="inline-flex items-center justify-center rounded-2xl border border-mehndi-gold/50 px-4 py-3 text-sm text-mehndi-gold transition hover:border-mehndi-pink hover:text-mehndi-pink"
              >
                Open Gallery
              </Link>
              <Link
                to="/subscription"
                className="inline-flex items-center justify-center rounded-2xl border border-mehndi-gold/50 px-4 py-3 text-sm text-mehndi-gold transition hover:border-mehndi-pink hover:text-mehndi-pink"
              >
                Manage Subscription
              </Link>
            </div>
          </section>
        ) : null}

        <section className="grid gap-5 lg:grid-cols-2">
          <ImageUploader
            onGenerate={handleGenerate}
            isGenerating={isGenerating}
            ctaLabel="Generate"
            options={designOptions}
          />
          <ImagePreview imageUrl={generated?.imageUrl} createdAt={generated?.createdAt} />
        </section>

        {error ? (
          <div className="mt-4 rounded-2xl border border-red-400/30 bg-red-500/10 px-4 py-3 text-sm text-red-200">{error}</div>
        ) : null}

        {!isAuthenticated ? (
          <>
            <section className="mt-10 rounded-3xl border border-white/10 bg-charcoal/60 p-6">
              <div className="mb-6 flex flex-col gap-3 md:flex-row md:items-end md:justify-between">
                <div>
                  <h2 className="font-['Cormorant_Garamond'] text-4xl font-bold text-mehndi-gold">See What MehdiAI Can Create</h2>
                  <p className="text-sm text-zinc-300">
                    Explore a few sample mehndi designs before you create your account.
                  </p>
                </div>
                <Link
                  to="/register"
                  className="inline-flex items-center justify-center rounded-xl border border-mehndi-gold/50 px-4 py-2 text-sm text-mehndi-gold transition hover:border-mehndi-pink hover:text-mehndi-pink"
                >
                  Create Account
                </Link>
              </div>
              <Gallery items={guestSampleItems} isLoading={false} />
            </section>

            <section className="mt-10 rounded-3xl border border-white/10 bg-charcoal/60 p-6">
              <div className="mb-6 text-center">
                <h2 className="font-['Cormorant_Garamond'] text-4xl font-bold text-mehndi-gold">Subscription Features</h2>
                <p className="mx-auto max-w-2xl text-sm text-zinc-300">
                  Register to unlock subscription plans, more credits, and a saved gallery of your generated designs.
                </p>
              </div>
              <SubscriptionPlans
                plans={publicPlans}
                onSubscribe={handleGuestPlanSelect}
                allowFallback
                actionLabel="Get Started"
              />
            </section>
          </>
        ) : null}

        {isAuthenticated ? (
          <section className="mt-6 flex items-center justify-between rounded-3xl border border-white/10 bg-charcoal/55 p-5">
            <div>
              <h2 className="text-2xl font-semibold text-zinc-100">Need more credits?</h2>
              <p className="text-sm text-zinc-300">Open your subscription page before the next generation run.</p>
            </div>
            <Link
              to="/subscription"
              className="rounded-xl border border-mehndi-gold/50 px-4 py-2 text-sm text-mehndi-gold transition hover:border-mehndi-pink hover:text-mehndi-pink"
            >
              Manage Subscription
            </Link>
          </section>
        ) : null}
      </main>

    </div>
  );
}
