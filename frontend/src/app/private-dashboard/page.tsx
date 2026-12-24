"use client";

import { useEffect,useState } from "react";
import { usePrivateAccess } from "../private-access-context";

declare global {interface Window{Razorpay?:new(options:Record<string,unknown>)=>{open():void}}}

export default function PrivateDashboardPage(){
 const {secretCode,dashboard,setDashboard,setSecretCode}=usePrivateAccess();
 const [error,setError]=useState("");
 const [paymentBusy,setPaymentBusy]=useState(false);
 useEffect(()=>{
  if(dashboard)return;
  const value=window.location.hash.slice(1);
  if(!value)return;
  setSecretCode(value);
  const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
  fetch(`${base}/api/private/dashboard`,{headers:{Authorization:`Bearer ${value}`}})
   .then(async r=>{if(!r.ok)throw new Error("This private link is not valid.");return r.json()}).then(setDashboard).catch(e=>setError(e instanceof Error?e.message:"Unable to open dashboard."));
 },[dashboard,setDashboard,setSecretCode]);
 useEffect(()=>{
  const script=document.createElement("script");script.src="https://checkout.razorpay.com/v1/checkout.js";script.async=true;document.body.appendChild(script);return()=>{script.remove()};
 },[]);

 async function refreshDashboard(){
  if(!secretCode)return;
  const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
  const r=await fetch(`${base}/api/private/dashboard/access`,{method:"POST",headers:{ "Content-Type":"application/json" },body:JSON.stringify({secretCode})});
  if(r.ok)setDashboard(await r.json());
 }
 async function unlock(){
  if(!secretCode||!dashboard)return;
  setPaymentBusy(true);setError("");
  try{
   const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
   const orderResponse=await fetch(`${base}/api/payments/orders`,{method:"POST",headers:{ "Content-Type":"application/x-www-form-urlencoded","Authorization":`Bearer ${secretCode}` },body:new URLSearchParams({mirrorSlug:dashboard.mirrorSlug})});
   if(!orderResponse.ok){setError(orderResponse.status===503?"Payment is unavailable right now. Please try again later.":"Unable to start payment.");return;}
   const order=await orderResponse.json();
   if(!window.Razorpay){setError("Payment is unavailable right now. Please try again later.");return;}
   const razorpay=new window.Razorpay({
    key:process.env.NEXT_PUBLIC_RAZORPAY_KEY_ID,amount:order.amount,currency:order.currency,order_id:order.id,name:"Honest Mirror",
    handler:async(payment:{razorpay_order_id:string;razorpay_payment_id:string;razorpay_signature:string})=>{
     const verify=await fetch(`${base}/api/payments/verify`,{method:"POST",headers:{ "Content-Type":"application/json" },body:JSON.stringify({razorpayOrderId:payment.razorpay_order_id,razorpayPaymentId:payment.razorpay_payment_id,razorpaySignature:payment.razorpay_signature})});
     if(!verify.ok){setError("Payment could not be verified.");return;}
     await refreshDashboard();
    }
   });razorpay.open();
  }catch{setError("Payment is unavailable right now. Please try again later.");}finally{setPaymentBusy(false);}
 }
 if(!dashboard)return <main><div className="container"><h1 className="title">My private dashboard</h1>{error&&<div className="notice">{error}</div>}<p>Enter your Secret Code on the homepage to open this dashboard.</p></div></main>;
 const publicUrl=`${typeof window==="undefined"?"":window.location.origin}/m/${dashboard.mirrorSlug}`;
 const whatsapp=`https://wa.me/?text=${encodeURIComponent(`Answer my Honest Mirror questions: ${publicUrl}`)}`;
 return <main><div className="container"><h1 className="title">My private dashboard</h1>{error&&<div className="notice">{error}</div>}
  <div className="card"><h2>Your public sharing link</h2><p>{publicUrl}</p><div className="action-row"><button className="button" onClick={()=>navigator.clipboard.writeText(publicUrl)}>Copy Link</button><a className="button" href={whatsapp} target="_blank" rel="noreferrer">WhatsApp Share</a></div></div>
  <div className="grid" style={{marginTop:16}}><div className="card"><div className="stat">{dashboard.responseCount}</div><h2>Friends&apos; answers</h2></div><div className="card"><h2>{dashboard.testMirror?"TEST DATA — Free":"Unlock Your Full Mirror – ₹99"}</h2><p>{dashboard.testMirror?"This test Mirror is free and does not require payment.":"Payment unlocks all friends&apos; answers and the complete 2026 report."}</p>{dashboard.testMirror?<p>TEST DATA — unlocked</p>:dashboard.unlocked?<p>Unlocked</p>:<button className="button" onClick={unlock} disabled={paymentBusy}>{paymentBusy?"Checking payment…":"Unlock Full Mirror – ₹99"}</button>}</div></div>
  <div className="card response-section" style={{marginTop:16}}><h2>{dashboard.unlocked?"All friends' answers":"One free complete response"}</h2>{dashboard.responseCards?.length?dashboard.responseCards.map((response,index)=><article className="response-card" key={response.responseId}><h3>Friend response {index+1}</h3>{response.answers.map(item=><div className="qa" key={item.questionId}><div className="qa-label">Question</div><p className="qa-question">{item.question}</p><div className="qa-label">Answer</div><p className="qa-answer">{item.answer}</p></div>)}</article>):<p>No answers yet.</p>}{!dashboard.unlocked&&<p>Remaining responses are locked.</p>}</div>
  {dashboard.unlocked&&<div className="card" style={{marginTop:16}}><h2>2026 report</h2><p>{dashboard.responseCount} submitted answers</p></div>}
 </div></main>;
}
