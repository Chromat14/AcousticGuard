import React from "react";

export default function WaveformPlayer({ waveRef, disabled, onPlay }) {
  return (
    <>
      <div className="waveform-wrap">
        <div className="waveform-label">
          <span>WAVEFORM</span>
          <span>{disabled ? "AWAITING AUDIO" : "READY"}</span>
        </div>
        <div ref={waveRef} className="waveform" />
      </div>
      <button type="button" className="play-button" onClick={onPlay} disabled={disabled}>
        <span>▶</span> PLAY / PAUSE
      </button>
    </>
  );
}
