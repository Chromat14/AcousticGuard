import { useCallback, useEffect, useRef } from "react";
import WaveSurfer from "wavesurfer.js";
import RegionsPlugin from "wavesurfer.js/dist/plugins/regions.esm.js";

export function useWaveSurfer() {
  const originalWaveRef = useRef(null);
  const suspectWaveRef = useRef(null);
  const originalWsRef = useRef(null);
  const suspectWsRef = useRef(null);
  const originalRegionsRef = useRef(null);
  const suspectRegionsRef = useRef(null);
  const objectUrlsRef = useRef({ original: null, suspect: null });

  useEffect(() => {
    originalRegionsRef.current = RegionsPlugin.create();
    suspectRegionsRef.current = RegionsPlugin.create();

    originalWsRef.current = WaveSurfer.create({
      container: originalWaveRef.current,
      autoResize: true,
      waveColor: "#68736e",
      progressColor: "#c8f542",
      cursorColor: "#ffffff",
      height: 84,
      barWidth: 2,
      barGap: 3,
      barRadius: 2,
      normalize: true,
      plugins: [originalRegionsRef.current],
    });

    suspectWsRef.current = WaveSurfer.create({
      container: suspectWaveRef.current,
      autoResize: true,
      waveColor: "#68736e",
      progressColor: "#ef4444",
      cursorColor: "#ffffff",
      height: 84,
      barWidth: 2,
      barGap: 3,
      barRadius: 2,
      normalize: true,
      plugins: [suspectRegionsRef.current],
    });

    return () => {
      originalWsRef.current?.destroy();
      suspectWsRef.current?.destroy();
      Object.values(objectUrlsRef.current).forEach((url) => { if (url) URL.revokeObjectURL(url); });
      objectUrlsRef.current = { original: null, suspect: null };
    };
  }, []);

  const loadTrack = useCallback((file, type) => {
    const url = URL.createObjectURL(file);
    if (objectUrlsRef.current[type]) URL.revokeObjectURL(objectUrlsRef.current[type]);
    objectUrlsRef.current[type] = url;
    if (type === "original") {
      originalRegionsRef.current?.clearRegions();
      originalWsRef.current?.load(url);
    } else {
      suspectRegionsRef.current?.clearRegions();
      suspectWsRef.current?.load(url);
    }
  }, []);

  const togglePlayback = useCallback((type) => {
    if (type === "original") originalWsRef.current?.playPause();
    else suspectWsRef.current?.playPause();
  }, []);

  const seekTo = useCallback((type, seconds) => {
    const player = type === "original" ? originalWsRef.current : suspectWsRef.current;
    if (!player || !Number.isFinite(seconds)) return;
    player.setTime(Math.max(0, seconds));
    player.play();
  }, []);

  const clearMatchedRegions = useCallback(() => {
    originalRegionsRef.current?.clearRegions();
    suspectRegionsRef.current?.clearRegions();
  }, []);

  const addMatchedSegments = useCallback((segments = []) => {
    segments.forEach((segment) => {
      if (Number.isFinite(segment.origStartSec) &&
          Number.isFinite(segment.origEndSec) &&
          segment.origEndSec > segment.origStartSec) {
        originalRegionsRef.current?.addRegion({
          start: segment.origStartSec,
          end: segment.origEndSec,
          color: "rgba(239, 68, 68, 0.34)",
          drag: false,
          resize: false,
        });
      }

      if (Number.isFinite(segment.suspectStartSec) &&
          Number.isFinite(segment.suspectEndSec) &&
          segment.suspectEndSec > segment.suspectStartSec) {
        suspectRegionsRef.current?.addRegion({
          start: segment.suspectStartSec,
          end: segment.suspectEndSec,
          color: "rgba(239, 68, 68, 0.34)",
          drag: false,
          resize: false,
        });
      }
    });
  }, []);

  return {
    originalWaveRef,
    suspectWaveRef,
    loadTrack,
    togglePlayback,
    seekTo,
    clearMatchedRegions,
    addMatchedSegments,
  };
}
