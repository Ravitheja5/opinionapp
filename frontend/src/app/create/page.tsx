"use client";

import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";

type Campaign={state:string;acceptsMirrors:boolean};
type Question={code:string;text:string};
type Category={id:"real"|"personal"|"funny";name:string;icon:string;questions:Question[]};

const categories:Category[]=[
 {id:"real",name:"Real & honest",icon:"✦",questions:[
  {code:"real-best",text:"What is the best thing about me?"},
  {code:"real-improve",text:"What is one thing I should improve?"},
  {code:"real-secret",text:"Can I be trusted with a secret?"},
  {code:"real-listen",text:"Do I listen when someone needs me?"},
  {code:"real-notice",text:"What do you think I don't notice about myself?"},
  {code:"real-friend",text:"Am I a good friend? Be honest."},
  {code:"real-habit",text:"What is one habit I should change?"},
  {code:"real-best-time",text:"When do you think I am at my best?"},
  {code:"real-understand",text:"What is something you wish I understood?"},
  {code:"real-respect",text:"What is one thing you respect about me?"}]},
 {id:"personal",name:"Personal & deep",icon:"♡",questions:[
  {code:"deep-first",text:"What was your first impression of me?"},
  {code:"deep-change",text:"Has your opinion of me changed? How?"},
  {code:"deep-appreciated",text:"When have I made you feel appreciated?"},
  {code:"deep-memory",text:"What is one memory with me you will never forget?"},
  {code:"deep-good-at",text:"What do you think I am secretly good at?"},
  {code:"deep-become",text:"What kind of person do you think I will become?"},
  {code:"deep-never-change",text:"What should I never change about myself?"},
  {code:"deep-tell",text:"Is there something you always wanted to tell me?"},
  {code:"deep-different",text:"What do you think makes me different?"},
  {code:"deep-lesson",text:"If you could give me one life lesson, what would it be?"}]},
 {id:"funny",name:"Funny & playful",icon:"☺",questions:[
  {code:"funny-drama",text:"What is my biggest drama moment?"},
  {code:"funny-excuse",text:"What excuse do I use all the time?"},
  {code:"funny-famous",text:"If I became famous, what would it be for?"},
  {code:"funny-predictable",text:"What is my most predictable behaviour?"},
  {code:"funny-meme",text:"If I were a meme, which one would I be?"},
  {code:"funny-habit",text:"What is my most annoying habit?"},
  {code:"funny-phone",text:"Would I survive one day without my phone?"},
  {code:"funny-rich",text:"What would I do if I suddenly became rich?"},
  {code:"funny-serious",text:"What is something I take way too seriously?"},
  {code:"funny-movie",text:"If I were a movie character, who would I be?"}]}
];

const suggested=["real-best","real-habit","real-respect","deep-memory","deep-different","deep-never-change","funny-predictable","funny-famous"];
const previewEnabled=process.env.NODE_ENV==="development"&&process.env.NEXT_PUBLIC_HONEST_MIRROR_PREVIEW_MODE==="1";

