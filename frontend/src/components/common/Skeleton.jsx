export function SkeletonCard({ className = '' }) {
  return (
    <div
      className={`animate-pulse rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-5 ${className}`}
    >
      <div className="h-3 w-24 rounded bg-zinc-200 dark:bg-zinc-800" />
      <div className="mt-3 h-7 w-16 rounded bg-zinc-200 dark:bg-zinc-800" />
    </div>
  );
}

export function SkeletonRows({ rows = 4 }) {
  return (
    <div className="space-y-3 animate-pulse">
      {Array.from({ length: rows }).map((_, i) => (
        <div key={i} className="h-12 rounded-lg bg-zinc-200/70 dark:bg-zinc-800/70" />
      ))}
    </div>
  );
}
