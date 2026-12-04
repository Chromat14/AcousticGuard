package com.project.acousticguard.audio.service;

import org.springframework.stereotype.Service;
import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class YoutubeAudioService {

    // Strict whitelist: captures ONLY the 11-character alphanumeric YouTube Video ID
    private static final Pattern YOUTUBE_ID_PATTERN = Pattern.compile(
            "^(?:https?://)?(?:www\\.|m\\.)?(?:youtube\\.com/(?:watch\\?v=|shorts/|embed/)|youtu\\.be/)([a-zA-Z0-9_-]{11})(?:[&?].*)?$"
    );

    public File downloadAndConvertToWav(String youtubeUrl) throws Exception {
        String cleanSafeUrl = sanitizeYoutubeUrl(youtubeUrl);
        String ytDlpExecutable = resolveYtDlpPath();

        Path tempDir = Files.createTempDirectory("yt_" + UUID.randomUUID());
        Path downloadedM4a = tempDir.resolve("raw.m4a");
        File outputWav = tempDir.resolve("normalized.wav").toFile();

        // 1. Download best M4A audio stream only
        ProcessBuilder pb = new ProcessBuilder(
                ytDlpExecutable,
                "--force-ipv4",
                "--socket-timeout", "10",
                "--retries", "1",
                "--no-playlist",
                "-f", "bestaudio[ext=m4a]/bestaudio",
                "-o", downloadedM4a.toString(),
                "--",
                cleanSafeUrl
        );

        pb.redirectErrorStream(true);

        Process process = pb.start();
        StringBuilder log = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) log.append(line).append("\n");
        }

        boolean finished = process.waitFor(60, TimeUnit.SECONDS);
        if (!finished || process.exitValue() != 0 || !downloadedM4a.toFile().exists()) {
            throw new RuntimeException("YouTube download failed: " + log);
        }

        // 2. Convert M4A -> Mono 44.1kHz WAV using JAVE2 (capped at first 90s for fast analysis)
        AudioAttributes audio = new AudioAttributes();
        audio.setCodec("pcm_s16le");
        audio.setBitRate(705600);
        audio.setChannels(1);
        audio.setSamplingRate(44100);

        EncodingAttributes attrs = new EncodingAttributes();
        attrs.setOutputFormat("wav");
        attrs.setDuration(90f);
        attrs.setAudioAttributes(audio);

        new Encoder().encode(new MultimediaObject(downloadedM4a.toFile()), outputWav, attrs);
        downloadedM4a.toFile().delete();

        return outputWav;
    }

    private String resolveYtDlpPath() {
        File direct = new File("tools/yt-dlp.exe");
        if (direct.exists()) return direct.getAbsolutePath();

        File nested = new File("acousticguard/tools/yt-dlp.exe");
        if (nested.exists()) return nested.getAbsolutePath();

        throw new IllegalStateException("yt-dlp.exe not found! Checked: "
                + direct.getAbsolutePath() + " and " + nested.getAbsolutePath());
    }

    private String sanitizeYoutubeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("YouTube URL cannot be empty.");
        }
        Matcher matcher = YOUTUBE_ID_PATTERN.matcher(rawUrl.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid YouTube URL format. Provide a valid youtube.com or youtu.be video link.");
        }
        String videoId = matcher.group(1);
        return String.join("/", "https://youtu.be", videoId);

    }

}
