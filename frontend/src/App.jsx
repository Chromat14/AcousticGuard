
import React, { useCallback, useEffect, useState } from "react";

import Header from "./components/Header";
import TrackCard from "./components/TrackCard";
import AnalysisReport from "./components/AnalysisReport";
import ComparisonHistory from "./components/ComparisonHistory";
import MusicologyInspector from "./components/MusicologyInspector";
import CatalogPanel from "./components/CatalogPanel";

import {
  compareTracks,
  getComparisonHistory,
} from "./services/audioService";

import { useWaveSurfer } from "./hooks/useWaveSurfer";
import "./App.css";

const WORKSPACES = [
  { id: "compare", label: "Compare", description: "Similarity analysis" },
  { id: "inspector", label: "Inspector", description: "Key and BPM analysis" },
  { id: "catalog", label: "Catalog Scanner", description: "Your reference library" },
];

function isYouTubeUrl(value) {
  if (!value?.trim()) return false;

  try {
    const parsed = new URL(value.trim());
    const hostname = parsed.hostname.toLowerCase();

    return [
      "youtube.com",
      "www.youtube.com",
      "m.youtube.com",
      "music.youtube.com",
      "youtu.be",
    ].includes(hostname);
  } catch {
    return false;
  }
}

export default function App() {
  const [activeWorkspace, setActiveWorkspace] = useState("compare");
  const [activeNav, setActiveNav] = useState("overview");

  const [originalFile, setOriginalFile] = useState(null);
  const [suspectFile, setSuspectFile] = useState(null);
  const [originalUrl, setOriginalUrl] = useState("");
  const [suspectUrl, setSuspectUrl] = useState("");

  const [report, setReport] = useState(null);
  const [history, setHistory] = useState([]);

  const [loading, setLoading] = useState(false);
  const [historyLoading, setHistoryLoading] = useState(true);
  const [historyError, setHistoryError] = useState("");
  const [historySyncedAt, setHistorySyncedAt] = useState(null);
  const [error, setError] = useState("");

  const {
    originalWaveRef,
    suspectWaveRef,
    loadTrack,
    togglePlayback,
    seekTo,
    clearMatchedRegions,
    addMatchedSegments,
  } = useWaveSurfer();

  const refreshHistory = useCallback(async () => {
    setHistoryLoading(true);
    setHistoryError("");

    try {
      const records = await getComparisonHistory();

      if (!Array.isArray(records)) {
        throw new Error("The history endpoint did not return an array.");
      }

      setHistory(records);
      setHistorySyncedAt(new Date());
    } catch (err) {
      console.error("History sync failed:", err);
      setHistoryError(
          err.message || "Could not synchronize comparison history."
      );
    } finally {
      setHistoryLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshHistory();
  }, [refreshHistory]);

  useEffect(() => {
    const updateActiveNavigation = () => {
      const activity = document.getElementById("activity");
      const workspace = document.getElementById(`workspace-${activeWorkspace}`);
      const overview = document.getElementById("overview");
      if (activity && activity.getBoundingClientRect().top <= 130 && activeWorkspace === "compare") {
        setActiveNav("activity");
      } else if (workspace && workspace.getBoundingClientRect().top <= 130) {
        setActiveNav(activeWorkspace);
      } else if (overview && overview.getBoundingClientRect().top <= 130) {
        setActiveNav("overview");
      }
    };
    window.addEventListener("scroll", updateActiveNavigation, { passive: true });
    updateActiveNavigation();
    return () => window.removeEventListener("scroll", updateActiveNavigation);
  }, [activeWorkspace]);

  const resetComparison = () => {
    setReport(null);
    clearMatchedRegions();
    setError("");
  };

  const handleFileChange = (file, trackType) => {
    if (!file) return;

    const isAudio = file.type.startsWith("audio/");
    const isMp4 =
        file.type === "video/mp4" ||
        file.name.toLowerCase().endsWith(".mp4");

    if (!isAudio && !isMp4) {
      setError("Please select a valid audio file or MP4 video.");
      return;
    }

    resetComparison();

    if (trackType === "original") {
      setOriginalFile(file);
      setOriginalUrl("");
    } else {
      setSuspectFile(file);
      setSuspectUrl("");
    }

    loadTrack(file, trackType);
  };

  const handleUrlChange = (value, trackType) => {
    resetComparison();

    if (trackType === "original") {
      setOriginalUrl(value);
      setOriginalFile(null);
    } else {
      setSuspectUrl(value);
      setSuspectFile(null);
    }
  };

  const originalReady = Boolean(
      originalFile || isYouTubeUrl(originalUrl)
  );

  const suspectReady = Boolean(
      suspectFile || isYouTubeUrl(suspectUrl)
  );

  const bothTracksReady = originalReady && suspectReady;

  const handleCompare = async () => {
    if (!bothTracksReady || loading) return;

    setLoading(true);
    setError("");
    setReport(null);
    clearMatchedRegions();

    const originalSource = originalFile
        ? { file: originalFile }
        : { url: originalUrl };

    const suspectSource = suspectFile
        ? { file: suspectFile }
        : { url: suspectUrl };

    try {
      const result = await compareTracks(
          originalSource,
          suspectSource
      );

      setReport(result);
      addMatchedSegments(result.matchedSegments || []);
      await refreshHistory();
    } catch (err) {
      console.error("Audio comparison failed:", err);

      setError(err.message?.includes("Failed to fetch")
          ? "We couldn't connect to the comparison service. Please try again."
          : (err.message || "We couldn't complete this comparison. Please try again."));
    } finally {
      setLoading(false);
    }
  };

  const handleWorkspaceChange = (workspace) => {
    setActiveNav(workspace);
    if (workspace === "overview") {
      setActiveWorkspace("compare");
      document.getElementById("overview")?.scrollIntoView({ behavior: "smooth", block: "start" });
      return;
    }
    if (workspace === "activity") {
      setActiveWorkspace("compare");
      window.setTimeout(() => document.getElementById("activity")?.scrollIntoView({ behavior: "smooth", block: "start" }), 80);
      return;
    }
    setActiveWorkspace(workspace);
    setError("");
    window.setTimeout(() => document.getElementById(`workspace-${workspace}`)?.scrollIntoView({ behavior: "smooth", block: "start" }), 40);
  };

  return (
      <main className="app-shell">
        <Header
            activeWorkspace={activeNav}
            onNavigate={handleWorkspaceChange}
        />

        <div className="app-container dashboard-container">
          <section className="dashboard-hero" id="overview">
            <div className="dashboard-hero-copy">
              <div className="eyebrow">
                AUDIO INTELLIGENCE WORKSPACE
              </div>

              <h1>
                Listen closer.
                <br />
                <span>Verify originality.</span>
              </h1>

              <p>
                Analyze musical identity, compare recordings, and
                investigate similarities with one integrated audio
                analysis workspace.
              </p>

              <div className="hero-actions">
                <button
                    className="hero-primary"
                    onClick={() => handleWorkspaceChange("compare")}
                >
                  Start comparing <span>↗</span>
                </button>

                <button
                    className="hero-secondary"
                    onClick={() => handleWorkspaceChange("inspector")}
                >
                  Inspect a track
                </button>
              </div>

              <div className="hero-capabilities">
                <span><i /> Melody analysis</span>
                <span><i /> Timbre comparison</span>
                <span><i /> Musical feature detection</span>
              </div>
            </div>

            <div className="hero-visual" aria-label="Audio analysis illustration">
              <div className="hero-visual-top">
                <span>ACOUSTIC SIGNAL</span>
                <span className="live-indicator">
                <i /> READY
              </span>
              </div>

              <div className="signal-visual">
                {Array.from({ length: 52 }, (_, index) => {
                  const height =
                      14 +
                      Math.abs(
                          Math.sin(index * 0.49) *
                          Math.cos(index * 0.17)
                      ) *
                      76;

                  return (
                      <span
                          key={index}
                          style={{ height: `${height}%` }}
                      />
                  );
                })}
              </div>

              <div className="hero-visual-bottom">
                <div>
                  <strong>Audio fingerprinting</strong>
                  <span>Signal feature extraction</span>
                </div>
                <span className="signal-icon">⌁</span>
              </div>
            </div>
          </section>

          <section className="toolkit-section">
            <div className="section-heading">
              <div>
                <div className="eyebrow">YOUR WORKSPACE</div>
                <h2>Audio analysis tools</h2>
              </div>
              <span className="section-note">SIX TOOLS · THREE WORKFLOWS</span>
            </div>

            <div className="toolkit-grid">
              <button
                  className={`toolkit-card ${activeWorkspace === "compare" ? "is-active" : ""}`}
                  onClick={() => handleWorkspaceChange("compare")}
              >
                <span className="toolkit-icon lime-icon">⇄</span>
                <strong>Track comparison</strong>
                <span>Compare melody, timbre, and matching segments.</span>
                <span className="toolkit-link">Open comparison ↗</span>
              </button>

              <button
                  className={`toolkit-card ${activeWorkspace === "inspector" ? "is-active" : ""}`}
                  onClick={() => handleWorkspaceChange("inspector")}
              >
                <span className="toolkit-icon">⌁</span>
                <strong>Musicology inspector</strong>
                <span>Identify musical key, BPM, notes, and pitch distribution.</span>
                <span className="toolkit-link">Inspect audio ↗</span>
              </button>

              <button
                  className={`toolkit-card ${activeWorkspace === "catalog" ? "is-active" : ""}`}
                  onClick={() => handleWorkspaceChange("catalog")}
              >
                <span className="toolkit-icon coral-icon">▤</span>
                <strong>Catalog scanner</strong>
                <span>Register original tracks and search for catalog matches.</span>
                <span className="toolkit-link">Open catalog ↗</span>
              </button>

              <button className="toolkit-card" onClick={() => handleWorkspaceChange("inspector")}>
                <span className="toolkit-icon lime-icon">♫</span>
                <strong>Key &amp; BPM finder</strong>
                <span>Read the detected musical key, tempo, and pitch profile.</span>
                <span className="toolkit-link">Find key and tempo ↗</span>
              </button>

              <button className="toolkit-card" onClick={() => handleWorkspaceChange("compare")}>
                <span className="toolkit-icon coral-icon">⌖</span>
                <strong>Matched timestamps</strong>
                <span>Review matching time ranges and confidence in comparison results.</span>
                <span className="toolkit-link">View match details ↗</span>
              </button>

              <button className="toolkit-card" onClick={() => handleWorkspaceChange("catalog")}>
                <span className="toolkit-icon lime-icon">▣</span>
                <strong>Artist Vault</strong>
                <span>Manage registered reference tracks and scan your music catalog.</span>
                <span className="toolkit-link">Open Artist Vault ↗</span>
              </button>
            </div>
          </section>

          <section className="workspace-section" id="workspace">
            <div className="workspace-heading">
              <div>
                <div className="eyebrow">ACTIVE WORKSPACE</div>
                <h2>
                  {WORKSPACES.find(
                      (item) => item.id === activeWorkspace
                  )?.label}
                </h2>
              </div>

              <div className="workspace-tabs">
                {WORKSPACES.map((workspace) => (
                    <button
                        key={workspace.id}
                        type="button"
                        className={
                          activeWorkspace === workspace.id ? "active" : ""
                        }
                        onClick={() => handleWorkspaceChange(workspace.id)}
                    >
                      {workspace.label}
                    </button>
                ))}
              </div>
            </div>

            <div id="workspace-compare" className={`workspace-view active-workspace-content ${activeWorkspace === "compare" ? "is-visible" : ""}`} aria-hidden={activeWorkspace !== "compare"}>
                  <div className="section-heading workspace-subheading">
                    <div>
                      <div className="eyebrow">SIMILARITY ANALYSIS</div>
                      <h3>Choose your tracks</h3>
                    </div>
                    <span className="section-note">
                  AUDIO FILES · MP4 · YOUTUBE URL
                </span>
                  </div>

                  <section className="track-grid">
                    <TrackCard
                        title="Original reference"
                        subtitle="The source recording"
                        accent="lime"
                        file={originalFile}
                        url={originalUrl}
                        waveRef={originalWaveRef}
                        onFile={(file) =>
                            handleFileChange(file, "original")
                        }
                        onUrl={(value) =>
                            handleUrlChange(value, "original")
                        }
                        onPlay={() => togglePlayback("original")}
                    />

                    <TrackCard
                        title="Suspect recording"
                        subtitle="The track being compared"
                        accent="red"
                        file={suspectFile}
                        url={suspectUrl}
                        waveRef={suspectWaveRef}
                        onFile={(file) =>
                            handleFileChange(file, "suspect")
                        }
                        onUrl={(value) =>
                            handleUrlChange(value, "suspect")
                        }
                        onPlay={() => togglePlayback("suspect")}
                    />
                  </section>

                  <div className="compare-row">
                    <div className="compare-hint">
                      {!originalReady || !suspectReady
                          ? "Add two audio sources to start the comparison."
                          : "Both tracks are ready for analysis."}
                    </div>

                    <button
                        className="compare-button"
                        onClick={handleCompare}
                        disabled={loading || !bothTracksReady}
                    >
                      {loading ? (
                          <>
                            <span className="spinner" />
                            ANALYZING TRACKS
                          </>
                      ) : (
                          <>
                            <span className="button-play">▶</span>
                            ANALYZE &amp; COMPARE
                          </>
                      )}
                    </button>
                  </div>

                  {error && (
                      <div className="alert alert-error" role="alert">
                        {error}
                      </div>
                  )}

                  {report && <AnalysisReport report={report} onSeekSegment={(track, seconds) => seekTo(track, seconds)} />}

                  <ComparisonHistory
                      history={history}
                      loading={historyLoading}
                      error={historyError}
                      syncedAt={historySyncedAt}
                      onRefresh={refreshHistory}
                  />
                </div>

            <div id="workspace-inspector" className={`workspace-view active-workspace-content ${activeWorkspace === "inspector" ? "is-visible" : ""}`} aria-hidden={activeWorkspace !== "inspector"}>
              <MusicologyInspector />
            </div>

            <div id="workspace-catalog" className={`workspace-view active-workspace-content ${activeWorkspace === "catalog" ? "is-visible" : ""}`} aria-hidden={activeWorkspace !== "catalog"}>
              <CatalogPanel />
            </div>
          </section>

          <footer className="footer">
            <span>ACOUSTICGUARD</span>
            <span>MUSIC SIMILARITY &amp; INTEGRITY ANALYSIS</span>
          </footer>
        </div>
      </main>
  );
}
