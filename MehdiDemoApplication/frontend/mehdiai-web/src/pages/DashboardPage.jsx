import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import Navbar from "../components/Navbar";
import ImageUploader from "../components/ImageUploader";
import ImagePreview from "../components/ImagePreview";
import { api } from "../lib/api";
import { useAuth } from "../context/AuthContext";

export default function DashboardPage() {
  const { token } = useAuth();
  const [isGenerating, setIsGenerating] = useState(false);
  const [generated, setGenerated] = useState(null);
  const [profile, setProfile] = useState(null);
  const [designOptions, setDesignOptions] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let mounted = true;
    const loadProfile = async () => {
      try {
        const profileResponse = await api.getProfile(token);
        if (!mounted) {
          return;
        }
        setProfile(profileResponse);
      } catch (apiError) {
        if (mounted) {
          setError(apiError.message || "Unable to load dashboard data");
        }
      }
    };
    loadProfile();
    return () => {
      mounted = false;
    };
  }, [token]);

  useEffect(() => {
    let mounted = true;
    const loadOptions = async () => {
      try {
        const options = await api.getDesignOptions();
        if (mounted) {
          setDesignOptions(options);
        }
      } catch {
        if (mounted) {
          setDesignOptions(null);
        }
      }
    };
    loadOptions();
    return () => {
      mounted = false;
    };
  }, []);

  const handleGenerate = async (payload) => {
    setIsGenerating(true);
    setError("");
    try {
      const response = await api.generateUserImage(payload, token);
      const nextItem = {
        id: response.id || Date.now(),
        prompt: response.prompt || payload.prompt,
        style: response.style || payload.style,
        area: response.area || payload.area,
        complexity: response.complexity || payload.complexity,
        imageUrl: response.imageUrl,
        createdAt: response.createdAt || new Date().toISOString()
      };
      setGenerated(nextItem);
      setProfile((current) => {
        if (!current || typeof current.credits !== "number") {
          return current;
        }
        return {
          ...current,
          credits: Math.max(current.credits - 1, 0)
        };
      });
    } catch (apiError) {
      setError(apiError.message || "Image generation failed");
    } finally {
      setIsGenerating(false);
    }
  };

  return (
    <div className="min-h-screen bg-mehndi-radial text-zinc-100">
      <Navbar />
      <main className="mx-auto max-w-7xl px-5 py-10">
        <section className="mb-8 flex flex-col gap-3 rounded-3xl border border-white/10 bg-charcoal/65 p-6 md:flex-row md:items-end md:justify-between">
          <div>
            <h1 className="font-['Cormorant_Garamond'] text-4xl font-bold text-mehndi-gold">Dashboard</h1>
            <p className="text-sm text-zinc-300">Generate new mehndi concepts here, then open Gallery to browse your saved designs.</p>
          </div>
          <div className="flex flex-col gap-3 sm:flex-row">
            <div className="rounded-2xl border border-white/10 bg-night/70 px-4 py-3 text-sm">
              <p className="text-zinc-400">Active Plan</p>
              <p className="font-semibold text-zinc-100">
                {typeof profile?.credits === "number" ? `${profile.credits} Credits` : "Free"}
              </p>
            </div>
            <Link
              to="/gallery"
              className="inline-flex items-center justify-center rounded-2xl border border-mehndi-gold/50 px-4 py-3 text-sm text-mehndi-gold transition hover:border-mehndi-pink hover:text-mehndi-pink"
            >
              Open Gallery
            </Link>
          </div>
        </section>

        <section className="mb-8 grid gap-5 lg:grid-cols-2">
          <ImageUploader
            onGenerate={handleGenerate}
            isGenerating={isGenerating}
            ctaLabel="Generate Image"
            options={designOptions}
          />
          <ImagePreview imageUrl={generated?.imageUrl} createdAt={generated?.createdAt} title="Latest Output" />
        </section>

        {error ? (
          <div className="mb-6 rounded-xl border border-red-400/30 bg-red-500/10 px-4 py-3 text-sm text-red-200">{error}</div>
        ) : null}

        <section className="flex items-center justify-between rounded-3xl border border-white/10 bg-charcoal/55 p-5">
          <div>
            <h2 className="text-2xl font-semibold text-zinc-100">Need more credits?</h2>
            <p className="text-sm text-zinc-300">Manage your subscription or top up before your next design session.</p>
          </div>
          <Link
            to="/subscription"
            className="rounded-xl border border-mehndi-gold/50 px-4 py-2 text-sm text-mehndi-gold transition hover:border-mehndi-pink hover:text-mehndi-pink"
          >
            Manage Subscription
          </Link>
        </section>
      </main>
    </div>
  );
}
