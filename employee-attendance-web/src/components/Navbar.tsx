"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { clearSession, getStoredSession, UserSession } from "@/lib/api";
import { QrCode, Clock, CalendarDays, LogOut } from "lucide-react";

export default function Navbar() {
  const pathname = usePathname();
  const router = useRouter();
  const [session, setSession] = useState<UserSession | null>(null);

  useEffect(() => {
    const s = getStoredSession();
    if (!s) {
      router.push("/login");
    } else {
      setSession(s);
    }
  }, [router]);

  const handleLogout = () => {
    clearSession();
    router.push("/login");
  };

  if (!session) return null;

  const navLinks = [
    { href: "/scanner", label: "QR Scanner", icon: QrCode },
    { href: "/my-attendance", label: "History", icon: Clock },
    { href: "/my-leaves", label: "Leaves", icon: CalendarDays },
  ];

  return (
    <nav className="glass-panel sticky top-0 z-50 border-b border-gray-800 px-4 py-3">
      <div className="max-w-4xl mx-auto flex items-center justify-between">
        <div className="flex items-center space-x-3">
          <div className="h-9 w-9 rounded-xl bg-gradient-to-tr from-indigo-600 to-indigo-400 flex items-center justify-center shadow-lg shadow-indigo-500/20">
            <QrCode className="h-5 w-5 text-white" />
          </div>
          <div>
            <span className="font-bold text-white tracking-wide">AttendX</span>
            <span className="hidden sm:inline-block ml-2 text-xs bg-indigo-500/10 text-indigo-400 border border-indigo-500/20 px-2 py-0.5 rounded-full font-medium">
              Employee Portal
            </span>
          </div>
        </div>

        {/* Navigation links */}
        <div className="flex items-center space-x-1 sm:space-x-3">
          {navLinks.map((item) => {
            const Icon = item.icon;
            const isActive = pathname === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                className={`flex items-center space-x-1.5 px-3 py-1.5 rounded-lg text-sm font-medium transition-all ${
                  isActive
                    ? "bg-indigo-600 text-white shadow-md shadow-indigo-500/20"
                    : "text-gray-400 hover:text-white hover:bg-gray-800/60"
                }`}
              >
                <Icon className="h-4 w-4" />
                <span className="hidden sm:inline">{item.label}</span>
              </Link>
            );
          })}

          <button
            onClick={handleLogout}
            className="flex items-center space-x-1 text-gray-400 hover:text-red-400 px-3 py-1.5 rounded-lg text-sm transition-all"
            title="Sign Out"
          >
            <LogOut className="h-4 w-4" />
            <span className="hidden sm:inline">Sign Out</span>
          </button>
        </div>
      </div>
    </nav>
  );
}
