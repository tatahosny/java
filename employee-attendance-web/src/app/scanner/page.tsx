"use client";

import { useEffect, useRef, useState } from "react";
import Navbar from "@/components/Navbar";
import { submitQrScan } from "@/lib/api";
import {
  CheckCircle2,
  XCircle,
  Camera,
  RefreshCw,
  Sparkles,
  ShieldCheck,
  UserCheck,
  Clock,
  Building2,
  Briefcase,
} from "lucide-react";

interface ScanPreviewData {
  preview?: boolean;
  eventType: "CHECK_IN" | "CHECK_OUT";
  status: string;
  eventTime: string;
  lateMinutes: number;
  earlyDepartureMinutes?: number;
  employeeCode?: string;
  employeeName?: string;
  departmentName?: string;
  jobTitleName?: string;
  sessionName?: string;
  message?: string;
}

export default function ScannerPage() {
  const [scanResult, setScanResult] = useState<ScanPreviewData | null>(null);
  const [pendingPreview, setPendingPreview] = useState<ScanPreviewData | null>(null);
  const [pendingToken, setPendingToken] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [isProcessing, setIsProcessing] = useState(false);
  const [isScanning, setIsScanning] = useState(false);
  const [cameraError, setCameraError] = useState<string | null>(null);
  const [manualCode, setManualCode] = useState("");
  const scannerRef = useRef<any>(null);
  const lockRef = useRef(false);

  const stopCamera = async () => {
    if (scannerRef.current) {
      await scannerRef.current.stop().catch(() => {});
    }
    setIsScanning(false);
  };

  const startCamera = async () => {
    setCameraError(null);
    lockRef.current = false;
    try {
      if (typeof window !== "undefined" && !window.isSecureContext) {
        setCameraError("تشغيل الكاميرا يتطلب HTTPS أو localhost.");
        return;
      }
      if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        setCameraError("المتصفح لا يدعم تشغيل الكاميرا.");
        return;
      }

      let stream: MediaStream;
      try {
        stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" } });
      } catch {
        stream = await navigator.mediaDevices.getUserMedia({ video: true });
      }
      stream.getTracks().forEach((t) => t.stop());

      const { Html5Qrcode } = await import("html5-qrcode");
      if (scannerRef.current) {
        await scannerRef.current.stop().catch(() => {});
      }
      const scanner = new Html5Qrcode("reader");
      scannerRef.current = scanner;

      const config = {
        fps: 10,
        qrbox: { width: 260, height: 260 },
        aspectRatio: 1.0,
      };

      const cameras = await Html5Qrcode.getCameras().catch(() => []);
      const cameraTarget: any =
        cameras && cameras.length > 0
          ? cameras.find((c) => /back|rear|environment/i.test(c.label))?.id || cameras[0].id
          : { facingMode: "environment" };

      await scanner.start(
        cameraTarget,
        config,
        (decodedText: string) => {
          handleQrDetected(decodedText);
        },
        () => {}
      );
      setIsScanning(true);
    } catch (err: any) {
      setIsScanning(false);
      const msg =
        err?.name === "NotAllowedError"
          ? "تم رفض إذن الكاميرا. اسمح بالوصول للكاميرا من إعدادات المتصفح ثم اضغط تشغيل الكاميرا."
          : err?.message || "تعذر تشغيل الكاميرا تلقائياً. اضغط الزر بالأسفل لطلب الإذن.";
      setCameraError(msg);
    }
  };

  useEffect(() => {
    startCamera();
    return () => {
      if (scannerRef.current) {
        scannerRef.current.stop().catch(() => {});
      }
    };
  }, []);

  const handleQrDetected = async (tokenPayload: string) => {
    if (lockRef.current || isProcessing) return;
    lockRef.current = true;

    // إيقاف المسح فوراً بمجرد قراءة الرمز
    await stopCamera();

    setIsProcessing(true);
    setErrorMsg(null);
    setScanResult(null);

    try {
      if (navigator.vibrate) {
        navigator.vibrate(100);
      }

      const preview: any = await submitQrScan(tokenPayload, "preview");
      setPendingToken(tokenPayload);
      setPendingPreview(preview);
    } catch (err: any) {
      setErrorMsg(err.message || "فشل التحقق من رمز الـ QR.");
      lockRef.current = false;
    } finally {
      setIsProcessing(false);
    }
  };

  const handleConfirmPopup = async () => {
    if (!pendingToken || isProcessing) return;
    setIsProcessing(true);
    setErrorMsg(null);

    try {
      const res: any = await submitQrScan(pendingToken, "confirm");
      setScanResult(res);
      setPendingPreview(null);
      setPendingToken(null);
    } catch (err: any) {
      setErrorMsg(err.message || "تعذر تأكيد تسجيل الحضور.");
      setPendingPreview(null);
      setPendingToken(null);
    } finally {
      setIsProcessing(false);
      lockRef.current = false;
    }
  };

  const handleRejectPopup = () => {
    setPendingPreview(null);
    setPendingToken(null);
    lockRef.current = false;
    startCamera();
  };

  const handleManualSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (manualCode.trim()) {
      handleQrDetected(manualCode.trim());
    }
  };

  const statusArabic = (st?: string) => {
    switch (st) {
      case "PRESENT":
        return "حاضر في الموعد";
      case "LATE":
        return "متأخر";
      case "EARLY_DEPARTURE":
        return "انصراف مبكر";
      case "LATE_AND_EARLY":
        return "تأخير وانصراف مبكر";
      default:
        return st || "-";
    }
  };

  return (
    <div className="min-h-screen bg-[#090D16] text-white" dir="rtl">
      <Navbar />

      <main className="max-w-xl mx-auto px-4 py-8">
        <div className="text-center mb-6">
          <div className="inline-flex items-center gap-2 bg-cyan-500/10 border border-cyan-500/20 px-3 py-1 rounded-full text-cyan-400 text-xs font-semibold mb-2">
            <Sparkles className="h-3.5 w-3.5" />
            <span>نظام المسح الآمن المتغير</span>
          </div>
          <h1 className="text-2xl font-bold tracking-tight">مسح رمز الحضور والانصراف (QR)</h1>
          <p className="text-gray-400 text-sm mt-1">
            وجّه الكاميرا نحو شاشة الكشك ثم راجع بياناتك وأكّد التسجيل
          </p>
        </div>

        {/* رسالة نجاح التسجيل */}
        {scanResult && (
          <div className="mb-6 glass-panel p-5 rounded-2xl border-emerald-500/30 bg-emerald-950/20 text-emerald-300">
            <div className="flex items-start gap-3">
              <CheckCircle2 className="h-6 w-6 text-emerald-400 flex-shrink-0 mt-0.5" />
              <div className="flex-1">
                <div className="flex items-center justify-between">
                  <h3 className="font-semibold text-white">
                    {scanResult.eventType === "CHECK_IN" ? "تم تأكيد تسجيل الحضور" : "تم تأكيد تسجيل الانصراف"}
                  </h3>
                  <span className="text-xs bg-emerald-500/20 text-emerald-400 px-2.5 py-0.5 rounded-full font-bold">
                    {statusArabic(scanResult.status)}
                  </span>
                </div>
                <p className="text-xs text-emerald-300/80 mt-1">
                  وقت التسجيل: {new Date(scanResult.eventTime).toLocaleTimeString("ar-EG")}
                </p>
                {scanResult.lateMinutes > 0 && (
                  <p className="text-xs text-amber-400 font-medium mt-1">
                    ⚠️ تأخير بمقدار {scanResult.lateMinutes} دقيقة
                  </p>
                )}
              </div>
            </div>
          </div>
        )}

        {/* رسالة الخطأ */}
        {errorMsg && (
          <div className="mb-6 glass-panel p-5 rounded-2xl border-red-500/30 bg-red-950/20 text-red-300">
            <div className="flex items-start gap-3">
              <XCircle className="h-6 w-6 text-red-400 flex-shrink-0 mt-0.5" />
              <div className="flex-1">
                <h3 className="font-semibold text-white">فشل التحقق</h3>
                <p className="text-xs text-red-300/90 mt-1">{errorMsg}</p>
              </div>
            </div>
          </div>
        )}

        {/* بطاقة الكاميرا */}
        <div className="glass-panel p-4 rounded-3xl border border-gray-800 shadow-2xl overflow-hidden relative">
          <div className="relative rounded-2xl overflow-hidden bg-black aspect-square flex items-center justify-center">
            <div id="reader" className="w-full h-full overflow-hidden" />

            <div className="pointer-events-none absolute inset-8 border border-white/10 rounded-2xl">
              <div className="absolute top-0 left-0 w-8 h-8 border-t-2 border-l-2 border-cyan-400 rounded-tl-lg" />
              <div className="absolute top-0 right-0 w-8 h-8 border-t-2 border-r-2 border-cyan-400 rounded-tr-lg" />
              <div className="absolute bottom-0 left-0 w-8 h-8 border-b-2 border-l-2 border-cyan-400 rounded-bl-lg" />
              <div className="absolute bottom-0 right-0 w-8 h-8 border-b-2 border-r-2 border-cyan-400 rounded-br-lg" />
              <div className="absolute left-2 right-2 h-0.5 bg-gradient-to-r from-transparent via-cyan-400 to-transparent shadow-[0_0_12px_#22D3EE]" />
            </div>

            {!isScanning && !isProcessing && !pendingPreview && (
              <div className="absolute inset-0 bg-gray-950/90 flex flex-col items-center justify-center p-6 text-center z-10 space-y-4">
                <div className="h-14 w-14 rounded-2xl bg-cyan-500/15 border border-cyan-500/30 flex items-center justify-center">
                  <Camera className="h-7 w-7 text-cyan-400" />
                </div>
                <div className="space-y-1 max-w-xs">
                  <h3 className="text-sm font-semibold text-white">تشغيل الكاميرا للمسح</h3>
                  <p className="text-xs text-gray-400">
                    {cameraError || "اضغط بالأسفل للسماح للكاميرا بالعمل ومسح رمز الحضور."}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={startCamera}
                  className="px-5 py-2.5 bg-cyan-600 hover:bg-cyan-500 text-xs font-semibold rounded-xl text-white shadow-lg shadow-cyan-500/25 flex items-center gap-2"
                >
                  <Camera className="h-4 w-4" />
                  <span>تشغيل / تفعيل الكاميرا</span>
                </button>
              </div>
            )}

            {isProcessing && (
              <div className="absolute inset-0 bg-black/75 backdrop-blur-sm flex flex-col items-center justify-center space-y-3 z-20">
                <div className="h-10 w-10 border-4 border-cyan-500 border-t-transparent rounded-full animate-spin" />
                <span className="text-xs font-medium text-gray-300">جاري التحقق من الرمز...</span>
              </div>
            )}
          </div>

          <div className="flex items-center justify-between mt-4 px-2">
            <div className="flex items-center gap-2 text-xs text-gray-400">
              <ShieldCheck className="h-4 w-4 text-emerald-400" />
              <span>حماية ضد التكرار والتصوير</span>
            </div>

            <button
              onClick={() => {
                setScanResult(null);
                setErrorMsg(null);
                startCamera();
              }}
              className="text-xs text-cyan-400 hover:text-cyan-300 flex items-center gap-1"
            >
              <RefreshCw className="h-3 w-3" />
              <span>إعادة المسح</span>
            </button>
          </div>
        </div>

        {/* إدخال يدوي للاختبار */}
        <div className="mt-8 pt-6 border-t border-gray-800">
          <details className="group">
            <summary className="text-xs font-medium text-gray-400 cursor-pointer hover:text-gray-300 flex items-center justify-between">
              <span>إدخال رمز الـ QR يدوياً (للاختبار)</span>
              <span className="transition group-open:rotate-180">▾</span>
            </summary>
            <form onSubmit={handleManualSubmit} className="mt-3 flex gap-2">
              <input
                type="text"
                value={manualCode}
                onChange={(e) => setManualCode(e.target.value)}
                placeholder="الصق رمز الـ QR هنا..."
                className="flex-1 px-3 py-2 bg-gray-900 border border-gray-700 rounded-xl text-xs text-white placeholder-gray-500 focus:outline-none focus:border-cyan-500"
              />
              <button
                type="submit"
                disabled={isProcessing || !manualCode.trim()}
                className="px-4 py-2 bg-cyan-600 hover:bg-cyan-500 text-xs font-semibold rounded-xl text-white disabled:opacity-50"
              >
                معاينة
              </button>
            </form>
          </details>
        </div>
      </main>

      {/* نافذة تأكيد الحضور/الانصراف (Popup Modal) */}
      {pendingPreview && (
        <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-md flex items-center justify-center p-4">
          <div className="w-full max-w-md glass-panel rounded-3xl border border-cyan-500/30 p-6 shadow-2xl space-y-5">
            <div className="flex items-center justify-between border-b border-gray-800 pb-4">
              <div className="flex items-center gap-3">
                <div className="h-11 w-11 rounded-2xl bg-cyan-500/15 border border-cyan-500/30 flex items-center justify-center">
                  <UserCheck className="h-6 w-6 text-cyan-400" />
                </div>
                <div>
                  <h2 className="text-lg font-bold text-white">تأكيد تسجيل العملية</h2>
                  <p className="text-xs text-gray-400">راجع بياناتك قبل الحفظ في النظام</p>
                </div>
              </div>
              <span
                className={`px-3 py-1 rounded-full text-xs font-bold ${
                  pendingPreview.eventType === "CHECK_IN"
                    ? "bg-emerald-500/20 text-emerald-400"
                    : "bg-amber-500/20 text-amber-400"
                }`}
              >
                {pendingPreview.eventType === "CHECK_IN" ? "تسجيل حضور" : "تسجيل انصراف"}
              </span>
            </div>

            <div className="space-y-3 bg-gray-900/70 rounded-2xl p-4 border border-gray-800 text-sm">
              <div className="flex justify-between items-center">
                <span className="text-gray-400">اسم الموظف:</span>
                <span className="font-semibold text-white">{pendingPreview.employeeName}</span>
              </div>
              <div className="flex justify-between items-center">
                <span className="text-gray-400">كود الموظف:</span>
                <span className="font-mono text-cyan-400">{pendingPreview.employeeCode}</span>
              </div>
              <div className="flex justify-between items-center">
                <span className="text-gray-400 flex items-center gap-1">
                  <Building2 className="h-3.5 w-3.5" /> القسم:
                </span>
                <span className="text-gray-200">{pendingPreview.departmentName || "-"}</span>
              </div>
              <div className="flex justify-between items-center">
                <span className="text-gray-400 flex items-center gap-1">
                  <Briefcase className="h-3.5 w-3.5" /> المسمى الوظيفي:
                </span>
                <span className="text-gray-200">{pendingPreview.jobTitleName || "-"}</span>
              </div>
              <div className="flex justify-between items-center">
                <span className="text-gray-400">الجلسة:</span>
                <span className="text-gray-200">{pendingPreview.sessionName || "-"}</span>
              </div>
              <div className="flex justify-between items-center">
                <span className="text-gray-400 flex items-center gap-1">
                  <Clock className="h-3.5 w-3.5" /> الوقت:
                </span>
                <span className="text-gray-200">
                  {new Date(pendingPreview.eventTime).toLocaleTimeString("ar-EG")}
                </span>
              </div>
              <div className="flex justify-between items-center pt-2 border-t border-gray-800">
                <span className="text-gray-400">الحالة:</span>
                <span className="font-bold text-emerald-400">{statusArabic(pendingPreview.status)}</span>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3 pt-1">
              <button
                type="button"
                onClick={handleRejectPopup}
                disabled={isProcessing}
                className="py-3 px-4 rounded-xl bg-red-500/15 hover:bg-red-500/25 border border-red-500/30 text-red-400 font-semibold text-sm transition"
              >
                رفض وإلغاء
              </button>
              <button
                type="button"
                onClick={handleConfirmPopup}
                disabled={isProcessing}
                className="py-3 px-4 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white font-semibold text-sm shadow-lg shadow-emerald-600/25 transition"
              >
                {isProcessing ? "جاري الحفظ..." : "موافق — تأكيد"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
