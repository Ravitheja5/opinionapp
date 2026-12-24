"use client";

import { useParams } from "next/navigation";
import { FormEvent,useEffect,useState } from "react";

type Question={code:string;prompt:string;sortOrder:number};
const previewEnabled=process.env.NODE_ENV==="development"&&process.env.NEXT_PUBLIC_HONEST_MIRROR_PREVIEW_MODE==="1";

export default function FeedbackPage(){
 const {slug}=useParams<{slug:string}>();
 const [questions,setQuestions]=useState<Question[]>([]);
 const [index,setIndex]=useState(0);
 const [answers,setAnswers]=useState<Record<string,string>>({});
 const [anything,setAnything]=useState("");
 const [named,setNamed]=useState(false);
 const [name,setName]=useState("");
 const [sent,setSent]=useState(false);
 const [busy,setBusy]=useState(false);
 const [loadError,setLoadError]=useState("");
 const [submitError,setSubmitError]=useState("");

 useEffect(()=>{
  if(previewEnabled){queueMicrotask(()=>setQuestions([
   {code:"real-best",prompt:"What is the best thing about me?",sortOrder:0},
   {code:"deep-memory",prompt:"What is one memory with me you will never forget?",sortOrder:1},
   {code:"funny-predictable",prompt:"What is my most predictable behaviour?",sortOrder:2}
  ]));return;}
  const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
  fetch(`${base}/api/mirrors/${slug}`).then(async r=>{if(!r.ok)throw new Error();return r.json()}).then(d=>setQuestions(d.questions||[])).catch(()=>setLoadError("We couldn't load these questions. Please refresh and try again."));
 },[slug]);

 async function submit(event:FormEvent){
  event.preventDefault();if(busy)return;setBusy(true);
  if(previewEnabled){setSent(true);setBusy(false);return;}
  const answerList=questions.filter(q=>answers[q.code]?.trim()).map(q=>({questionCode:q.code,answerText:answers[q.code]}));
  if(anything.trim())answerList.push({questionCode:"optional-anything",answerText:anything.trim()});
  try{
   const base=process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080";
   const r=await fetch(`${base}/api/mirrors/${slug}/responses`,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({respondentName:named?name||null:null,answers:answerList})});
   if(!r.ok)throw new Error();setSent(true);
  }catch{setSubmitError("We couldn't submit your answers. Please try again.");}finally{setBusy(false);}
 }

 if(sent)return <main><div className="container card result"><h1 className="title">Thank you</h1><p>{previewEnabled?"Preview only — no answer was submitted.":"Your answers were submitted."}</p><a className="button" href="/create">Create your own page</a></div></main>;
 if(!previewEnabled&&questions.length===0)return <main><div className="container"><div className="card" role="status">{loadError||"Loading questions…"}</div></div></main>;
 const current=questions[index];
 const finalStep=index===questions.length;
 const progress=finalStep?100:Math.round(((index+1)/(questions.length+1))*100);

 return <main><nav className="nav"><a className="brand" href="/">HONEST MIRROR</a></nav><div className="container feedback-container">
  {previewEnabled&&<section className="create-error"><div><span className="create-error-label">Development Preview Mode</span><p>Sample friends page — no answers will be submitted.</p></div></section>}
  <div className="progress-track"><span style={{width:`${progress}%`}} /></div>
  <p className="step-label">Question {Math.min(index+1,questions.length)} of {questions.length}</p>
  <form className="feedback-card" onSubmit={submit}>
   {!finalStep&&current?<>
    <h1>{current.prompt}</h1>
    <textarea maxLength={1000} value={answers[current.code]||""} onChange={e=>setAnswers({...answers,[current.code]:e.target.value})} placeholder="Your honest answer…" />
    <div className="feedback-actions"><button type="button" className="button secondary" onClick={()=>setIndex(i=>i+1)}>Skip</button><button type="button" className="button" onClick={()=>setIndex(i=>i+1)}>{index===questions.length-1?"Next":"Next question"} →</button></div>
   </>:<>
    <h1>Anything else you want to tell me?</h1><p className="optional">Optional — you can leave this empty.</p>
    <textarea maxLength={1000} value={anything} onChange={e=>setAnything(e.target.value)} placeholder="Say anything else…" />
    <fieldset className="name-choice"><legend>How should I know who answered?</legend><label><input type="radio" checked={!named} onChange={()=>setNamed(false)} />Stay anonymous</label><label><input type="radio" checked={named} onChange={()=>setNamed(true)} />Add my name</label></fieldset>
    {named&&<label className="name-field">Name or nickname<input value={name} maxLength={60} onChange={e=>setName(e.target.value)} /></label>}
    <p className="privacy-note">Anonymous means you do not add your name. Technical details may still be kept to prevent duplicate answers and abuse; this does not promise absolute anonymity.</p>
    <div className="feedback-actions"><button type="button" className="button secondary" onClick={()=>setIndex(i=>Math.max(0,i-1))}>Back</button><button className="button" disabled={busy}>{busy?"Sending…":"Send answers"}</button></div>
    {submitError&&<p className="notice" role="alert">{submitError}</p>}
   </>}
  </form>
 </div></main>;
}
