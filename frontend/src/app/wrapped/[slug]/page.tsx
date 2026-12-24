"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";

type Dashboard={totalResponses:number;unlockedResponses:number;freeResponses:string[]};
const previewEnabled =
  process.env.NODE_ENV === "development" &&
  process.env.NEXT_PUBLIC_HONEST_MIRROR_PREVIEW_MODE === "1";
const sampleData:Dashboard={totalResponses:12,unlockedResponses:12,freeResponses:["Thoughtful","Warm","Reliable","Brave"]};
export default function Wrapped(){
 const {slug}=useParams<{slug:string}>(); const [data,setData]=useState<Dashboard|null>(null); const [error,setError]=useState("");
 useEffect(()=>{
  if(previewEnabled){queueMicrotask(()=>setData(sampleData));return;}
  const claim=sessionStorage.getItem(`mirror-claim-${slug}`);
  if(!claim){queueMicrotask(()=>setError("Claim token not available in this browser."));return;}
  fetch(`${process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080"}/api/mirrors/${slug}/dashboard`,{headers:{"X-Mirror-Claim-Token":claim}}).then(async r=>{if(!r.ok)throw new Error(await r.text());return r.json();}).then(setData).catch(e=>setError(e instanceof Error?e.message:"Unable to load Wrapped"));
 },[slug]);
 if(error)return <main><div className="container notice">{error}</div></main>;
 if(!data)return <main><div className="container">Loading your year in review…</div></main>;
 if(data.unlockedResponses!==data.totalResponses)return <main><div className="container notice">You have not opened all answers yet.</div></main>;
 return <main><div className="container">{previewEnabled&&<section className="create-error"><div><span className="create-error-label">Development Preview Mode</span><p>Sample year in review and 9:16 share card.</p></div></section>}<h1 className="title">Your year in review</h1><p className="subtitle">{previewEnabled?"Sample page":"Honest Mirror"}</p><div className="card"><h2>{data.totalResponses} friend answers</h2>{data.freeResponses.map((response,index)=><p key={index}>“{response}”</p>)}</div><div className="card" style={{marginTop:"16px",aspectRatio:"9/16",maxHeight:"720px",display:"grid",placeItems:"center",textAlign:"center"}}><div><p>HONEST MIRROR</p><h2>Your year in review</h2><p>{data.totalResponses} honest answers</p></div></div><button className="button" onClick={()=>window.print()}>Print / save 9:16 card</button></div></main>;
}
