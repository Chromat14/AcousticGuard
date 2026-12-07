
import React, { useState } from "react";
import WaveformPlayer from "./WaveformPlayer";

function formatFileSize(bytes) {
    if (!Number.isFinite(bytes)) return "";

    return bytes < 1024 * 1024
        ? `${Math.round(bytes / 1024)} KB`
        : `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export default function TrackCard({
                                      title,
                                      subtitle,
                                      accent,
                                      file,
                                      url,
                                      waveRef,
                                      onFile,
                                      onUrl,
                                      onPlay,
                                  }) {
    const [sourceMode, setSourceMode] = useState(
        url ? "url" : "file"
    );

    const switchMode = (mode) => {
        setSourceMode(mode);
        onUrl("");
    };

    return (
        <article className={`track-card track-${accent}`}>
            <div className="track-card-header">
                <div className="track-label">
                    <h3>{title}</h3>
                    <p>{subtitle}</p>
                </div>

                <span className="track-indicator" />
            </div>

            <div className="source-toggle">
                <button
                    type="button"
                    className={sourceMode === "file" ? "active" : ""}
                    onClick={() => switchMode("file")}
                >
                    Upload file
                </button>

                <button
                    type="button"
                    className={sourceMode === "url" ? "active" : ""}
                    onClick={() => switchMode("url")}
                >
                    YouTube URL
                </button>
            </div>

            {sourceMode === "file" ? (
                <>
                    <label className="upload-zone">
                        <input
                            type="file"
                            accept="audio/*,video/mp4,.mp4"
                            onChange={(event) => {
                                const selectedFile = event.target.files?.[0];

                                if (selectedFile) {
                                    onFile(selectedFile);
                                }

                                event.target.value = "";
                            }}
                        />

                        <span className="upload-icon">↑</span>

                        <span className="upload-copy">
              <strong>
                {file ? "Replace audio file" : "Choose audio file"}
              </strong>

              <small>
                {file
                    ? "Select another track if needed"
                    : "Browse your device to upload"}
              </small>
            </span>

                        <span className="browse-label">BROWSE</span>
                    </label>

                    {file && (
                        <div className="file-meta">
                            <span className="file-audio-icon">♫</span>

                            <span className="file-name" title={file.name}>
                {file.name}
              </span>

                            <span className="file-size">
                {formatFileSize(file.size)}
              </span>
                        </div>
                    )}
                </>
            ) : (
                <div className="url-zone">
                    <label className="url-label">
                        YouTube video link
                    </label>

                    <input
                        type="url"
                        className="url-input"
                        placeholder="https://www.youtube.com/watch?v=..."
                        value={url || ""}
                        onChange={(event) => onUrl(event.target.value)}
                    />

                    <p className="url-help">
                        Enter a public YouTube video URL.
                    </p>
                </div>
            )}

            {/* IMPORTANT: Keep this mounted at all times.
          useWaveSurfer requires its DOM container during initialization. */}
            <WaveformPlayer
                waveRef={waveRef}
                disabled={!file}
                onPlay={onPlay}
            />
        </article>
    );
}
