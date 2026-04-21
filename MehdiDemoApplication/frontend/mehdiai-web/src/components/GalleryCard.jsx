export default function GalleryCard({ imageUrl, createdAt, prompt, style, area, complexity }) {
  return (
    <article className="rounded-2xl border border-white/10 bg-night/60 p-3 transition hover:-translate-y-1 hover:border-mehndi-gold/50">
      <img src={imageUrl} alt="Gallery mehndi" className="mb-3 h-52 w-full rounded-xl object-cover" />
      <div className="mb-3 flex flex-wrap gap-2">
        {style ? <span className="rounded-full border border-mehndi-gold/30 bg-mehndi-gold/10 px-2 py-1 text-xs text-mehndi-gold">{style}</span> : null}
        {area ? <span className="rounded-full border border-white/10 px-2 py-1 text-xs text-zinc-300">{area}</span> : null}
        {complexity ? (
          <span className="rounded-full border border-mehndi-pink/40 bg-mehndi-pink/10 px-2 py-1 text-xs text-zinc-100">{complexity}</span>
        ) : null}
      </div>
      {prompt ? <p className="mb-3 line-clamp-2 text-sm text-zinc-300">{prompt}</p> : null}
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs text-zinc-400">{createdAt ? new Date(createdAt).toLocaleString() : "Unknown date"}</span>
        <a
          href={imageUrl}
          download={`mehdiai-gallery-${Date.now()}.png`}
          className="rounded-lg border border-mehndi-gold/50 px-3 py-1 text-xs text-mehndi-gold transition hover:border-mehndi-pink hover:text-mehndi-pink"
        >
          Download
        </a>
      </div>
    </article>
  );
}
