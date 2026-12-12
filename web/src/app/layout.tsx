import { Suspense } from "react";
import type { Metadata } from "next";
import { Cormorant_Garamond, Lato, Spline_Sans_Mono } from "next/font/google";
import { NavDock } from "@/components/NavDock";
import "./globals.css";

const cormorantGaramond = Cormorant_Garamond({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-serif",
  display: "swap",
});

const lato = Lato({
  subsets: ["latin"],
  weight: ["400", "700"],
  variable: "--font-sans",
  display: "swap",
});

const splineSansMono = Spline_Sans_Mono({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-mono",
  display: "swap",
});

export const metadata: Metadata = {
  title: "RepDuels — Fine Art Athletic Gallery",
  description:
    "Real-time AI-judged bodyweight duels. Sculptural form, poised discipline, and live ELO rankings.",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="en"
      className={`${cormorantGaramond.variable} ${lato.variable} ${splineSansMono.variable}`}
    >
      <body className="min-h-screen bg-[var(--alabaster)] font-sans text-[var(--on-alabaster)] antialiased selection:bg-[var(--primary)] selection:text-[var(--on-primary)] dark:bg-[var(--espresso)] dark:text-[var(--on-espresso)]">
        <main className="pb-28">{children}</main>
        <Suspense fallback={null}>
          <NavDock />
        </Suspense>
      </body>
    </html>
  );
}
