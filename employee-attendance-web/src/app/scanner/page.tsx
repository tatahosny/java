"use client";

import { useEffect, useRef, useState } from "react";
import Navbar from "@/components/Navbar";
import { submitQrScan } from "@/lib/api";
import { CheckCircle2, AlertTriangle, XCircle, Camera, RefreshCw, Sparkles, ShieldCheck } from "lucide-react";

export default function ScannerPage() {
  const [scanResult, setScanResult] = useState<any | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [isProcessing, setIsProcessing] = useState(false);
  const [isScanning, setIsScanning] = useState(false);
  const [cameraError, setCameraError] = useState<string | null>(null);
  const [manualCode, setManualCode] = useState("");
  const scannerRef = useRef<any>(null);

  const startCamera = async () => {
    setCameraError(null);
    try {
      if (typeof window !== "undefined" && !window.isSecureContext) {
        setCameraError("Camera access requires HTTPS or localhost. Open this site via http://localhost:3000 or HTTPS.");
        return;
      }
      if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        setCameraError("Camera API is not supported in this browser.");
        return;
      }

      // Explicitly prompt browser for camera permission first (with laptop/desktop fallback)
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
          ? (cameras.find((c) => /back|rear|environment/i.test(c.label))?.id || cameras[0].id)
          : { facingMode: "environment" };

      await scanner.start(
        cameraTarget,
        config,
        (decodedText: string) => {
          handleScanSuccess(decodedText);
        },
        () => {}
      );
      setIsScanning(true);
    } catch (err: any) {
      setIsScanning(false);
      const msg = err?.name === "NotAllowedError"
        ? "Camera permission was denied. Please allow camera access in your browser settings and click Start Camera."
        : (err?.message || "Could not start camera. Click 'Start Camera' to request permission.");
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

  const handleScanSuccess = async (tokenPayload: string) => {
    if (isProcessing) return;

    setIsProcessing(true);
    setErrorMsg(null);

    try {
      if (navigator.vibrate) {
        navigator.vibrate(100);
      }

      const res = await submitQrScan(tokenPayload);
      setScanResult(res);
    } catch (err: any) {
      setErrorMsg(err.message || "Failed to verify attendance token.");
    } finally {
      setIsProcessing(false);
    }
  };

  const handleManualSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (manualCode.trim()) {
      handleScanSuccess(manualCode.trim());
    }
  };

  return (
    <div className="min-h-screen bg-[#090D16] text-white">
      <Navbar />

      <main className="max-w-xl mx-auto px-4 py-8">
        <div className="text-center mb-6">
          <div className="inline-flex items-center space-x-2 bg-indigo-500/10 border border-indigo-500/20 px-3 py-1 rounded-full text-indigo-400 text-xs font-semibold uppercase tracking-wider mb-2">
            <Sparkles className="h-3.5 w-3.5" />
            <span>Dynamic Secure Scanning</span>
          </div>
          <h1 className="text-2xl font-bold tracking-tight">Scan Attendance QR</h1>
          <p className="text-gray-400 text-sm mt-1">
            Point your camera at the kiosk screen to record check-in or check-out
          </p>
        </div>

        {/* Scan Result Feedback Banner */}
        {scanResult && (
          <div className="mb-6 glass-panel p-5 rounded-2xl border-emerald-500/30 bg-emerald-950/20 text-emerald-300 animate-in fade-in duration-300">
            <div className="flex items-start space-x-3">
              <CheckCircle2 className="h-6 w-6 text-emerald-400 flex-shrink-0 mt-0.5" />
              <div className="flex-1">
                <div className="flex items-center justify-between">
                  <h3 className="font-semibold text-white">
                    {scanResult.eventType === "CHECK_IN" ? "Check-In Verified" : "Check-Out Verified"}
                  </h3>
                  <span className="text-xs bg-emerald-500/20 text-emerald-400 px-2.5 py-0.5 rounded-full font-bold">
                    {scanResult.status}
                  </span>
                </div>
                <p className="text-xs text-emerald-300/80 mt-1">
                  Recorded at: {new Date(scanResult.eventTime).toLocaleTimeString()}
                </p>
                {scanResult.lateMinutes > 0 && (
                  <p className="text-xs text-amber-400 font-medium mt-1">
                    ⚠️ Late by {scanResult.lateMinutes} minutes
                  </p>
                )}
              </div>
            </div>
          </div>
        )}

        {/* Error Feedback Banner */}
        {errorMsg && (
          <div className="mb-6 glass-panel p-5 rounded-2xl border-red-500/30 bg-red-950/20 text-red-300 animate-in fade-in duration-300">
            <div className="flex items-start space-x-3">
              <XCircle className="h-6 w-6 text-red-400 flex-shrink-0 mt-0.5" />
              <div className="flex-1">
                <h3 className="font-semibold text-white">Verification Failed</h3>
                <p className="text-xs text-red-300/90 mt-1">{errorMsg}</p>
              </div>
            </div>
          </div>
        )}

        {/* Camera Viewfinder Card */}
        <div className="glass-panel p-4 rounded-3xl border border-gray-800 shadow-2xl overflow-hidden relative">
          <div className="relative rounded-2xl overflow-hidden bg-black aspect-square flex items-center justify-center">
            {/* HTML5 QR Camera Container */}
            <div id="reader" className="w-full h-full overflow-hidden" />

            {/* Futuristic Viewfinder Reticles */}
            <div className="pointer-events-none absolute inset-8 border border-white/10 rounded-2xl">
              {/* Corner brackets */}
              <div className="absolute top-0 left-0 w-8 h-8 border-t-2 border-l-2 border-indigo-400 rounded-tl-lg" />
              <div className="absolute top-0 right-0 w-8 h-8 border-t-2 border-r-2 border-indigo-400 rounded-tr-lg" />
              <div className="absolute bottom-0 left-0 w-8 h-8 border-b-2 border-l-2 border-indigo-400 rounded-bl-lg" />
              <div className="absolute bottom-0 right-0 w-8 h-8 border-b-2 border-r-2 border-indigo-400 rounded-br-lg" />

              {/* Animated Laser Scanning Line */}
              <div className="absolute left-2 right-2 h-0.5 bg-gradient-to-r from-transparent via-indigo-400 to-transparent shadow-[0_0_12px_#818CF8] animate-laser" />
            </div>

            {/* Camera Permission / Inactive Overlay */}
            {!isScanning && !isProcessing && (
              <div className="absolute inset-0 bg-gray-950/90 flex flex-col items-center justify-center p-6 text-center z-10 space-y-4">
                <div className="h-14 w-14 rounded-2xl bg-indigo-500/15 border border-indigo-500/30 flex items-center justify-center">
                  <Camera className="h-7 w-7 text-indigo-400" />
                </div>
                <div className="space-y-1 max-w-xs">
                  <h3 className="text-sm font-semibold text-white">Camera Access Required</h3>
                  <p className="text-xs text-gray-400">
                    {cameraError || "Click below to allow camera permission and scan the attendance QR code."}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={startCamera}
                  className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 text-xs font-semibold rounded-xl text-white shadow-lg shadow-indigo-500/25 flex items-center space-x-2"
                >
                  <Camera className="h-4 w-4" />
                  <span>Start / Enable Camera</span>
                </button>
              </div>
            )}

            {/* Processing Overlay */}
            {isProcessing && (
              <div className="absolute inset-0 bg-black/75 backdrop-blur-sm flex flex-col items-center justify-center space-y-3 z-20">
                <div className="h-10 w-10 border-3 border-indigo-500 border-t-transparent rounded-full animate-spin" />
                <span className="text-xs font-medium text-gray-300">Validating Cryptographic Nonce...</span>
              </div>
            )}
          </div>

          <div className="flex items-center justify-between mt-4 px-2">
            <div className="flex items-center space-x-2 text-xs text-gray-400">
              <ShieldCheck className="h-4 w-4 text-emerald-400" />
              <span>Replay Protected & Rolling Nonce</span>
            </div>

            <button
              onClick={() => {
                setScanResult(null);
                setErrorMsg(null);
              }}
              className="text-xs text-indigo-400 hover:text-indigo-300 flex items-center space-x-1"
            >
              <RefreshCw className="h-3 w-3" />
              <span>Reset State</span>
            </button>
          </div>
        </div>

        {/* Manual Code Input / Testing Fallback */}
        <div className="mt-8 pt-6 border-t border-gray-800">
          <details className="group">
            <summary className="text-xs font-medium text-gray-400 cursor-pointer hover:text-gray-300 flex items-center justify-between">
              <span>Manual Token Entry (Development / Testing)</span>
              <span className="transition group-open:rotate-180">▾</span>
            </summary>
            <form onSubmit={handleManualSubmit} className="mt-3 flex space-x-2">
              <input
                type="text"
                value={manualCode}
                onChange={(e) => setManualCode(e.target.value)}
                placeholder="Paste QR JWT token here..."
                className="flex-1 px-3 py-2 bg-gray-900 border border-gray-700 rounded-xl text-xs text-white placeholder-gray-500 focus:outline-none focus:border-indigo-500"
              />
              <button
                type="submit"
                disabled={isProcessing || !manualCode.trim()}
                className="px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-xs font-semibold rounded-xl text-white disabled:opacity-50"
              >
                Submit
              </button>
            </form>
          </details>
        </div>
      </main>
    </div>
  );
}