export default function CreatePage(){
 const router=useRouter();
 const [name,setName]=useState("");
 const [active,setActive]=useState<Category["id"]>("real");
 const [selected,setSelected]=useState<string[]>(suggested);
 const [campaign,setCampaign]=useState<Campaign|null>(null);
 const [campaignLoading,setCampaignLoading]=useState(true);
 const [busy,setBusy]=useState(false);
 const [error,setError]=useState("");
 const [created,setCreated]=useState<{slug:string;claim:string}|null>(null);
 const [savedCode,setSavedCode]=useState(false);

 useEffect(()=>{
  const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
  fetch(`${base}/api/campaign`).then(async r=>{if(!r.ok)throw new Error();return r.json() as Promise<Campaign>}).then(setCampaign).catch(()=>setError("We couldn't check page availability. Please try again shortly.")).finally(()=>setCampaignLoading(false));
 },[]);

 function toggle(code:string){
  setSelected(current=>{
   if(current.includes(code))return current.filter(value=>value!==code);
   if(current.length>=8){setError("You can choose up to 8 questions.");return current;}
   setError("");return [...current,code];
  });
 }
 async function submit(event:FormEvent){
  event.preventDefault();
  if(busy||(!previewEnabled&&campaignLoading))return;
  if(!previewEnabled&&campaign&&!campaign.acceptsMirrors){
   setError("Page creation is currently unavailable. Please try again later.");
   return;
  }
  if(!name.trim()){setError("Enter your name or nickname.");return;}
  setBusy(true);setError("");
  if(previewEnabled){setCreated({slug:"sample-mirror",claim:"SAMPLE-CLAIM-TOKEN-NOT-A-REAL-TOKEN"});setBusy(false);return;}
  try{
   const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
   const r=await fetch(`${base}/api/mirrors`,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({displayName:name,questionCodes:selected})});
   if(!r.ok){if(r.status===409){setError("Page creation is currently unavailable. Please try again later.");return;}throw new Error(await r.text());}
   const d=await r.json();setCreated({slug:d.slug,claim:d.claimToken});sessionStorage.setItem(`mirror-claim-${d.slug}`,d.claimToken);
  }catch{setError("We couldn't create your page. Please try again.");}finally{setBusy(false);}
 }

 if(created){
  const publicUrl=`${typeof window==="undefined"?"":window.location.origin}/m/${created.slug}`;
  const whatsapp=`https://wa.me/?text=${encodeURIComponent(`Answer my Honest Mirror questions: ${publicUrl}`)}`;
  return <main><nav className="nav"><a className="brand" href="/">HONEST MIRROR</a></nav><div className="container"><div className="card result"><h1 className="title">Your page is ready</h1>{previewEnabled&&<p><small>Development preview — sample code only.</small></p>}
   <h2>Your Secret Code</h2><code className="secret-code">{created.claim}</code><br/><button type="button" className="button" onClick={()=>navigator.clipboard.writeText(created.claim)}>Copy Secret Code</button>
   <p className="secret-warning"><b>IMPORTANT:</b> Save your Secret Code now. You need it to access your Mirror dashboard. If you lose it, you cannot recover it because we do not have email or password login.</p><p>Never share this code with friends.</p>
   <label className="save-code-check"><input type="checkbox" checked={savedCode} onChange={e=>setSavedCode(e.target.checked)} /> I have copied and safely saved my Secret Code.</label>
   <h2>Public feedback link</h2><a href={`/m/${created.slug}`}>{publicUrl}</a><div className="action-row" style={{marginTop:12}}><button type="button" className="button" onClick={()=>navigator.clipboard.writeText(publicUrl)}>Copy Link</button><a className="button" href={whatsapp} target="_blank" rel="noreferrer">WhatsApp Share</a></div>
   <div className="action-row" style={{marginTop:24}}><button type="button" className="button" disabled={!savedCode} onClick={()=>{setCreated(null);setSavedCode(false);router.push("/")}}>Continue</button></div>
  </div></div></main>;
 }

 return <main><nav className="nav"><a className="brand" href="/">HONEST MIRROR</a></nav><div className="container create-container">
  <h1 className="title">Create your page</h1><p className="subtitle">Pick the questions friends will answer about you.</p>
  {previewEnabled&&<section className="create-error"><div><span className="create-error-label">Development Preview Mode</span><p>Sample page only — this action creates no real records.</p></div></section>}
  {error&&<section className="create-error" role="alert"><div><span className="create-error-label">Please check this</span><p>{error}</p></div><a className="button secondary" href="/">Home</a></section>}
  {!previewEnabled&&!campaignLoading&&campaign&&!campaign.acceptsMirrors&&!error&&<section className="create-error"><div><span className="create-error-label">Not available yet</span><p>Page creation is currently unavailable. Please try again later.</p></div><a className="button secondary" href="/">Home</a></section>}
  <form onSubmit={submit}>
   <section className="card form"><label>Your name or nickname<input required maxLength={60} value={name} onChange={e=>setName(e.target.value)} placeholder="How should friends address you?" /></label></section>
   <section className="question-picker">
    <div className="picker-head"><div><span className="eyebrow">Choose questions</span><h2>{selected.length} of 8 selected</h2></div><button type="button" className="text-button" onClick={()=>setSelected(suggested)}>Use suggested mix</button></div>
    <div className="category-tabs" role="tablist">
     {categories.map(category=><button type="button" role="tab" aria-selected={active===category.id} className={active===category.id?"active":""} key={category.id} onClick={()=>setActive(category.id)}><span>{category.icon}</span>{category.name}</button>)}
    </div>
    <div className="question-grid">
     {categories.find(c=>c.id===active)?.questions.map(q=><button type="button" className={`question-card ${selected.includes(q.code)?"selected":""}`} key={q.code} aria-pressed={selected.includes(q.code)} onClick={()=>toggle(q.code)}><span className="check">{selected.includes(q.code)?"✓":"+"}</span><span>{q.text}</span></button>)}
    </div>
   </section>
   <section className="card preview-card"><h2>Friends will see questions like this</h2><p>{categories.flatMap(c=>c.questions).find(q=>selected.includes(q.code))?.text}</p><small>One question at a time • Skip if you want • 1000 characters per answer</small></section>
    <button type="submit" className="button create-submit" disabled={busy||(!previewEnabled&&(campaignLoading||!campaign?.acceptsMirrors))}>{busy?"Creating…":!previewEnabled&&campaignLoading?"Checking availability…":!previewEnabled&&campaign&&!campaign.acceptsMirrors?"Create your page — unavailable":"Create your page"}</button>
  </form>
 </div></main>;
}
