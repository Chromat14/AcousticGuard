package com.project.acousticguard.audio.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;
import ws.schild.jave.info.MultimediaInfo;

import java.io.File;
import java.nio.file.Files;
import java.util.Set;
import java.util.UUID;

@Service
public class AudioPreprocessingService {

    private static final long MAX_DURATION_MS = 10 * 60 * 1000L; // 10 minutes max
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "audio/mpeg", "audio/mp3", "audio/wav", "audio/x-wav", "audio/wave",
            "audio/mp4", "audio/x-m4a", "audio/aac", "audio/ogg", "audio/flac",
            "video/mp4", "application/octet-stream"
    );

    public File convertToStandardWav(MultipartFile uploadedFile) throws Exception {
        if (uploadedFile == null || uploadedFile.isEmpty()) {
            throw new IllegalArgumentException("Uploaded audio file cannot be empty.");
        }

        String contentType = uploadedFile.getContentType();
        if (contentType != null && !contentType.startsWith("audio/") && !ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Unsupported media type: " + contentType + ". Upload an MP3, WAV, M4A, AAC, or MP4 file.");
        }

        File tempInput = Files.createTempFile("raw_" + UUID.randomUUID(), ".tmp").toFile();
        File tempWav = Files.createTempFile("norm_" + UUID.randomUUID(), ".wav").toFile();

        try {
            uploadedFile.transferTo(tempInput);

            MultimediaObject source = new MultimediaObject(tempInput);
            MultimediaInfo info = source.getInfo();
            if (info.getAudio() == null) {
                throw new IllegalArgumentException("Uploaded file does not contain a valid audio stream.");
            }
            if (info.getDuration() > MAX_DURATION_MS) {
                throw new IllegalArgumentException("Audio duration exceeds the 10-minute maximum limit.");
            }

            AudioAttributes audio = new AudioAttributes();
            audio.setCodec("pcm_s16le");
            audio.setBitRate(705600);
            audio.setChannels(1);          // Mono channel for uniform DSP analysis
            audio.setSamplingRate(44100);  // Standard 44.1 kHz

            EncodingAttributes attrs = new EncodingAttributes();
            attrs.setOutputFormat("wav");
            attrs.setAudioAttributes(audio);

            new Encoder().encode(source, tempWav, attrs);
            return tempWav;
        } catch (Exception ex) {
            Files.deleteIfExists(tempWav.toPath());
            if (ex instanceof IllegalArgumentException) {
                throw ex;
            }
            throw new IllegalArgumentException("Unable to decode uploaded audio file: corrupted or unsupported format.");
        } finally {
            Files.deleteIfExists(tempInput.toPath());
        }
    }
}
