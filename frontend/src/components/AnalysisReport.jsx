import React, { useState } from "react";
import MetricCard from "./MetricCard";
import { downloadPdfCertificate } from "../services/audioService";

const VERDICTS = {
  DIRECT_COPY: { label: "Direct copy", tone: "danger" },
  MELODIC_PLAGIARISM: { label: "Melodic plagiarism", tone: "danger" },
  AUDIO_SAMPLED: { label: "Audio sampled", tone: "warning" },
  STYLISTICALLY_SIMILAR: { label: "Stylistically similar", tone: "info" },
};

export default function AnalysisReport({ report, onSeekSegment }) {
  const [pdfLoading, setPdfLoading] = useState(false);
  const [pdfMessage, setPdfMessage] = useState("");
  const verdict = VERDICTS[report?.verdict] || {
    label: report?.verdict?.replaceAll("_", " ") || "Analysis complete",
    tone: "success",
  };
  const segments = report?.matchedSegments || [];

  const handlePdfDownload = async () => {
    if (!report?.reportId) {
      setPdfMessage("This report does not include a report ID, so its PDF cannot be requested.");
      return;
    }

    setPdfLoading(true);
    setPdfMessage("");
    try {
      await downloadPdfCertificate(report.reportId);
      setPdfMessage("PDF certificate downloaded.");
    } catch (err) {
      console.error("PDF certificate download failed:", err);
      setPdfMessage("We couldn't download the certificate. Please try again.");
    } finally {
      setPdfLoading(false);
    }
  };

  return (
      <section className="report-panel">
        <div className="section-heading report-heading">
          <div>
            <h2>Analysis results</h2>
          </div>
          <div className="verdict-actions"><span className={`verdict verdict-${verdict.tone}`}>{verdict.label}</span><button className="pdf-button" type="button" onClick={handlePdfDownload} disabled={pdfLoading}>{pdfLoading ? "PREPARING PDF…" : "↓ DOWNLOAD PDF CERTIFICATE"}</button></div>
        </div>

        {report.aiSummary && (
            <div className="ai-summary">
              <div className="ai-summary-heading">
                <span className="summary-mark">“</span>
                <span>FORENSIC MUSICOLOGY ASSESSMENT</span>
              </div>
              <p>{report.aiSummary}</p>
            </div>
        )}

        <div className="metric-grid">
          <MetricCard label="Melody similarity" method="DTW" value={report.melodySimilarityPercent} />
          <MetricCard label="Timbre similarity" method="MFCC" value={report.timbreSimilarityPercent} />
          <div className="metric-card">
            <div className="metric-topline"><span>TEMPO</span><span>BPM</span></div>
            <div className="tempo-values">
              <strong>{report.originalBpm ?? "—"}</strong>
              <span>VS</span>
              <strong>{report.suspectBpm ?? "—"}</strong>
            </div>
            <div className="metric-caption">Original / Suspect</div>
          </div>
          <div className="metric-card key-metric"><div className="metric-topline"><span>MUSICAL KEY</span><span>KEY DETECTION</span></div><div className="key-values"><strong>{report.originalKey || "—"}</strong><span>VS</span><strong>{report.suspectKey || "—"}</strong></div><div className="metric-caption">Original / Suspect</div></div>
        </div>
        {(report.originalNotesPreview?.length || report.suspectNotesPreview?.length) ? <div className="notes-panel"><div className="segments-title"><div><h3>Extracted note sequences</h3><p className="panel-subtitle">Pitch features detected from each recording.</p></div></div><div className="note-sequence"><span>ORIGINAL</span><div>{(report.originalNotesPreview||[]).map((note,i)=><b key={`o-${i}`}>{note}</b>)}</div></div><div className="note-sequence"><span>SUSPECT</span><div>{(report.suspectNotesPreview||[]).map((note,i)=><b key={`s-${i}`}>{note}</b>)}</div></div></div>:null}

        <div className="segments">
          <div className="segments-title">
            <div><div className="eyebrow">MATCH DETAILS</div><h3>Detected segments</h3></div>
            <span className="segment-count">{segments.length} MATCHES</span>
          </div>

          {segments.length ? (
              <div className="segment-list">
                {segments.map((segment, index) => (
                    <div className="segment-row" key={`${segment.origStartSec}-${segment.suspectStartSec}-${index}`}>

                      <button type="button" className="segment-location segment-seek" onClick={() => onSeekSegment?.("original", segment.origStartSec)} title="Play original match">
                        <span>ORIGINAL · PLAY MATCH</span>
                        <strong>{segment.origStartSec}s – {segment.origEndSec}s</strong>
                      </button>
                      <button type="button" className="segment-location segment-seek" onClick={() => onSeekSegment?.("suspect", segment.suspectStartSec)} title="Play suspect match">
                        <span>SUSPECT · PLAY MATCH</span>
                        <strong>{segment.suspectStartSec}s – {segment.suspectEndSec}s</strong>
                      </button>
                      <div className="confidence">
                        <strong>{segment.confidenceScore ?? "—"}%</strong>
                        <span>CONFIDENCE</span>
                      </div>
                    </div>
                ))}
              </div>
          ) : (
              <p className="empty-inline">No matched segments were returned for this comparison.</p>
          )}

          <p className="match-legend"><span /> Red waveform regions indicate detected matches.</p>
        </div>

        {pdfMessage && <p className="action-feedback" role="status">{pdfMessage}</p>}
      </section>
  );
}
