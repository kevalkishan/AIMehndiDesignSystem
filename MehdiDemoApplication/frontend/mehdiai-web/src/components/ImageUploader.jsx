import { useRef, useState } from "react";

const fallbackOptions = {
  styles: ["Floral", "Arabic", "Bridal", "Minimalist", "Traditional", "Custom"],
  areas: ["Full Hands", "Half Hands", "Back Hand", "Feet"],
  complexities: ["Simple", "Medium", "Heavy"]
};

export default function ImageUploader({ onGenerate, isGenerating, ctaLabel = "Generate", options }) {
  const inputRef = useRef(null);
  const [prompt, setPrompt] = useState("");
  const [file, setFile] = useState(null);
  const [dragActive, setDragActive] = useState(false);
  const [style, setStyle] = useState("Bridal");
  const [area, setArea] = useState("Half Hands");
  const [complexity, setComplexity] = useState("Medium");

  const mergedOptions = {
    styles: options?.styles?.length ? options.styles : fallbackOptions.styles,
    areas: options?.areas?.length ? options.areas : fallbackOptions.areas,
    complexities: options?.complexities?.length ? options.complexities : fallbackOptions.complexities
  };

  const onFileChange = (nextFile) => {
    if (!nextFile) {
      return;
    }
    setFile(nextFile);
  };

  const handleGenerate = () => {
    onGenerate?.({
      prompt: prompt.trim(),
      style,
      area,
      complexity,
      imageFile: file
    });
  };

  return (
    <section className="rounded-3xl border border-white/10 bg-charcoal/70 p-5 shadow-glow backdrop-blur-sm">
      <div className="mb-4">
        <label className="mb-2 block text-sm font-semibold text-mehndi-ink">Design Prompt</label>
        <textarea
          value={prompt}
          onChange={(event) => setPrompt(event.target.value)}
          placeholder="Example: Minimal floral engagement mehndi with names Aditya and Anjali"
          className="h-28 w-full rounded-2xl border border-white/15 bg-night/60 p-3 text-sm text-zinc-100 outline-none transition focus:border-mehndi-pink/70 focus:ring-2 focus:ring-mehndi-pink/20"
        />
      </div>

      <div className="mb-4 grid gap-3 sm:grid-cols-3">
        <div>
          <label className="mb-2 block text-xs font-semibold uppercase tracking-wider text-zinc-400">Style</label>
          <select
            value={style}
            onChange={(event) => setStyle(event.target.value)}
            className="w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm text-zinc-100 outline-none focus:border-mehndi-pink/70"
          >
            {mergedOptions.styles.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="mb-2 block text-xs font-semibold uppercase tracking-wider text-zinc-400">Area</label>
          <select
            value={area}
            onChange={(event) => setArea(event.target.value)}
            className="w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm text-zinc-100 outline-none focus:border-mehndi-pink/70"
          >
            {mergedOptions.areas.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="mb-2 block text-xs font-semibold uppercase tracking-wider text-zinc-400">Complexity</label>
          <select
            value={complexity}
            onChange={(event) => setComplexity(event.target.value)}
            className="w-full rounded-xl border border-white/15 bg-night/60 px-3 py-2 text-sm text-zinc-100 outline-none focus:border-mehndi-pink/70"
          >
            {mergedOptions.complexities.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div
        role="button"
        tabIndex={0}
        onClick={() => inputRef.current?.click()}
        onDragOver={(event) => {
          event.preventDefault();
          setDragActive(true);
        }}
        onDragLeave={() => setDragActive(false)}
        onDrop={(event) => {
          event.preventDefault();
          setDragActive(false);
          onFileChange(event.dataTransfer.files?.[0]);
        }}
        className={`mb-4 cursor-pointer rounded-2xl border border-dashed p-6 text-center transition ${
          dragActive
            ? "border-mehndi-pink bg-mehndi-pink/10"
            : "border-white/20 bg-night/50 hover:border-mehndi-gold/60"
        }`}
      >
        <p className="text-sm text-zinc-300">
          {file ? `Selected image: ${file.name}` : "Optional: Drop reference hand image here or click to upload"}
        </p>
      </div>

      <input
        ref={inputRef}
        type="file"
        accept="image/*"
        className="hidden"
        onChange={(event) => onFileChange(event.target.files?.[0])}
      />

      <button
        type="button"
        onClick={handleGenerate}
        disabled={isGenerating}
        className="w-full rounded-2xl bg-gradient-to-r from-mehndi-pink to-mehndi-gold px-4 py-3 text-sm font-semibold text-night transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {isGenerating ? "Generating..." : ctaLabel}
      </button>
    </section>
  );
}
