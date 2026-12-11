import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "AttendX - بوابة الموظفين",
  description: "بوابة تسجيل الحضور والانصراف عبر QR وإدارة الإجازات",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="ar" dir="rtl">
      <body className="antialiased selection:bg-cyan-500 selection:text-white">
        {children}
      </body>
    </html>
  );
}
