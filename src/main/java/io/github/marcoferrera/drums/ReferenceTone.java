package io.github.marcoferrera.drums;

/** Refer?ncia afinada com parciais aud?veis em alto-falantes pequenos. */
final class ReferenceTone {
    static short[] render(double hz, int rate) {
        short[] pcm = new short[rate * 2];
        double fundamental = 2 * Math.PI * hz / rate;
        int upper = Math.max(4, (int)Math.ceil(320 / hz));
        for (int i = 0; i < pcm.length; i++) {
            double phase = fundamental * i;
            double t = i / (double)rate;
            double attack = Math.min(1, t / .012);
            double release = Math.min(1, (2 - t) / .18);
            double envelope = attack * release * (.73 + .27 * Math.exp(-5 * t));
            double wave = .40 * Math.sin(phase) + .22 * Math.sin(2 * phase)
                        + .16 * Math.sin(3 * phase) + .11 * Math.sin(upper * phase)
                        + .10 * Math.sin((upper + 1) * phase);
            pcm[i] = (short)Math.round(32767 * envelope * wave);
        }
        return pcm;
    }
}
