"use client";
import { PrivateAccessProvider } from "./private-access-context";
export default function PrivateAccessProviderWrapper({children}:{children:React.ReactNode}){return <PrivateAccessProvider>{children}</PrivateAccessProvider>}
