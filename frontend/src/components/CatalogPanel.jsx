
import React, { useCallback, useEffect, useState } from "react";
import {
    getCatalogTracks,
    registerCatalogTrack,
    scanCatalog,
} from "../services/audioService";

function formatDate(value) {
    if (!value) return "—";
    const date = new Date(value);
    return Number.isNaN(date.getTime())
        ? value
        : date.toLocaleDateString();
}

function verdictLabel(value) {
    return String(value || "UNKNOWN")
        .replaceAll("_", " ")
        .toUpperCase();
}

function RiskBar({ value }) {
    const score = Math.max(0, Math.min(100, Number(value) || 0));

    return (
        <div className="risk-wrap">
            <div className="risk-label">
                <span>Overall risk</span>
                <strong>{score.toFixed(1)}%</strong>
            </div>
            <div className="risk-track">
                <span style={{ width: `${score}%` }} />
            </div>
        </div>
    );
}

export default function CatalogPanel() {
    const [tracks, setTracks] = useState([]);
    const [title, setTitle] = useState("");
    const [artist, setArtist] = useState("");
    const [file, setFile] = useState(null);
    const [suspect, setSuspect] = useState(null);
    const [matches, setMatches] = useState([]);

    const [loadingCatalog, setLoadingCatalog] = useState(true);
    const [registering, setRegistering] = useState(false);
    const [scanning, setScanning] = useState(false);

    const [message, setMessage] = useState("");
    const [error, setError] = useState("");

    const refresh = useCallback(async () => {
        setLoadingCatalog(true);
        try {
            const data = await getCatalogTracks();
            setTracks(Array.isArray(data) ? data : []);
        } catch (err) {
            console.error("Catalog request failed:", err);
            setError("We couldn't load your catalog. Please try again.");
        } finally {
            setLoadingCatalog(false);
        }
    }, []);

    useEffect(() => {
        refresh();
    }, [refresh]);

    async function handleRegister(event) {
        event.preventDefault();
        setMessage("");
        setError("");

        if (!title.trim() || !artist.trim() || !file) {
            setError("Enter the title, artist, and select an audio file.");
            return;
        }

        setRegistering(true);
        try {
            const result = await registerCatalogTrack({
                title: title.trim(),
                artist: artist.trim(),
                file,
            });

            setMessage(
                result?.message ||
                `Registered "${result?.title || title.trim()}" successfully.`
            );
            setTitle("");
            setArtist("");
            setFile(null);
            event.target.reset();
            await refresh();
        } catch (err) {
            console.error("Catalog registration failed:", err);
            setError(err.message?.includes("Failed to fetch")
                ? "We couldn't connect to the catalog service. Please try again."
                : (err.message || "We couldn't register this track. Please try again."));
        } finally {
            setRegistering(false);
        }
    }

    async function handleScan(event) {
        event.preventDefault();
        setMessage("");
        setError("");
        setMatches([]);

        if (!suspect) {
            setError("Select an audio file to scan against your catalog.");
            return;
        }

        setScanning(true);
        try {
            const result = await scanCatalog(suspect);
            const found = Array.isArray(result)
                ? result
                : result?.matches || [];

            setMatches(found);
            setMessage(
                found.length
                    ? `Scan complete. Found ${found.length} possible match(es).`
                    : "Scan complete. No catalog matches were returned."
            );
        } catch (err) {
            console.error("Catalog scan failed:", err);
            setError(err.message?.includes("Failed to fetch")
                ? "We couldn't connect to the catalog service. Please try again."
                : (err.message || "We couldn't scan this recording. Please try again."));
        } finally {
            setScanning(false);
        }
    }

    return (
        <section className="catalog-panel">
            <div className="section-heading">
                <div>
                    <p className="eyebrow">YOUR MUSIC LIBRARY</p>
                    <h2>Catalog scanner</h2>
                    <p className="section-description">
                        Register original tracks and scan audio against your catalog.
                    </p>
                </div>
                <button
                    type="button"
                    className="refresh-button"
                    onClick={refresh}
                    disabled={loadingCatalog}
                >
                    {loadingCatalog ? "Refreshing…" : "Refresh catalog"}
                </button>
            </div>

            <div className="catalog-grid">
                <form className="catalog-form" onSubmit={handleRegister}>
                    <h3>Register an original track</h3>
                    <p>Add a track to your reference catalog.</p>

                    <label htmlFor="catalog-title">Track title</label>
                    <input
                        id="catalog-title"
                        value={title}
                        onChange={(e) => setTitle(e.target.value)}
                        placeholder="Enter track title"
                        required
                    />

                    <label htmlFor="catalog-artist">Artist</label>
                    <input
                        id="catalog-artist"
                        value={artist}
                        onChange={(e) => setArtist(e.target.value)}
                        placeholder="Enter artist name"
                        required
                    />

                    <label className="upload-zone catalog-upload-zone" htmlFor="catalog-file">
                        <input
                            id="catalog-file"
                            type="file"
                            accept="audio/*,video/mp4,.mp4"
                            onChange={(e) => setFile(e.target.files?.[0] || null)}
                            required
                        />
                        <span className="upload-icon">↑</span>
                        <span className="upload-copy">
                            <strong>{file ? "Replace audio file" : "Choose original recording"}</strong>
                            <small>{file ? file.name : "MP3, WAV, M4A, AAC or MP4"}</small>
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

                    <button
                        className="primary-button"
                        type="submit"
                        disabled={registering}
                    >
                        {registering ? "Registering…" : "Register track"}
                    </button>
                </form>

                <form className="catalog-form" onSubmit={handleScan}>
                    <h3>Scan a suspect track</h3>
                    <p>Compare an audio file against your registered catalog.</p>

                    <label className="upload-zone catalog-upload-zone" htmlFor="catalog-suspect">
                        <input
                            id="catalog-suspect"
                            type="file"
                            accept="audio/*,video/mp4,.mp4"
                            onChange={(e) => setSuspect(e.target.files?.[0] || null)}
                            required
                        />
                        <span className="upload-icon">↑</span>
                        <span className="upload-copy">
                            <strong>{suspect ? "Replace suspect recording" : "Choose recording to scan"}</strong>
                            <small>{suspect ? suspect.name : "MP3, WAV, M4A, AAC or MP4"}</small>
                        </span>
                        <span className="browse-label">BROWSE</span>
                    </label>
                    {suspect && (
                        <div className="file-meta">
                            <span className="file-audio-icon">♫</span>
                            <span className="file-name" title={suspect.name}>{suspect.name}</span>
                            <span className="file-size">
                                {suspect.size < 1024 * 1024
                                    ? `${Math.round(suspect.size / 1024)} KB`
                                    : `${(suspect.size / (1024 * 1024)).toFixed(1)} MB`}
                            </span>
                        </div>
                    )}

                    <button
                        className="primary-button"
                        type="submit"
                        disabled={scanning}
                    >
                        {scanning ? "Scanning…" : "Scan catalog"}
                    </button>
                </form>
            </div>

            {(message || error) && (
                <div
                    className={`catalog-feedback ${error ? "is-error" : "is-success"}`}
                    role="status"
                >
                    {error || message}
                </div>
            )}

            {matches.length > 0 && (
                <div className="catalog-results">
                    <div className="section-heading">
                        <div>
                            <h3>Potential catalog matches</h3>
                            <p>Results returned by the catalog scan.</p>
                        </div>
                        <span>{matches.length} matches</span>
                    </div>

                    {matches.map((match, index) => (
                        <article
                            className="catalog-match"
                            key={match.trackId ?? `${match.title}-${index}`}
                        >
                            <div className="catalog-match-heading">
                                <div>
                                    <h4>{match.title || "Untitled track"}</h4>
                                    <p>{match.artistName || "Unknown artist"}</p>
                                </div>
                                <span className="catalog-verdict">
                  {verdictLabel(match.verdict)}
                </span>
                            </div>

                            <RiskBar value={match.overallRiskScore} />

                            <div className="catalog-scores">
                <span>
                  Melody similarity:{" "}
                    <strong>
                    {Number(match.melodySimilarityPercent || 0).toFixed(1)}%
                  </strong>
                </span>
                                <span>
                  Timbre similarity:{" "}
                                    <strong>
                    {Number(match.timbreSimilarityPercent || 0).toFixed(1)}%
                  </strong>
                </span>
                            </div>
                        </article>
                    ))}
                </div>
            )}

            <div className="catalog-list">
                <div className="section-heading">
                    <div>
                        <h3>Registered tracks</h3>
                        <p>Your saved reference catalog.</p>
                    </div>
                    <span>{tracks.length} tracks</span>
                </div>

                {loadingCatalog ? (
                    <p className="history-empty">Loading catalog…</p>
                ) : tracks.length === 0 ? (
                    <p className="history-empty">
                        No tracks registered yet. Add your first original track above.
                    </p>
                ) : (
                    <div className="history-table-wrap">
                        <table className="history-table">
                            <thead>
                            <tr>
                                <th>Track</th>
                                <th>Artist</th>
                                <th>Original file</th>
                                <th>BPM</th>
                                <th>Registered</th>
                            </tr>
                            </thead>
                            <tbody>
                            {tracks.map((track) => (
                                <tr key={track.id}>
                                    <td>{track.title}</td>
                                    <td>{track.artistName}</td>
                                    <td>{track.originalFileName || "—"}</td>
                                    <td>{track.bpm ?? "—"}</td>
                                    <td>{formatDate(track.registeredAt)}</td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </section>
    );
}
