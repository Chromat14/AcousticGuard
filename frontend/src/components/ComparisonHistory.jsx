import React, { useState } from "react";
import { downloadPdfCertificate } from "../services/audioService";

const COLUMNS = [
  ["originalFileName", "Original Track"],
  ["suspectFileName", "Suspect Track"],
  ["melodySimilarityPercent", "Melody %"],
  ["timbreSimilarityPercent", "Timbre %"],
  ["verdict", "Verdict"],
  ["comparedAt", "Date"],
];

function cleanFileName(value) {
  if (!value) return "—";
  // Removes a UUID (with or without hyphens) when it prefixes a filename.
  return String(value)
    .replace(/^uuid[_-]/i, "")
    .replace(/^[0-9a-f]{8}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{12}[_-]/i, "");
}

function formatDate(value) {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? String(value)
    : date.toLocaleString(undefined, {
        year: "numeric", month: "short", day: "2-digit",
        hour: "2-digit", minute: "2-digit",
      });
}

function displayCell(key, value) {
  if (key === "originalFileName" || key === "suspectFileName") return cleanFileName(value);
  if (key === "comparedAt") return formatDate(value);
  if (value === null || value === undefined || value === "") return "—";
  if (key === "verdict") return String(value).replaceAll("_", " ");
  return String(value);
}

function HistoryRow({ row }) {
  const [downloading, setDownloading] = useState(false);
  const [feedback, setFeedback] = useState("");

  const handleDownload = async () => {
    if (row.id === null || row.id === undefined) {
      setFeedback("Missing record ID");
      return;
    }
    setDownloading(true);
    setFeedback("");
    try {
      await downloadPdfCertificate(row.id);
      setFeedback("Downloaded");
    } catch (err) {
      setFeedback("Download failed");
      console.error("History PDF download failed:", err);
    } finally {
      setDownloading(false);
    }
  };

  return (
    <tr>
      {COLUMNS.map(([key]) => (
        <td key={key} className={key.toLowerCase().includes("filename") ? "filename-cell" : ""}>
          {displayCell(key, row[key])}
        </td>
      ))}
      <td className="history-action-cell">
        <button className="row-pdf-button" type="button" onClick={handleDownload} disabled={downloading || row.id == null}>
          {downloading ? "…" : "PDF"}
        </button>
        {feedback && <span className="row-feedback">{feedback}</span>}
      </td>
    </tr>
  );
}

export default function ComparisonHistory({ history, loading, error, syncedAt, onRefresh }) {
  return (
    <section className="history-panel">
      <div className="section-heading">
        <div>
          <h2>Comparison history</h2>
        </div>
        <button className="refresh-button" type="button" onClick={onRefresh} disabled={loading}>
          ↻ {loading ? "SYNCING…" : "REFRESH"}
        </button>
      </div>

      <div className="sync-line" role="status">
        <span className={`sync-dot ${error ? "sync-error" : loading ? "sync-pending" : "sync-ok"}`} />
        {loading
          ? "Syncing with database…"
          : error
            ? `Sync issue: ${error}`
            : syncedAt
              ? `Synced successfully · ${syncedAt.toLocaleTimeString()}`
              : "Waiting for first database sync"}
      </div>

      {history.length > 0 ? (
        <div className="table-scroll">
          <table className="history-table">
            <thead>
              <tr>
                {COLUMNS.map(([key, label]) => <th key={key}>{label}</th>)}
                <th>Certificate</th>
              </tr>
            </thead>
            <tbody>
              {history.map((row, index) => (
                <HistoryRow key={row.id ?? index} row={row} />
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="history-empty">
          <span className="history-empty-icon">≋</span>
          <strong>{loading ? "Loading comparison history…" : "No comparisons recorded yet"}</strong>
          <span>{error ? "The history could not be retrieved from the backend." : "Saved analysis records will appear here."}</span>
        </div>
      )}

      <div className="history-footnote">
        {history.length} {history.length === 1 ? "record" : "records"} · Source: Spring Boot / PostgreSQL
      </div>
    </section>
  );
}
