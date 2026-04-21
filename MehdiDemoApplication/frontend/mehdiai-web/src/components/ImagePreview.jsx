export default function ImagePreview({ imageUrl, createdAt, title = "Generated Preview" }) {
  if (!imageUrl) {
    return (
      <div className="rounded-3xl border border-white/10 bg-charcoal/60 p-8 text-center text-zinc-400">
        Generated image will appear here.
      </div>
    );
  }

  return (
    <section className="rounded-3xl border border-white/10 bg-charcoal/70 p-5 shadow-glow">
      <div className="mb-3 flex items-center justify-between gap-4">
        <h3 className="font-semibold text-zinc-100">{title}</h3>
        {createdAt ? <span className="text-xs text-zinc-400">{new Date(createdAt).toLocaleString()}</span> : null}
      </div>
      <img src={imageUrl} alt="Generated Mehndi" className="h-auto w-full rounded-2xl border border-white/10 object-cover" />
      <a
        href={imageUrl}
        download={`mehdiai-${Date.now()}.png`}
        className="mt-4 inline-flex rounded-xl border border-mehndi-gold/50 px-4 py-2 text-sm font-medium text-mehndi-gold transition hover:border-mehndi-pink hover:text-mehndi-pink"
      >
        Download Image
      </a>
    </section>
  );
}
