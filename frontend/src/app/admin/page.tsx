"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { usePrivateAccess } from "../private-access-context";

type TestMirror={name:string;slug:string;secretCode:string};
const enabled=process.env.NODE_ENV==="development"||process.env.NEXT_PUBLIC_ADMIN_TEST_MIRRORS_ENABLED==="1";

export default function Admin(){
 const router=useRouter();
 const {setSecretCode,setDashboard}=usePrivateAccess();
 const [token,setToken]=useState("");
 const [data,setData]=useState<TestMirror[]|null>(null);
 const [error,setError]=useState("");
 const [busy,setBusy]=useState(false);
 async function generate(){
  setBusy(true);setError("");
  try{
   const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
   const response=await fetch(`${base}/api/admin/test-mirrors`,{method:"POST",headers:{Authorization:`Bearer ${token}`}});
   if(!response.ok){setError(response.status===404?"Test Mirror generator is disabled.":"Admin authorization failed.");return;}
   setData(await response.json());
  }catch{setError("Unable to generate test Mirrors.");}finally{setBusy(false);}
 }
 async function openPrivateDashboard(secretCode:string){
  const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
  const response=await fetch(`${base}/api/private/dashboard/access`,{method:"POST",headers:{ "Content-Type":"application/json" },body:JSON.stringify({secretCode})});
  if(!response.ok){setError("Unable to open test dashboard.");return;}
  setSecretCode(secretCode);setDashboard(await response.json());router.push("/private-dashboard");
 }
 if(!enabled)return <main><div className="container notice">Admin test tools are disabled.</div></main>;
 return <main><div className="container"><h1 className="title">Test Mirror generator</h1><p className="subtitle">Restricted • TEST DATA only</p><div className="card form"><label>Admin authorization<input type="password" autoComplete="off" value={token} onChange={e=>setToken(e.target.value)} /></label><button className="button" type="button" onClick={generate} disabled={busy||!token}>{busy?"Generating…":"Generate 6 TEST Mirrors"}</button>{error&&<p className="notice">{error}</p>}</div>
 {data&&<div className="grid" style={{marginTop:16}}>{data.map((mirror)=><article className="card" key={mirror.slug}><h2>{mirror.name}</h2><p>TEST DATA</p><p><b>Public feedback URL</b></p><a href={`/m/${mirror.slug}`}>{`${typeof window==="undefined"?"":window.location.origin}/m/${mirror.slug}`}</a><p><b>Secret Code</b></p><code>{mirror.secretCode}</code><div><button className="button" type="button" onClick={()=>navigator.clipboard.writeText(mirror.secretCode)}>Copy Secret Code</button><button className="button" type="button" style={{marginLeft:12}} onClick={()=>openPrivateDashboard(mirror.secretCode)}>Open Private Dashboard</button></div></article>)}</div>}
 </div></main>;
}
