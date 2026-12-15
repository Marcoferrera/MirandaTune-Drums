package io.github.marcoferrera.drums;

public class ToneTest {
    static double amplitude(short[] data, int rate, double hz) {
        double x = 0, y = 0;
        for (int i = rate / 2; i < rate * 3 / 2; i++) {
            double phase = 2 * Math.PI * i * hz / rate;
            x += data[i] * Math.sin(phase);
            y += data[i] * Math.cos(phase);
        }
        return 2 * Math.hypot(x, y) / (rate * 32767.0);
    }
    public static void main(String[] args) {
        for (int rate : new int[] {44100, 48000}) {
            for (int drum = 0; drum < 5; drum++)
                for (double f : new double[] {40, 65.406, 98, 110, 146.832, 196, 260}) {
                    short[] pcm = ReferenceTone.render(f, rate, drum);
                    if (pcm.length != 2 * rate || pcm[0] != 0 || Math.abs(pcm[pcm.length - 1]) > 10)
                        throw new AssertionError("Envelope");
                    double base = amplitude(pcm, rate, f);
                    double high = amplitude(pcm, rate, f * Math.max(4, Math.ceil(320 / f)));
                    if (base < .27 || high < .07 || amplitude(pcm, rate, f + 3) > .02)
                        throw new AssertionError("Tone " + f);
                    System.out.println(rate + " Hz, drum " + drum + ": OK " + f);
                }
        }
    }
}
