package com.project.acousticguard.audio.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;

import java.io.File;
import java.nio.file.Files;
import java.util.UUID;

@Service
public class AudioPreprocessingService {

    public File convertToStandardWav(MultipartFile uploadedFile) throws Exception {
        File tempInput = Files.createTempFile("raw_" + UUID.randomUUID(), ".tmp").toFile();
        File tempWav = Files.createTempFile("norm_" + UUID.randomUUID(), ".wav").toFile();
        uploadedFile.transferTo(tempInput);

        AudioAttributes audio = new AudioAttributes();
        audio.setCodec("pcm_s16le");
        audio.setBitRate(705600);
        audio.setChannels(1);          // Mono channel for uniform DSP analysis
        audio.setSamplingRate(44100);  // Standard 44.1 kHz

        EncodingAttributes attrs = new EncodingAttributes();
        attrs.setOutputFormat("wav");
        attrs.setAudioAttributes(audio);

        Encoder encoder = new Encoder();
        encoder.encode(new MultimediaObject(tempInput), tempWav, attrs);

        tempInput.delete();
        return tempWav;
    }
}
