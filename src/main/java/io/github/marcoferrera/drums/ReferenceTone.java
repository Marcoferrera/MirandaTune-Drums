package io.github.marcoferrera.drums;

/** Referência afinada com parciais audíveis em alto-falantes pequenos. */
final class ReferenceTone {
    // Caixa, tom 1, tom 2, surdo e bumbo, na ordem da interface.
    private static final double[] DECAY = {23, 13, 11, 9, 18};
    private static final double[] RATIO = {1.87, 1.60, 1.54, 1.46, 1.28};

    static short[] render(double hz, int rate, int drum) {
        java.util.Random random = new java.util.Random(17);
        short[] pcm = new short[rate * 2];
        double fundamental = 2 * Math.PI * hz / rate;
        int upper = Math.max(4, (int) Math.ceil(320 / hz));
        for (int i = 0; i < pcm.length; i++) {
            double phase = fundamental * i;
            double t = i / (double) rate;
            double attack = Math.min(1, t / .012);
            double release = Math.min(1, (2 - t) / .18);
            double envelope = attack * release * (.73 + .27 * Math.exp(-5 * t));
            double wave = .40 * Math.sin(phase) + .22 * Math.sin(2 * phase)
                + .16 * Math.sin(3 * phase) + .11 * Math.sin(upper * phase)
                + .10 * Math.sin((upper + 1) * phase);
            // A cor da peça fica no ataque. A parte sustentada conserva o alvo em Hz.
            double transientGain = Math.exp(-DECAY[drum] * t);
            double partial = Math.sin(RATIO[drum] * phase);
            if (drum == 0)
                partial = .35 * partial + .65 * (2 * random.nextDouble() - 1);
            if (drum == 4)
                partial = Math.sin(phase + 5 * (1 - Math.exp(-45 * t)));
            double mix = .42 * transientGain;
            pcm[i] = (short) Math.round(32767 * envelope * ((1 - mix) * wave + mix * partial));
        }
        return pcm;
    }
}
