import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "AttendX Employee Portal",
  description: "Secure QR attendance clock-in portal for employees",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en">
      <body className="antialiased selection:bg-indigo-500 selection:text-white">
        {children}
      </body>
    </html>
  );
}
