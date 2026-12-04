import React from "react";
import WaveformPlayer from "./WaveformPlayer";

function formatFileSize(bytes) {
  if (!Number.isFinite(bytes)) return "";
  return bytes < 1024 * 1024
    ? `${Math.round(bytes / 1024)} KB`
    : `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export default function TrackCard({
  title, subtitle, accent, file, waveRef, onFile, onPlay,
}) {
  return (
    <article className={`track-card track-${accent}`}>
      <div className="track-card-header">
        <div className="track-label">
          <h3>{title}</h3>
          <p>{subtitle}</p>
        </div>
        <span className="track-indicator" />
      </div>

      <label className="upload-zone">
        <input
          type="file"
          accept="audio/*"
          onChange={(event) => {
            onFile(event.target.files?.[0]);
            event.target.value = "";
          }}
        />
        <span className="upload-icon">↑</span>
        <span className="upload-copy">
          <strong>{file ? "Replace audio file" : "Choose audio file"}</strong>
          <small>{file ? "Select another track if needed" : "Browse your device to upload"}</small>
        </span>
        <span className="browse-label">BROWSE</span>
      </label>

      {file && (
        <div className="file-meta">
          <span className="file-audio-icon">♫</span>
          <span className="file-name" title={file.name}>{file.name}</span>
          <span className="file-size">{formatFileSize(file.size)}</span>
        </div>
      )}

      <WaveformPlayer waveRef={waveRef} disabled={!file} onPlay={onPlay} />
    </article>
  );
}
