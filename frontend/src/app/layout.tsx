import type { Metadata } from "next";
import "./globals.css";
import { PreviewBanner } from "./preview-mode";
import PrivateAccessProviderWrapper from "./private-access-provider";

export const metadata: Metadata = {
  title: "Honest Mirror",
  description: "A New Year reflection from the people who know you.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body><PrivateAccessProviderWrapper><PreviewBanner />{children}</PrivateAccessProviderWrapper></body>
    </html>
  );
}
