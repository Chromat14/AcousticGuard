
import React from "react";

const links = [
    { id: "overview", label: "Overview" },
    { id: "compare", label: "Compare" },
    { id: "inspector", label: "Inspector" },
    { id: "catalog", label: "Catalog" },
    { id: "activity", label: "Activity" },
];

export default function Header({
                                   activeWorkspace = "compare",
                                   onNavigate = () => {},
                               }) {
    return (
        <header className="topbar dashboard-topbar">
            <a
                className="brand"
                href="#overview"
                onClick={(event) => {
                    event.preventDefault();
                    onNavigate("overview");
                }}
                aria-label="AcousticGuard home"
            >
                <span className="brand-mark"><span /></span>
                <span>
          ACOUSTIC<span className="brand-light">GUARD</span>
        </span>
            </a>

            <nav className="main-navigation" aria-label="Main navigation">
                {links.map((link) => (
                    <button
                        key={link.id}
                        type="button"
                        className={activeWorkspace === link.id ? "active" : ""}
                        onClick={() => onNavigate(link.id)}
                    >
                        {link.label}
                    </button>
                ))}
            </nav>

            <div className="topbar-status">
                <span className="status-dot" />
                AUDIO WORKSPACE
            </div>
        </header>
    );
}
