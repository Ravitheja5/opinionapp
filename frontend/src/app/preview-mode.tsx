"use client";

const previewEnabled =
  process.env.NODE_ENV === "development" &&
  process.env.NEXT_PUBLIC_HONEST_MIRROR_PREVIEW_MODE === "1";

export function PreviewBanner() {
  if (!previewEnabled) return null;
  return (
    <aside className="preview-banner" role="status">
      <strong>Development Preview Mode</strong>
      <span>Sample data — no real records or payments.</span>
      <a href="/preview">Preview pages</a>
    </aside>
  );
}
