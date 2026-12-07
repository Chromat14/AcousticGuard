
import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
    analyzeTrack,
    getAnalysisHistory,
} from "../services/audioService";

const PITCH_CLASSES = [
    "C", "C#", "D", "D#", "E", "F",
    "F#", "G", "G#", "A", "A#", "B",
];

function formatDate(value) {
    if (!value) return "Date unavailable";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return "Date unavailable";

    return date.toLocaleString();
}

export default function MusicologyInspector() {
    const [mode, setMode] = useState("file");
    const [file, setFile] = useState(null);
    const [url, setUrl] = useState("");
    const [result, setResult] = useState(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");
    const [history, setHistory] = useState([]);
    const [historyLoading, setHistoryLoading] = useState(false);
    const [historyError, setHistoryError] = useState("");

    const distribution = result?.pitchClassDistribution || {};

    const chartValues = useMemo(
        () =>
            PITCH_CLASSES.map((note) => ({
                note,
                value: Number(distribution[note]) || 0,
            })),
        [distribution]
    );

    const maxValue = Math.max(
        1,
        ...chartValues.map((item) => item.value)
    );

    const refreshHistory = useCallback(async () => {
        setHistoryLoading(true);
        setHistoryError("");

        try {
            const data = await getAnalysisHistory();
            setHistory(Array.isArray(data) ? data : []);
        } catch (err) {
            console.error("Analysis history request failed:", err);
            setHistoryError("Analysis history is temporarily unavailable.");
        } finally {
            setHistoryLoading(false);
        }
    }, []);

    useEffect(() => {
        refreshHistory();
    }, [refreshHistory]);

    const submit = async (event) => {
        event.preventDefault();

        if (mode === "file" ? !file : !url.trim()) return;

        setLoading(true);
        setError("");
        setResult(null);

        try {
            const data = await analyzeTrack(
                mode === "file" ? { file } : { url: url.trim() }
            );

            setResult(data);
            await refreshHistory();
        } catch (err) {
            console.error("Track analysis failed:", err);
            setError(err.message?.includes("Failed to fetch")
                ? "We couldn't connect to the analysis service. Please try again."
                : (err.message || "We couldn't analyze this recording. Please check the file and try again."));
        } finally {
            setLoading(false);
        }
    };

    return (
        <section className="inspector-panel">
            <div className="section-heading">
                <div>
                    <h2>Single-track musicology inspector</h2>
                    <p className="panel-subtitle">
                        Inspect a recording's detected key, tempo, note sequence,
                        and pitch-class profile.
                    </p>
                </div>

                <span className="section-note">ONE TRACK · MUSICOLOGY</span>
            </div>

            <form className="inspector-input" onSubmit={submit}>
                <div className="source-tabs" role="tablist" aria-label="Track source">
                    <button
                        type="button"
                        role="tab"
                        aria-selected={mode === "file"}
                        className={mode === "file" ? "active" : ""}
                        onClick={() => setMode("file")}
                    >
                        Upload File
                    </button>

                    <button
                        type="button"
                        role="tab"
                        aria-selected={mode === "url"}
                        className={mode === "url" ? "active" : ""}
                        onClick={() => setMode("url")}
                    >
                        Paste YouTube URL
                    </button>
                </div>

                {mode === "file" ? (
                    <div className="inspector-upload-field">
                        <label className="upload-zone inspector-upload-zone">
                            <input
                                type="file"
                                accept="audio/*,video/mp4,.mp4"
                                onChange={(event) =>
                                    setFile(event.target.files?.[0] || null)
                                }
                            />
                            <span className="upload-icon">↑</span>
                            <span className="upload-copy">
                                <strong>{file ? "Replace audio file" : "Choose audio file"}</strong>
                                <small>{file ? "Select another recording if needed" : "MP3, WAV, M4A, AAC or MP4"}</small>
                            </span>
                            <span className="browse-label">BROWSE</span>
                        </label>
                        {file && (
                            <div className="file-meta">
                                <span className="file-audio-icon">♫</span>
                                <span className="file-name" title={file.name}>{file.name}</span>
                                <span className="file-size">
                                    {file.size < 1024 * 1024
                                        ? `${Math.round(file.size / 1024)} KB`
                                        : `${(file.size / (1024 * 1024)).toFixed(1)} MB`}
                                </span>
                            </div>
                        )}
                    </div>
                ) : (
                    <div className="url-entry">
                        <input
                            type="url"
                            value={url}
                            onChange={(event) => setUrl(event.target.value)}
                            placeholder="https://www.youtube.com/watch?v=..."
                        />
                        <small>Enter a public YouTube video URL.</small>
                    </div>
                )}

                <button
                    className="compare-button"
                    type="submit"
                    disabled={
                        loading || (mode === "file" ? !file : !url.trim())
                    }
                >
                    {loading ? (
                        <>
                            <span className="spinner" />
                            ANALYZING TRACK
                        </>
                    ) : (
                        "ANALYZE TRACK"
                    )}
                </button>
            </form>

            {error && (
                <div className="alert alert-error" role="alert">
                    {error}
                </div>
            )}

            {result && (
                <div className="inspector-results">
                    <div className="inspector-result-heading">
                        <div>
                            <span className="eyebrow">MUSICOLOGY PROFILE</span>
                            <h3>
                                {result.fileName ||
                                    file?.name ||
                                    "YouTube recording"}
                            </h3>
                        </div>

                        <span className="inspector-key">
              {result.detectedKey || "Key unavailable"}
            </span>
                    </div>

                    <div className="inspector-metrics">
                        <div className="metric-card">
                            <div className="metric-topline">
                                <span>DETECTED KEY</span>
                                <span>TONALITY</span>
                            </div>
                            <strong>{result.detectedKey || "—"}</strong>
                        </div>

                        <div className="metric-card">
                            <div className="metric-topline">
                                <span>TEMPO</span>
                                <span>BEATS / MIN</span>
                            </div>
                            <strong>
                                {result.bpm ?? "—"}
                                <small> BPM</small>
                            </strong>
                        </div>

                        <div className="metric-card">
                            <div className="metric-topline">
                                <span>NOTE EVENTS</span>
                                <span>EXTRACTED</span>
                            </div>
                            <strong>{result.totalDetectedNotes ?? "—"}</strong>
                        </div>
                    </div>

                    <div className="notes-panel">
                        <div className="segments-title">
                            <div>
                                <h3>Extracted note sequence</h3>
                                <p className="panel-subtitle">
                                    A preview of detected pitches in playback order.
                                </p>
                            </div>
                        </div>

                        <div className="note-chip-strip">
                            {(result.noteNamesPreview || []).length ? (
                                result.noteNamesPreview.map((note, index) => (
                                    <b key={`${note}-${index}`}>{note}</b>
                                ))
                            ) : (
                                <span className="empty-inline">
                  No note preview was returned.
                </span>
                            )}
                        </div>
                    </div>

                    <div className="pitch-chart-panel">
                        <div className="segments-title">
                            <div>
                                <h3>Pitch-class distribution</h3>
                                <p className="panel-subtitle">
                                    Relative activity across the twelve chromatic pitch classes.
                                </p>
                            </div>

                            <span className="segment-count">12 PITCH CLASSES</span>
                        </div>

                        <div
                            className="pitch-chart"
                            role="img"
                            aria-label="Pitch class distribution chart"
                        >
                            {chartValues.map(({ note, value }) => (
                                <div
                                    className="pitch-bar-column"
                                    key={note}
                                    title={`${note}: ${value}%`}
                                >
                  <span className="pitch-bar-value">
                    {value ? value.toFixed(1) : "0"}
                  </span>

                                    <div className="pitch-bar-track">
                    <span
                        style={{
                            height: `${(value / maxValue) * 100}%`,
                        }}
                    />
                                    </div>

                                    <b>{note}</b>
                                </div>
                            ))}
                        </div>
                    </div>
                </div>
            )}

            <div className="inspector-history">
                <div className="section-heading">
                    <div>
                        <h3>Analysis history</h3>
                        <p className="panel-subtitle">
                            Previously analyzed recordings.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="refresh-button"
                        onClick={refreshHistory}
                        disabled={historyLoading}
                    >
                        {historyLoading ? "Refreshing..." : "Refresh history"}
                    </button>
                </div>

                {historyError && (
                    <div className="alert alert-error" role="alert">
                        {historyError}
                    </div>
                )}

                {historyLoading && history.length === 0 ? (
                    <p className="empty-inline">Loading analysis history...</p>
                ) : history.length > 0 ? (
                    <div className="table-scroll">
                        <table className="history-table">
                            <thead>
                            <tr>
                                <th>Recording</th>
                                <th>Key</th>
                                <th>BPM</th>
                                <th>Detected notes</th>
                                <th>Analyzed</th>
                            </tr>
                            </thead>

                            <tbody>
                            {history.map((item) => (
                                <tr key={item.id}>
                                    <td className="filename-cell">
                                        {item.fileName || "Unknown recording"}
                                    </td>
                                    <td>{item.detectedKey || "—"}</td>
                                    <td>{item.bpm ?? "—"}</td>
                                    <td>{item.totalDetectedNotes ?? "—"}</td>
                                    <td>{formatDate(item.analyzedAt)}</td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                ) : (
                    <div className="history-empty">
                        <strong>No analysis history yet</strong>
                        <span>Analyzed recordings will appear here.</span>
                    </div>
                )}
            </div>
        </section>
    );
}
