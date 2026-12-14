package org.haruyq.createmediasystems.api;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import net.minecraft.client.sounds.JOrbisAudioStream;

/** Client side: turns a stored file into mono 16-bit PCM, which is what a positioned sound needs. */
public final class ClipDecoder {
    private ClipDecoder() {
    }

    /** Mono 16-bit little-endian samples at {@code format}'s rate. */
    public record Pcm(AudioFormat format, byte[] bytes) {
        public double seconds() {
            return bytes.length / 2.0 / format.getSampleRate();
        }
    }

    public static Pcm decode(Path file) throws IOException {
        byte[] data = Files.readAllBytes(file);
        return decode(data);
    }

    public static Pcm decode(byte[] data) throws IOException {
        String format = AudioStore.format(data);
        if (format == null) {
            throw new IOException("Not a WAV or Ogg file");
        }
        return format.equals("wav") ? wav(data) : ogg(data);
    }

    private static Pcm wav(byte[] data) throws IOException {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(new ByteArrayInputStream(data))) {
            AudioFormat in = source.getFormat();
            AudioFormat target = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, in.getSampleRate(), 16,
                    in.getChannels(), in.getChannels() * 2, in.getSampleRate(), false);
            try (AudioInputStream pcm = in.matches(target) ? source : AudioSystem.getAudioInputStream(target, source)) {
                return mono(pcm.readAllBytes(), in.getSampleRate(), in.getChannels());
            }
        } catch (UnsupportedAudioFileException | IllegalArgumentException e) {
            throw new IOException("Unsupported WAV: " + e.getMessage(), e);
        }
    }

    private static Pcm ogg(byte[] data) throws IOException {
        InputStream in = new ByteArrayInputStream(data);
        try (JOrbisAudioStream decoder = new JOrbisAudioStream(in)) {
            AudioFormat format = decoder.getFormat();
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            while (true) {
                ByteBuffer chunk = decoder.read(16 * 1024);
                if (!chunk.hasRemaining()) {
                    break;
                }
                byte[] part = new byte[chunk.remaining()];
                chunk.get(part);
                all.writeBytes(part);
            }
            return mono(all.toByteArray(), format.getSampleRate(), format.getChannels());
        } catch (RuntimeException e) {
            throw new IOException("Corrupt Ogg file", e);
        }
    }

    /** Averages the channels of 16-bit little-endian {@code samples}. */
    static Pcm mono(byte[] samples, float rate, int channels) {
        AudioFormat format = new AudioFormat(rate, 16, 1, true, false);
        if (channels == 1) {
            return new Pcm(format, samples);
        }
        int frames = samples.length / (2 * channels);
        byte[] out = new byte[frames * 2];
        for (int f = 0; f < frames; f++) {
            int sum = 0;
            for (int c = 0; c < channels; c++) {
                int at = (f * channels + c) * 2;
                sum += (short) ((samples[at] & 0xff) | (samples[at + 1] << 8));
            }
            short average = (short) (sum / channels);
            out[f * 2] = (byte) average;
            out[f * 2 + 1] = (byte) (average >> 8);
        }
        return new Pcm(format, out);
    }
}
