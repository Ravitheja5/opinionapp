"use client";

import { useEffect,useState } from "react";

export default function Closed(){
 const [state,setState]=useState("Checking");
 useEffect(()=>{fetch(`${process.env.NEXT_PUBLIC_API_URL||"http://localhost:8080"}/api/campaign`).then(r=>r.json()).then((c:{state:string})=>setState(c.state)).catch(()=>setState("Unavailable"));},[]);
 return <main><div className="container card result"><h1 className="title">{state==="CLOSED"?"This campaign has ended":"Campaign status"}</h1><p>Backend campaign state: {state}. New pages, friend answers and payments are blocked outside the campaign window. Existing paid access remains available.</p><a className="button" href="/">Return home</a></div></main>
}
