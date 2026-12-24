"use client";

import { useEffect, useState } from "react";

export default function Admin() {
  const [data,setData]=useState<Record<string,number>|null>(null);
  const [error,setError]=useState("");
  useEffect(()=>{
    fetch(`${process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080"}/api/admin/monitoring`)
      .then(async response=>{
        if(!response.ok) throw new Error(response.status===401?"Authentication required":await response.text());
        return response.json();
      })
      .then(setData)
      .catch(cause=>setError(cause instanceof Error?cause.message:"Unable to load monitoring"));
  },[]);
  return (
    <main><div className="container">
      <h1 className="title">Monitoring</h1><p className="subtitle">Restricted operations console</p>
      {error&&<div className="notice">{error}</div>}
      {data&&<div className="grid">{Object.entries(data).map(([key,value])=><article className="card" key={key}><div className="stat">{value}</div><h2>{key}</h2></article>)}</div>}
    </div></main>
  );
}
