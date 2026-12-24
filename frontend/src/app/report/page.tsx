"use client";

import { FormEvent,useState } from "react";

export default function Report(){
 const [sent,setSent]=useState(false);
 const [error,setError]=useState("");
 async function submit(e:FormEvent<HTMLFormElement>){
  e.preventDefault();
  const data=new FormData(e.currentTarget);
  try{
   const response=await fetch(`${process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080"}/api/reports`,{
    method:"POST",headers:{ "Content-Type":"application/json" },
    body:JSON.stringify({mirrorSlug:String(data.get("mirrorSlug")),reason:String(data.get("reason"))})
   });
   if(!response.ok) throw new Error(await response.text());
   setSent(true);
  }catch(cause){setError(cause instanceof Error?cause.message:"Unable to submit report");}
 }
 return (
  <main><div className="container"><h1 className="title">Report abuse</h1>
   {sent?<div className="card">Report received. We will review it according to our moderation policy.</div>:(
    <form className="card form" onSubmit={submit}>
     <label>Page link or page name<input name="mirrorSlug" required /></label>
     <label>What happened?<textarea name="reason" required /></label>
     <button className="button">Submit report</button>{error&&<p className="notice">{error}</p>}
    </form>)}
  </div></main>
 );
}
