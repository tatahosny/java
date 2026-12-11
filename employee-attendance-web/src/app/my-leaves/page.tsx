"use client";

import { useEffect, useState } from "react";
import Navbar from "@/components/Navbar";
import { apiRequest } from "@/lib/api";
import { CalendarDays, PlusCircle, CheckCircle2, Clock, XCircle } from "lucide-react";

interface LeaveType {
  id: string;
  name: string;
}

interface LeaveRequest {
  id: string;
  leaveType: LeaveType;
  startDate: string;
  endDate: string;
  totalDays: number;
  reason: string;
  status: string;
  reviewerComment: string | null;
}

export default function MyLeavesPage() {
  const [leaves, setLeaves] = useState<LeaveRequest[]>([]);
  const [leaveTypes, setLeaveTypes] = useState<LeaveType[]>([]);
  const [showModal, setShowModal] = useState(false);
  const [loading, setLoading] = useState(true);

  // Form state
  const [leaveTypeId, setLeaveTypeId] = useState("");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [reason, setReason] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadData = async () => {
    try {
      const [leavesRes, typesRes]: any = await Promise.all([
        apiRequest("/leaves?size=50"),
        apiRequest("/leaves/types"),
      ]);

      if (leavesRes?.content) {
        setLeaves(leavesRes.content);
      }
      if (Array.isArray(typesRes)) {
        setLeaveTypes(typesRes);
        if (typesRes.length > 0) setLeaveTypeId(typesRes[0].id);
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);

    try {
      await apiRequest("/leaves", {
        method: "POST",
        body: JSON.stringify({
          leaveTypeId,
          startDate,
          endDate,
          reason,
        }),
      });

      setShowModal(false);
      setReason("");
      loadData();
    } catch (err: any) {
      setError(err.message || "Failed to submit leave request.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#090D16] text-white">
      <Navbar />

      <main className="max-w-4xl mx-auto px-4 py-8">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between mb-8 gap-4">
          <div>
            <h1 className="text-2xl font-bold tracking-tight">Leave Applications</h1>
            <p className="text-gray-400 text-sm mt-1">Submit time-off requests and track approval statuses</p>
          </div>
          <button
            onClick={() => setShowModal(true)}
            className="inline-flex items-center space-x-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white rounded-xl text-sm font-semibold shadow-lg shadow-indigo-600/20 transition-all self-start sm:self-auto"
          >
            <PlusCircle className="h-4 w-4" />
            <span>Apply for Leave</span>
          </button>
        </div>

        {/* Requests List */}
        {loading ? (
          <div className="flex items-center justify-center p-12">
            <div className="h-8 w-8 border-3 border-indigo-500 border-t-transparent rounded-full animate-spin" />
          </div>
        ) : leaves.length === 0 ? (
          <div className="glass-panel p-12 rounded-2xl text-center text-gray-400">
            <CalendarDays className="h-12 w-12 mx-auto mb-3 opacity-30 text-indigo-400" />
            <p className="font-medium text-white">No leave requests found</p>
            <p className="text-sm mt-1">Click Apply for Leave to submit a request.</p>
          </div>
        ) : (
          <div className="space-y-3">
            {leaves.map((item) => (
              <div
                key={item.id}
                className="glass-panel p-5 rounded-2xl border border-gray-800 hover:border-gray-700/80 transition-all"
              >
                <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
                  <div>
                    <div className="flex items-center space-x-2">
                      <span className="font-semibold text-white">{item.leaveType?.name || "General Leave"}</span>
                      <span className="text-xs bg-gray-800 text-gray-300 px-2.5 py-0.5 rounded-full font-medium">
                        {item.totalDays} day{item.totalDays > 1 ? "s" : ""}
                      </span>
                    </div>
                    <p className="text-xs text-indigo-400 font-medium mt-1">
                      {item.startDate} ➔ {item.endDate}
                    </p>
                    <p className="text-sm text-gray-300 mt-2">{item.reason}</p>
                    {item.reviewerComment && (
                      <p className="text-xs text-gray-400 mt-2 bg-gray-900/60 p-2.5 rounded-lg border border-gray-800">
                        <span className="font-semibold text-gray-300">Reviewer Note:</span> {item.reviewerComment}
                      </p>
                    )}
                  </div>

                  <div>
                    <span
                      className={`inline-flex items-center space-x-1.5 px-3 py-1 rounded-full text-xs font-bold ${
                        item.status === "APPROVED"
                          ? "bg-emerald-500/15 text-emerald-400"
                          : item.status === "REJECTED"
                          ? "bg-red-500/15 text-red-400"
                          : "bg-amber-500/15 text-amber-400"
                      }`}
                    >
                      {item.status === "APPROVED" && <CheckCircle2 className="h-3.5 w-3.5" />}
                      {item.status === "REJECTED" && <XCircle className="h-3.5 w-3.5" />}
                      {item.status === "PENDING" && <Clock className="h-3.5 w-3.5" />}
                      <span>{item.status}</span>
                    </span>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Modal Form */}
        {showModal && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 backdrop-blur-sm">
            <div className="glass-panel w-full max-w-lg p-6 rounded-2xl border border-gray-800 shadow-2xl animate-in zoom-in-95 duration-200">
              <div className="flex items-center justify-between mb-4">
                <h3 className="text-lg font-bold text-white">Apply for Leave</h3>
                <button
                  onClick={() => setShowModal(false)}
                  className="text-gray-400 hover:text-white"
                >
                  ✕
                </button>
              </div>

              {error && (
                <div className="mb-4 p-3 bg-red-500/10 border border-red-500/20 rounded-xl text-red-400 text-xs">
                  {error}
                </div>
              )}

              <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                  <label className="block text-xs font-semibold text-gray-400 uppercase mb-1">
                    Leave Type
                  </label>
                  <select
                    value={leaveTypeId}
                    onChange={(e) => setLeaveTypeId(e.target.value)}
                    required
                    className="w-full px-3.5 py-2 bg-gray-900 border border-gray-700 rounded-xl text-sm text-white focus:outline-none focus:border-indigo-500"
                  >
                    {leaveTypes.map((t) => (
                      <option key={t.id} value={t.id}>
                        {t.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-gray-400 uppercase mb-1">
                      Start Date
                    </label>
                    <input
                      type="date"
                      required
                      value={startDate}
                      onChange={(e) => setStartDate(e.target.value)}
                      className="w-full px-3 py-2 bg-gray-900 border border-gray-700 rounded-xl text-sm text-white focus:outline-none focus:border-indigo-500"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-gray-400 uppercase mb-1">
                      End Date
                    </label>
                    <input
                      type="date"
                      required
                      value={endDate}
                      onChange={(e) => setEndDate(e.target.value)}
                      className="w-full px-3 py-2 bg-gray-900 border border-gray-700 rounded-xl text-sm text-white focus:outline-none focus:border-indigo-500"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-gray-400 uppercase mb-1">
                    Reason
                  </label>
                  <textarea
                    rows={3}
                    required
                    value={reason}
                    onChange={(e) => setReason(e.target.value)}
                    placeholder="Provide specific reason for absence..."
                    className="w-full px-3.5 py-2 bg-gray-900 border border-gray-700 rounded-xl text-sm text-white placeholder-gray-500 focus:outline-none focus:border-indigo-500"
                  />
                </div>

                <div className="flex justify-end space-x-2 pt-2">
                  <button
                    type="button"
                    onClick={() => setShowModal(false)}
                    className="px-4 py-2 bg-gray-800 hover:bg-gray-700 text-gray-300 rounded-xl text-sm font-medium"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={submitting}
                    className="px-5 py-2 bg-indigo-600 hover:bg-indigo-500 text-white rounded-xl text-sm font-semibold disabled:opacity-50"
                  >
                    {submitting ? "Submitting..." : "Submit Request"}
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}
