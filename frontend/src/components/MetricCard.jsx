import React from "react";

export default function MetricCard({ label, method, value, suffix = "%" }) {
  const shown = value === null || value === undefined || value === "" ? "—" : value;
  return (
    <div className="metric-card">
      <div className="metric-topline">
        <span>{label.toUpperCase()}</span>
        <span>{method}</span>
      </div>
      <div className="metric-value">{shown}<small>{suffix}</small></div>
      <div className="metric-caption">Similarity score</div>
    </div>
  );
}
