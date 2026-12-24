"use client";

import { createContext,useContext,useState } from "react";

export type QuestionAnswer={questionId:string;question:string;answer:string};
export type ResponseCard={responseId:string;answers:QuestionAnswer[]};
export type PrivateDashboardData={unlocked:boolean;mirrorSlug:string;responseCount:number;answers:string[];testMirror:boolean;responseCards:ResponseCard[]};
type Context={secretCode:string;dashboard:PrivateDashboardData|null;setSecretCode:(value:string)=>void;setDashboard:(value:PrivateDashboardData|null)=>void};
const PrivateAccessContext=createContext<Context|null>(null);

export function PrivateAccessProvider({children}:{children:React.ReactNode}){
 const [secretCode,setSecretCode]=useState("");
 const [dashboard,setDashboard]=useState<PrivateDashboardData|null>(null);
 return <PrivateAccessContext.Provider value={{secretCode,dashboard,setSecretCode,setDashboard}}>{children}</PrivateAccessContext.Provider>;
}
export function usePrivateAccess(){
 const context=useContext(PrivateAccessContext);
 if(!context) throw new Error("Private access provider is unavailable");
 return context;
}
