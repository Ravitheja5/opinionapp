"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";

declare global { interface Window { Razorpay?: new (options: Record<string, unknown>) => { open(): void } } }
const previewEnabled =
  process.env.NODE_ENV === "development" &&
  process.env.NEXT_PUBLIC_HONEST_MIRROR_PREVIEW_MODE === "1";

export default function Unlock() {
  const { slug } = useParams<{ slug: string }>();
  const [error,setError]=useState("");
  const [privateUrl,setPrivateUrl]=useState("");
  useEffect(()=>{const script=document.createElement("script");script.src="https://checkout.razorpay.com/v1/checkout.js";script.async=true;document.body.appendChild(script);return()=>{script.remove();}},[]);
  async function checkout() {
    setError("");
    if (previewEnabled) {
      setError("Preview only — no payment or order was created.");
      return;
    }
    const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
    const orderResponse=await fetch(`${base}/api/payments/orders`,{method:"POST",headers:{"Content-Type":"application/x-www-form-urlencoded"},body:new URLSearchParams({mirrorSlug:String(slug)})});
    if(!orderResponse.ok){setError(await orderResponse.text());return;}
    const order=await orderResponse.json();
    if(!window.Razorpay){setError("Razorpay checkout script is unavailable.");return;}
    const razorpay=new window.Razorpay({
      key:process.env.NEXT_PUBLIC_RAZORPAY_KEY_ID,
      amount:order.amount,currency:order.currency,order_id:order.id,name:"Honest Mirror",
      handler:async (payment:{razorpay_order_id:string;razorpay_payment_id:string;razorpay_signature:string})=>{
        const verify=await fetch(`${base}/api/payments/verify`,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({razorpayOrderId:payment.razorpay_order_id,razorpayPaymentId:payment.razorpay_payment_id,razorpaySignature:payment.razorpay_signature})});
        if(!verify.ok){setError(await verify.text());return;}
        const result=await verify.json() as {privateDashboardUrl?:string};
        if(!result.privateDashboardUrl){setError("Payment was verified, but the private dashboard link could not be created.");return;}
        setPrivateUrl(result.privateDashboardUrl);
      }
    });
    razorpay.open();
  }
  if(privateUrl)return <main><div className="container"><div className="card result"><h1 className="title">Payment successful</h1><p>Save this private link. Anyone who has it can open your dashboard. It cannot be recovered through an account.</p><a className="button" href={privateUrl}>Open My Dashboard</a><button className="button secondary" onClick={async()=>{await navigator.clipboard.writeText(privateUrl)}} style={{marginLeft:12}}>Copy Private Dashboard Link</button><p><small>Bookmark or save this link somewhere private. Do not share it.</small></p></div></div></main>;
  return <main><div className="container">{previewEnabled&&<section className="create-error"><div><span className="create-error-label">Development Preview Mode</span><p>Payment preview — no order or Razorpay checkout will be created.</p></div></section>}<h1 className="title">See all your answers</h1><p className="subtitle">Read every friend answer and your year in review. Pay once, no subscription.</p><div className="card"><h2>All answers — ₹99</h2><ul><li>Every friend answer</li><li>Your year in review</li><li>9:16 image to share</li></ul><button className="button" onClick={checkout}>Continue to secure payment</button>{error&&<p className="notice">{error}</p>}<p style={{fontSize:12,color:"#aaa"}}>Payment is checked securely by the backend. Live checkout needs Razorpay access.</p></div></div></main>;
}
