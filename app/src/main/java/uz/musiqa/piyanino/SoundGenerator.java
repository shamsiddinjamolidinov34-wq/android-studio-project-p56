package uz.musiqa.piyanino;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SoundGenerator {
    private static final int SAMPLE_RATE = 44100;
    private Instrument currentInstrument = Instrument.PIANO;
    private final Map<Integer, NoteThread> activeNotes = new ConcurrentHashMap<>();

    public void setInstrument(Instrument instrument) {
        stopAll();
        this.currentInstrument = instrument;
    }

    public Instrument getInstrument() {
        return currentInstrument;
    }

    public void startNote(int midiNote) {
        stopNote(midiNote);
        NoteThread thread = new NoteThread(midiNote, currentInstrument);
        activeNotes.put(midiNote, thread);
        thread.start();
    }

    public void stopNote(int midiNote) {
        NoteThread thread = activeNotes.remove(midiNote);
        if (thread != null) {
            thread.releaseKey();
        }
    }

    public void stopAll() {
        for (Integer key : activeNotes.keySet()) {
            stopNote(key);
        }
    }

    private static class NoteThread extends Thread {
        private final int midiNote;
        private final Instrument instrument;
        private volatile boolean isPressed = true;
        private volatile long releaseSample = -1;

        NoteThread(int midiNote, Instrument instrument) {
            this.midiNote = midiNote;
            this.instrument = instrument;
        }

        void releaseKey() {
            this.isPressed = false;
        }

        @Override
        public void run() {
            int minBuffer = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
            );
            int chunkSamples = Math.max(minBuffer / 2, 1024);

            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(chunkSamples * 4)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();

            track.play();

            double baseFreq = 440.0 * Math.pow(2.0, (midiNote - 69) / 12.0);
            short[] buffer = new short[chunkSamples];
            long sampleIndex = 0;
            boolean finished = false;

            while (!finished) {
                if (!isPressed && releaseSample < 0) {
                    releaseSample = sampleIndex;
                }

                for (int i = 0; i < chunkSamples; i++) {
                    double t = (double) sampleIndex / SAMPLE_RATE;
                    double env = computeEnvelope(t, sampleIndex);

                    if (env <= 0.0005 && (!isPressed || instrument == Instrument.PIANO)) {
                        finished = true;
                        buffer[i] = 0;
                    } else {
                        double wave = computeWaveform(baseFreq, t);
                        double val = wave * env * 22000.0;
                        if (val > 32767) val = 32767;
                        if (val < -32768) val = -32768;
                        buffer[i] = (short) val;
                    }
                    sampleIndex++;
                }

                track.write(buffer, 0, chunkSamples);

                // Xavfsizlik chegarasi (maksimal 8 soniya)
                if (sampleIndex > SAMPLE_RATE * 8L) {
                    finished = true;
                }
            }

            try {
                track.stop();
            } catch (Exception ignored) {
            } finally {
                track.release();
            }
        }

        private double computeWaveform(double f, double t) {
            switch (instrument) {
                case ACCORDION: {
                    // Akkordeon (Musette): ikkita biroz farqli chastotali tilcha + boy garmonikalar
                    double f2 = f * 1.0032; // +5.5 cent musette tebranishi
                    double reed1 = 0.45 * Math.sin(2 * Math.PI * f * t)
                                 + 0.25 * Math.sin(2 * Math.PI * f * 2 * t)
                                 + 0.15 * Math.sin(2 * Math.PI * f * 3 * t)
                                 + 0.08 * Math.sin(2 * Math.PI * f * 4 * t);
                    double reed2 = 0.45 * Math.sin(2 * Math.PI * f2 * t)
                                 + 0.25 * Math.sin(2 * Math.PI * f2 * 2 * t)
                                 + 0.12 * Math.sin(2 * Math.PI * f2 * 3 * t);
                    return 0.55 * (reed1 + reed2);
                }
                case VIOLIN: {
                    // Skripka: kamonli tor tembri (arra-tishsimon garmonikalar + tabiiy vibrato)
                    double vibratoDepth = Math.min(1.0, t / 0.35) * 0.0045; // 0.35s dan keyin vibrato kuchayadi
                    double vib = 1.0 + vibratoDepth * Math.sin(2 * Math.PI * 5.6 * t);
                    double fv = f * vib;
                    return 0.48 * Math.sin(2 * Math.PI * fv * t)
                         + 0.26 * Math.sin(2 * Math.PI * fv * 2 * t)
                         + 0.14 * Math.sin(2 * Math.PI * fv * 3 * t)
                         + 0.07 * Math.sin(2 * Math.PI * fv * 4 * t)
                         + 0.04 * Math.sin(2 * Math.PI * fv * 5 * t);
                }
                case PIANO:
                default: {
                    // Piyanino: zarbli boshlanish va tabiiy so'nuvchi obertonlar
                    return 0.60 * Math.sin(2 * Math.PI * f * t)
                         + 0.25 * Math.sin(2 * Math.PI * f * 2 * t) * Math.exp(-t * 2.0)
                         + 0.10 * Math.sin(2 * Math.PI * f * 3 * t) * Math.exp(-t * 3.5)
                         + 0.05 * Math.sin(2 * Math.PI * f * 4 * t) * Math.exp(-t * 5.0);
                }
            }
        }

        private double computeEnvelope(double t, long sampleIdx) {
            double relT = (releaseSample >= 0) ? (double) (sampleIdx - releaseSample) / SAMPLE_RATE : 0.0;

            switch (instrument) {
                case ACCORDION: {
                    // Mex tortilgandek tez ochiladi, bosib turilganda to'xtamay yangraydi, qo'yib yuborilganda tez to'xtaydi
                    double attack = (t < 0.045) ? (t / 0.045) : 1.0;
                    double release = (releaseSample >= 0) ? Math.exp(-relT * 18.0) : 1.0;
                    return attack * release;
                }
                case VIOLIN: {
                    // Kamon tortilgandek yumshoq kirish (0.14s), bosib turilganda cho'ziq, qo'yib yuborilganda mayin so'nish
                    double attack = (t < 0.14) ? (t / 0.14) : 1.0;
                    double release = (releaseSample >= 0) ? Math.exp(-relT * 8.5) : 1.0;
                    return attack * release;
                }
                case PIANO:
                default: {
                    double attack = (t < 0.012) ? (t / 0.012) : 1.0;
                    double decay = Math.exp(-Math.max(0, t - 0.012) * 2.2);
                    double release = (releaseSample >= 0) ? Math.exp(-relT * 10.0) : 1.0;
                    return attack * decay * release;
                }
            }
        }
    }
}
