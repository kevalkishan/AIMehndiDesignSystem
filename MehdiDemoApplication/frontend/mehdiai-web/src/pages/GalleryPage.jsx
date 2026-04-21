import { useEffect, useState } from "react";
import Navbar from "../components/Navbar";
import Gallery from "../components/Gallery";
import { api } from "../lib/api";
import { useAuth } from "../context/AuthContext";

function normalizeHistoryItem(item, index) {
  return {
    id: item.id || `gallery-${index}`,
    prompt: item.prompt || "",
    style: item.style || "",
    area: item.area || "",
    complexity: item.complexity || "",
    imageUrl: item.imageUrl || item.url || "",
    createdAt: item.createdAt || item.dateCreated || ""
  };
}

export default function GalleryPage() {
  const { token } = useAuth();
  const [items, setItems] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");
  const [sortOrder, setSortOrder] = useState("newest");
  const [styleFilter, setStyleFilter] = useState("All styles");
  const [complexityFilter, setComplexityFilter] = useState("All complexity");
  const [searchTerm, setSearchTerm] = useState("");

  useEffect(() => {
    let mounted = true;
    const loadHistory = async () => {
      setIsLoading(true);
      setError("");
      try {
        const payload = await api.getUserHistory(token);
        if (!mounted) {
          return;
        }
        const normalized = (Array.isArray(payload) ? payload : payload.items || []).map(normalizeHistoryItem);
        setItems(normalized);
      } catch (apiError) {
        if (mounted) {
          setError(apiError.message || "Unable to load gallery");
        }
      } finally {
        if (mounted) {
          setIsLoading(false);
        }
      }
    };

    loadHistory();
    return () => {
      mounted = false;
    };
  }, [token]);

  const styleOptions = ["All styles", ...new Set(items.map((item) => item.style).filter(Boolean))];
  const complexityOptions = ["All complexity", ...new Set(items.map((item) => item.complexity).filter(Boolean))];

  const filteredItems = items
    .filter((item) => (styleFilter === "All styles" ? true : item.style === styleFilter))
    .filter((item) => (complexityFilter === "All complexity" ? true : item.complexity === complexityFilter))
    .filter((item) => {
      if (!searchTerm.trim()) {
        return true;
      }
      const haystack = `${item.prompt} ${item.style} ${item.area} ${item.complexity}`.toLowerCase();
      return haystack.includes(searchTerm.trim().toLowerCase());
    })
    .sort((left, right) => {
      const leftTime = left.createdAt ? new Date(left.createdAt).getTime() : 0;
      const rightTime = right.createdAt ? new Date(right.createdAt).getTime() : 0;
      return sortOrder === "oldest" ? leftTime - rightTime : rightTime - leftTime;
    });

  return (
    <div className="min-h-screen bg-mehndi-radial text-zinc-100">
      <Navbar />
      <main className="mx-auto max-w-7xl px-5 py-10">
        <section className="mb-8 flex flex-col gap-4 rounded-3xl border border-white/10 bg-charcoal/65 p-6 lg:flex-row lg:items-end lg:justify-between">
          <div>
            <p className="mb-2 text-xs uppercase tracking-[0.25em] text-zinc-400">Your Archive</p>
            <h1 className="font-['Cormorant_Garamond'] text-5xl font-bold text-mehndi-gold">Gallery</h1>
            <p className="mt-2 max-w-2xl text-sm text-zinc-300">
              Browse every saved design with quick filters by style, complexity, and creation date.
            </p>
          </div>
          <div className="rounded-2xl border border-white/10 bg-night/70 px-4 py-3 text-sm text-zinc-300">
            {filteredItems.length} design{filteredItems.length === 1 ? "" : "s"} visible
          </div>
        </section>

        <section className="mb-6 grid gap-3 rounded-3xl border border-white/10 bg-charcoal/60 p-5 md:grid-cols-2 xl:grid-cols-4">
          <label className="block text-sm text-zinc-300">
            Search design
            <input
              type="text"
              value={searchTerm}
              onChange={(event) => setSearchTerm(event.target.value)}
              placeholder="Prompt, style, area..."
              className="mt-2 w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm text-zinc-100 outline-none focus:border-mehndi-pink/60"
            />
          </label>

          <label className="block text-sm text-zinc-300">
            Sort by date
            <select
              value={sortOrder}
              onChange={(event) => setSortOrder(event.target.value)}
              className="mt-2 w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm text-zinc-100 outline-none focus:border-mehndi-pink/60"
            >
              <option value="newest">Newest first</option>
              <option value="oldest">Oldest first</option>
            </select>
          </label>

          <label className="block text-sm text-zinc-300">
            Filter by style
            <select
              value={styleFilter}
              onChange={(event) => setStyleFilter(event.target.value)}
              className="mt-2 w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm text-zinc-100 outline-none focus:border-mehndi-pink/60"
            >
              {styleOptions.map((option) => (
                <option key={option} value={option}>
                  {option}
                </option>
              ))}
            </select>
          </label>

          <label className="block text-sm text-zinc-300">
            Filter by complexity
            <select
              value={complexityFilter}
              onChange={(event) => setComplexityFilter(event.target.value)}
              className="mt-2 w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm text-zinc-100 outline-none focus:border-mehndi-pink/60"
            >
              {complexityOptions.map((option) => (
                <option key={option} value={option}>
                  {option}
                </option>
              ))}
            </select>
          </label>
        </section>

        {error ? (
          <div className="mb-6 rounded-xl border border-red-400/30 bg-red-500/10 px-4 py-3 text-sm text-red-200">{error}</div>
        ) : null}

        <Gallery
          items={filteredItems}
          isLoading={isLoading}
          emptyMessage="No designs match the current filters."
        />
      </main>
    </div>
  );
}
