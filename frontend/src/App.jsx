import React, { useCallback, useEffect, useState } from "react";
import Header from "./components/Header";
import TrackCard from "./components/TrackCard";
import AnalysisReport from "./components/AnalysisReport";
import ComparisonHistory from "./components/ComparisonHistory";
import { compareTracks, getComparisonHistory } from "./services/audioService";
import { useWaveSurfer } from "./hooks/useWaveSurfer";
import "./App.css";

export default function App() {
  const [originalFile, setOriginalFile] = useState(null);
  const [suspectFile, setSuspectFile] = useState(null);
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
      setHistoryError(err.message || "Could not synchronize comparison history.");
    } finally {
      setHistoryLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshHistory();
  }, [refreshHistory]);

  const handleFileChange = (file, trackType) => {
    if (!file) return;

    if (!file.type.startsWith("audio/")) {
      setError("Please select a valid audio file.");
      return;
    }

    setError("");
    setReport(null);
    clearMatchedRegions();

    if (trackType === "original") {
      setOriginalFile(file);
    } else {
      setSuspectFile(file);
    }

    loadTrack(file, trackType);
  };

  const handleCompare = async () => {
    if (!originalFile || !suspectFile || loading) return;

    setLoading(true);
    setError("");
    setReport(null);
    clearMatchedRegions();

    try {
      const result = await compareTracks(originalFile, suspectFile);
      setReport(result);
      addMatchedSegments(result.matchedSegments || []);
      await refreshHistory();
    } catch (err) {
      console.error("Audio comparison failed:", err);
      setError(
        err.message?.includes("Failed to fetch")
          ? "Could not reach the Spring Boot backend. Confirm that it is running on port 8080."
          : `Comparison failed: ${err.message}`
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="app-shell">
      <div className="app-container">
        <Header />

        <section className="intro">
          <div className="eyebrow">MUSIC INTEGRITY / TRACK COMPARISON</div>
          <h1>
            Listen closer.
            <br />
            <span>Compare precisely.</span>
          </h1>
          <p>
            Compare recordings, inspect their waveforms, and identify matching
            musical segments using audio feature analysis.
          </p>
        </section>

        <section className="section-heading">
          <div>
            <div className="eyebrow">01 / INPUT SOURCES</div>
            <h2>Choose your tracks</h2>
          </div>
          <span className="section-note">AUDIO FILES · WAV, MP3, AND MORE</span>
        </section>

        <section className="track-grid">
          <TrackCard
            number="01"
            title="Original reference"
            subtitle="The source recording"
            accent="lime"
            file={originalFile}
            waveRef={originalWaveRef}
            onFile={(file) => handleFileChange(file, "original")}
            onPlay={() => togglePlayback("original")}
          />
          <TrackCard
            number="02"
            title="Suspect recording"
            subtitle="The track being compared"
            accent="red"
            file={suspectFile}
            waveRef={suspectWaveRef}
            onFile={(file) => handleFileChange(file, "suspect")}
            onPlay={() => togglePlayback("suspect")}
          />
        </section>

        <div className="compare-row">
          <div className="compare-hint">
            {!originalFile || !suspectFile
              ? "Add both audio files to start the comparison."
              : "Both tracks are ready for analysis."}
          </div>
          <button
            className="compare-button"
            onClick={handleCompare}
            disabled={loading || !originalFile || !suspectFile}
          >
            {loading ? (
              <>
                <span className="spinner" /> ANALYZING TRACKS
              </>
            ) : (
              <>
                <span className="button-play">▶</span> ANALYZE &amp; COMPARE
              </>
            )}
          </button>
        </div>

        {error && <div className="alert alert-error" role="alert">{error}</div>}

        {report && <AnalysisReport report={report} />}

        <ComparisonHistory
          history={history}
          loading={historyLoading}
          error={historyError}
          syncedAt={historySyncedAt}
          onRefresh={refreshHistory}
        />

        <footer className="footer">
          <span>ACOUSTICGUARD</span>
          <span>MUSIC SIMILARITY &amp; INTEGRITY ANALYSIS</span>
        </footer>
      </div>
    </main>
  );
}
