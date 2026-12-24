"use client";

import { useEffect,useState } from "react";

type PrivateDashboard={unlocked:boolean;answers:string[]};

export default function PrivateDashboardPage(){
 const [data,setData]=useState<PrivateDashboard|null>(null);
 const [error,setError]=useState("");
 useEffect(()=>{
  const value=window.location.hash.startsWith("#")?window.location.hash.slice(1):"";
  if(!value){queueMicrotask(()=>setError("This private link is missing its access code."));return;}
  const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
  fetch(`${base}/api/private/dashboard`,{headers:{Authorization:`Bearer ${value}`}})
   .then(async r=>{if(!r.ok)throw new Error(r.status===401||r.status===403?"This private link is not valid.":"Unable to open this private link.");return r.json() as Promise<PrivateDashboard>})
   .then(setData).catch(e=>setError(e instanceof Error?e.message:"Unable to open this private link."));
 },[]);
 return <main><div className="container"><h1 className="title">My private dashboard</h1>{error&&<div className="notice">{error}</div>}{data&&!data.unlocked&&<div className="notice">Payment is not unlocked for this private link.</div>} {data&&data.unlocked&&<><div className="card"><h2>All friends&apos; answers</h2>{data.answers.length?data.answers.map((answer,index)=><p key={index}>“{answer}”</p>):<p>No answers yet.</p>}</div><div className="card" style={{marginTop:16}}><h2>Your year in review</h2><p>{data.answers.length} submitted answers</p></div></>}</div></main>;
}
