package com.pathshala.stt;

import org.springframework.web.multipart.MultipartFile;

/**
 * Abstraction for Speech-to-Text providers.
 * Implementations: WhisperProvider, GoogleSTTProvider, etc.
 */
public interface SpeechToTextProvider {
    /**
     * Transcribes the given audio file to text.
     *
     * @param audioFile Audio file from multipart request
     * @return Plain text transcript
     */
    String transcribe(MultipartFile audioFile);
}
