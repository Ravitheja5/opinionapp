"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";

type Dashboard = { totalResponses: number; unlockedResponses: number; freeResponses: string[] };
const previewEnabled =
  process.env.NODE_ENV === "development" &&
  process.env.NEXT_PUBLIC_HONEST_MIRROR_PREVIEW_MODE === "1";
const sampleDashboard: Dashboard = {
  totalResponses: 12,
  unlockedResponses: 1,
  freeResponses: ["You make hard conversations feel safe.", "You remember the small things."]
};

export default function Dashboard() {
  const { slug } = useParams<{ slug: string }>();
  const [data, setData] = useState<Dashboard | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    if (previewEnabled) { queueMicrotask(() => setData(sampleDashboard)); return; }
    const claim = sessionStorage.getItem(`mirror-claim-${slug}`);
    if (!claim) { queueMicrotask(()=>setError("Claim token not available in this browser.")); return; }
    fetch(`${process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080"}/api/mirrors/${slug}/dashboard`, { headers: { "X-Mirror-Claim-Token": claim } })
      .then(async response => { if (!response.ok) throw new Error(await response.text()); return response.json(); })
      .then(setData)
      .catch(error => setError(error instanceof Error ? error.message : "Unable to load dashboard"));
  }, [slug]);

  return <main><nav className="nav"><a className="brand" href="/">HONEST MIRROR</a></nav><div className="container">
    <h1 className="title">Your page</h1><p className="subtitle">Private page • {slug}</p>
    {previewEnabled && <section className="create-error"><div><span className="create-error-label">Development Preview Mode</span><p>Sample creator dashboard — no real records.</p></div></section>}
    {error && <div className="notice">{error}</div>}
    {data && <div className="grid">
      <article className="card"><div className="stat">{data.totalResponses}</div><h2>Friends&apos; answers</h2>{data.freeResponses.map((response,index)=><p key={index}>“{response}”</p>)}</article>
      <article className="card"><h2>{data.unlockedResponses === data.totalResponses ? "All answers are open" : "More answers are hidden"}</h2><p>Pay ₹99 once to see all friends&apos; answers and your year in review.</p><a className="button" href={`/unlock/${slug}`}>See all your answers</a></article>
    </div>}
  </div></main>;
}
