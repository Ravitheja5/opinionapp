import { notFound } from "next/navigation";

export default function PreviewIndex() {
  if (process.env.NODE_ENV !== "development" || process.env.NEXT_PUBLIC_HONEST_MIRROR_PREVIEW_MODE !== "1") notFound();
  const pages = [
    ["Homepage","/"],
    ["Create a page","/create"],
    ["Share page & friend answers","/m/sample-mirror"],
    ["My page","/dashboard/sample-mirror"],
    ["See all answers","/unlock/sample-mirror"],
    ["Your year in review","/wrapped/sample-mirror"],
  ];
  return (
    <main className="container">
      <h1 className="title">Development Preview Mode</h1>
      <p className="subtitle">Sample-only navigation. No backend records or payments are created.</p>
      <div className="grid">
        {pages.map(([label,href])=><a className="card" href={href} key={href}><h2>{label}</h2><p>Open preview →</p></a>)}
      </div>
    </main>
  );
}
