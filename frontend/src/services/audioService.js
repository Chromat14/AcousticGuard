const API_BASE = "http://localhost:8080/api/v1/audio";

async function readError(response) {
  try {
    const body = await response.json();
    return body.message || body.error || `Request failed (${response.status})`;
  } catch {
    return `Request failed (${response.status})`;
  }
}

export async function compareTracks(originalFile, suspectFile) {
  const formData = new FormData();
  formData.append("original", originalFile);
  formData.append("suspect", suspectFile);

  const response = await fetch(`${API_BASE}/compare`, {
    method: "POST",
    body: formData,
  });

  if (!response.ok) throw new Error(await readError(response));
  return response.json();
}

export async function getComparisonHistory() {
  const response = await fetch(`${API_BASE}/history`);
  if (!response.ok) throw new Error(await readError(response));
  return response.json();
}

export async function downloadPdfCertificate(reportId) {
  if (reportId === null || reportId === undefined || reportId === "") {
    throw new Error("A report ID is required to download the PDF.");
  }

  const response = await fetch(`${API_BASE}/history/${encodeURIComponent(reportId)}/pdf`);
  if (!response.ok) throw new Error(await readError(response));

  const blob = await response.blob();
  const objectUrl = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = objectUrl;
  link.download = `AcousticGuard_Report_${reportId}.pdf`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1000);
}
