import React from "react";

export default function Header() {
  return (
    <header className="topbar">
      <a className="brand" href="/" aria-label="AcousticGuard home">
        <span className="brand-mark"><span /></span>
        <span>ACOUSTIC<span className="brand-light">GUARD</span></span>
      </a>
      <div className="topbar-status">
        <span className="status-dot" />
        AUDIO ANALYSIS WORKSPACE
      </div>
    </header>
  );
}
