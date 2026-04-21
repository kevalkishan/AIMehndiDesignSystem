import GalleryCard from "./GalleryCard";

export default function Gallery({ items = [], isLoading, emptyMessage = "No generated images yet." }) {
  if (isLoading) {
    return (
      <div className="rounded-3xl border border-white/10 bg-charcoal/60 p-8 text-center text-zinc-300">
        Loading gallery...
      </div>
    );
  }

  if (!items.length) {
    return (
      <div className="rounded-3xl border border-white/10 bg-charcoal/60 p-8 text-center text-zinc-400">
        {emptyMessage}
      </div>
    );
  }

  return (
    <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {items.map((item, index) => (
        <GalleryCard
          key={item.id || `${item.imageUrl}-${index}`}
          imageUrl={item.imageUrl || item.url}
          createdAt={item.createdAt || item.dateCreated}
          prompt={item.prompt}
          style={item.style}
          area={item.area}
          complexity={item.complexity}
        />
      ))}
    </section>
  );
}
