"use client";

import { useEffect, useState } from "react";
import Navbar from "@/components/Navbar";
import { apiRequest } from "@/lib/api";
import { Clock, Calendar, CheckCircle2, AlertCircle } from "lucide-react";

interface AttendanceRecord {
  id: string;
  attendanceDate: string;
  checkInTime: string | null;
  checkOutTime: string | null;
  status: string;
  lateMinutes: number;
  earlyDepartureMinutes: number;
}

export default function MyAttendancePage() {
  const [records, setRecords] = useState<AttendanceRecord[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function loadAttendance() {
      try {
        const res: any = await apiRequest("/attendance?size=30");
        if (res?.content) {
          setRecords(res.content);
        }
      } catch (err) {
        console.error("Failed to load attendance history", err);
      } finally {
        setLoading(false);
      }
    }

    loadAttendance();
  }, []);

  return (
    <div className="min-h-screen bg-[#090D16] text-white">
      <Navbar />

      <main className="max-w-4xl mx-auto px-4 py-8">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between mb-8 gap-4">
          <div>
            <h1 className="text-2xl font-bold tracking-tight">My Attendance History</h1>
            <p className="text-gray-400 text-sm mt-1">Review your recent clock-in and clock-out logs</p>
          </div>
        </div>

        {loading ? (
          <div className="flex items-center justify-center p-12">
            <div className="h-8 w-8 border-3 border-indigo-500 border-t-transparent rounded-full animate-spin" />
          </div>
        ) : records.length === 0 ? (
          <div className="glass-panel p-12 rounded-2xl text-center text-gray-400">
            <Clock className="h-12 w-12 mx-auto mb-3 opacity-30 text-indigo-400" />
            <p className="font-medium text-white">No attendance records yet</p>
            <p className="text-sm mt-1">Use the QR Scanner to clock-in today.</p>
          </div>
        ) : (
          <div className="glass-panel rounded-2xl border border-gray-800 overflow-hidden shadow-xl">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-gray-900/80 text-xs uppercase text-gray-400 border-b border-gray-800">
                  <tr>
                    <th className="px-6 py-3.5 font-semibold">Date</th>
                    <th className="px-6 py-3.5 font-semibold">Check-In</th>
                    <th className="px-6 py-3.5 font-semibold">Check-Out</th>
                    <th className="px-6 py-3.5 font-semibold">Delay</th>
                    <th className="px-6 py-3.5 font-semibold">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-800/60">
                  {records.map((r) => {
                    const isPresent = r.status.includes("PRESENT");
                    const isLate = r.status.includes("LATE");
                    const isAbsent = r.status.includes("ABSENT");

                    return (
                      <tr key={r.id} className="hover:bg-gray-800/30 transition-colors">
                        <td className="px-6 py-4 font-medium text-white whitespace-nowrap">
                          {r.attendanceDate}
                        </td>
                        <td className="px-6 py-4 text-gray-300">
                          {r.checkInTime ? new Date(r.checkInTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : "-"}
                        </td>
                        <td className="px-6 py-4 text-gray-300">
                          {r.checkOutTime ? new Date(r.checkOutTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : "-"}
                        </td>
                        <td className="px-6 py-4 text-gray-300">
                          {r.lateMinutes > 0 ? (
                            <span className="text-amber-400 font-medium">+{r.lateMinutes} min</span>
                          ) : (
                            <span className="text-gray-500">On time</span>
                          )}
                        </td>
                        <td className="px-6 py-4">
                          <span
                            className={`inline-block px-2.5 py-0.5 rounded-full text-xs font-bold ${
                              isPresent
                                ? "bg-emerald-500/15 text-emerald-400"
                                : isLate
                                ? "bg-amber-500/15 text-amber-400"
                                : isAbsent
                                ? "bg-red-500/15 text-red-400"
                                : "bg-blue-500/15 text-blue-400"
                            }`}
                          >
                            {r.status}
                          </span>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}
