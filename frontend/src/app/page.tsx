"use client";

import { FormEvent,useState } from "react";
import { useRouter } from "next/navigation";
import { usePrivateAccess } from "./private-access-context";

export default function Home() {
  const router=useRouter();
  const {setSecretCode:setActiveSecretCode,setDashboard}=usePrivateAccess();
  const [secretCode,setSecretCode]=useState("");
  const [error,setError]=useState("");
  const [busy,setBusy]=useState(false);

  async function viewMirror(event:FormEvent){
    event.preventDefault();
    if(!secretCode.trim()){setError("Invalid Secret Code. Please try again.");return;}
    setBusy(true);setError("");
    try{
      const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
      const response=await fetch(`${base}/api/private/dashboard/access`,{method:"POST",headers:{ "Content-Type":"application/json" },body:JSON.stringify({secretCode})});
      if(!response.ok){setError("Invalid Secret Code. Please try again.");return;}
      const dashboard=await response.json();
      setActiveSecretCode(secretCode);
      setDashboard(dashboard);
      setSecretCode("");
      router.push("/private-dashboard");
    }catch{setError("Invalid Secret Code. Please try again.");}finally{setBusy(false);}
  }

  return (
    <main className="page-shell">
      <nav className="nav">
        <a className="brand" href="/">HONEST MIRROR</a>
        <div className="nav-links"><a href="/create">Create a page</a><a href="/privacy">Privacy</a></div>
      </nav>
      <section className="hero">
        <div className="eyebrow">A New Year reflection • 2027</div>
        <h1>Your friends know things about you that <em>you may not know.</em></h1>
        <p>Ask your friends to be honest. Find out what they really think about you.</p>
        <a className="primary" href="/create">Create your page <span>→</span></a>
        <small>One time ₹99 to see all friends&apos; answers • No subscriptions</small>
      </section>
      <section className="steps">
        <article><b>01</b><h2>Create your page</h2><p>Choose questions and name your page.</p></article>
        <article><b>02</b><h2>Share it</h2><p>Send the link to friends you trust.</p></article>
        <article><b>03</b><h2>Read honest answers</h2><p>See what friends think about you.</p></article>
      </section>
      <section className="secret-section" aria-labelledby="secret-title">
        <h2 id="secret-title">Already created your Mirror?</h2>
        <p>Enter the private Secret Code from your payment confirmation.</p>
        <form onSubmit={viewMirror} className="secret-form">
          <label htmlFor="secret-code">Secret Code</label>
          <input id="secret-code" type="password" autoComplete="off" value={secretCode} onChange={e=>setSecretCode(e.target.value)} />
          <button type="submit" className="button" disabled={busy}>{busy?"Checking…":"View My Mirror"}</button>
        </form>
        {error&&<p className="notice" role="alert">{error}</p>}
      </section>
    </main>
  );
}
