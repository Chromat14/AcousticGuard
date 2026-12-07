
const API_BASE = "http://localhost:8080/api/v1";
const AUDIO_BASE = `${API_BASE}/audio`;

async function readError(response) {
  try {
    const contentType = response.headers.get("content-type") || "";

    if (contentType.includes("application/json")) {
      const body = await response.json();
      return (
          body.message ||
          body.error ||
          `Request failed (${response.status})`
      );
    }

    const message = await response.text();
    return message || `Request failed (${response.status})`;
  } catch {
    return `Request failed (${response.status})`;
  }
}

async function request(endpoint, options = {}) {
  const response = await fetch(endpoint, options);

  if (!response.ok) {
    throw new Error(await readError(response));
  }

  return response;
}

async function getJson(endpoint) {
  const response = await request(endpoint);
  return response.json();
}

async function postForm(endpoint, formData) {
  const response = await request(endpoint, {
    method: "POST",
    body: formData,
  });

  return response.json();
}

/* -----------------------------------------
   AUDIO COMPARISON
----------------------------------------- */

export async function compareTracks(original, suspect) {
  const formData = new FormData();

  if (original?.file) {
    formData.append("original", original.file);
  } else if (original?.url) {
    formData.append("originalUrl", original.url.trim());
  } else {
    throw new Error("Please provide an original track.");
  }

  if (suspect?.file) {
    formData.append("suspect", suspect.file);
  } else if (suspect?.url) {
    formData.append("suspectUrl", suspect.url.trim());
  } else {
    throw new Error("Please provide a suspect track.");
  }

  return postForm(`${AUDIO_BASE}/compare`, formData);
}

export async function getComparisonHistory() {
  return getJson(`${AUDIO_BASE}/history`);
}

export async function downloadPdfCertificate(reportId) {
  if (reportId === null || reportId === undefined || reportId === "") {
    throw new Error("A report ID is required to download the PDF.");
  }

  const response = await request(
      `${AUDIO_BASE}/history/${encodeURIComponent(reportId)}/pdf`
  );

  const blob = await response.blob();
  const objectUrl = URL.createObjectURL(blob);
  const link = document.createElement("a");

  link.href = objectUrl;
  link.download = `AcousticGuard_Report_${reportId}.pdf`;

  document.body.appendChild(link);
  link.click();
  link.remove();

  window.setTimeout(() => {
    URL.revokeObjectURL(objectUrl);
  }, 1000);
}

/* -----------------------------------------
   MUSIC ANALYSIS / INSPECTOR
----------------------------------------- */

export async function analyzeTrack(source) {
  const formData = new FormData();

  if (source instanceof File) {
    formData.append("file", source);
  } else if (source?.file) {
    formData.append("file", source.file);
  } else if (source?.url) {
    formData.append("url", source.url.trim());
  } else if (typeof source === "string" && source.trim()) {
    formData.append("url", source.trim());
  } else {
    throw new Error("Please provide an audio file or URL.");
  }

  return postForm(`${AUDIO_BASE}/analyze`, formData);
}

export async function getAnalysisHistory() {
  return getJson(`${AUDIO_BASE}/analyze/history`);
}

/* -----------------------------------------
   ARTIST VAULT / CATALOG
----------------------------------------- */

export async function getCatalogTracks() {
  return getJson(`${API_BASE}/catalog`);
}

export async function registerCatalogTrack(details, artist, file) {
  // Supports either an object or separate arguments.
  const data =
      details && typeof details === "object" && !(details instanceof File)
          ? details
          : { title: details, artist, file };

  if (!data.title?.trim()) {
    throw new Error("Please enter the track title.");
  }

  if (!data.artist?.trim()) {
    throw new Error("Please enter the artist name.");
  }

  if (!data.file) {
    throw new Error("Please select an audio file.");
  }

  const formData = new FormData();
  formData.append("title", data.title.trim());
  formData.append("artist", data.artist.trim());
  formData.append("file", data.file);

  return postForm(`${API_BASE}/catalog/register`, formData);
}

export async function scanCatalog(source) {
  const file = source instanceof File ? source : source?.file;

  if (!file) {
    throw new Error("Please select a suspect audio file to scan.");
  }

  const formData = new FormData();
  formData.append("suspect", file);

  return postForm(`${API_BASE}/catalog/scan`, formData);
}
