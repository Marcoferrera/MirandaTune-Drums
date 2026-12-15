package io.github.marcoferrera.drums;

/** Um bloco de 256 amostras por chamada. Estado restrito à sessão de captura. */
final class HitGate {
    static final int BLOCK = 256;
    final short[] hit = new short[4608];
    private int filled;
    private double ambient = .002;
    private double previous;

    enum Event { WAIT, START, READY }

    Event accept(short[] block) {
        double energy = 0;
        for (short sample : block) {
            double x = sample / 32768.;
            energy += x * x;
        }
        double rms = Math.sqrt(energy / BLOCK);
        boolean onset = rms > Math.max(.009, ambient * 2.8) && rms > previous * 1.8;
        previous = rms;
        if (filled == 0 && !onset) {
            ambient += (rms - ambient) * (rms > ambient ? .035 : .25);
            return Event.WAIT;
        }
        // Um novo ataque forte pode substituir uma janela ainda incompleta.
        if (onset && filled >= hit.length / 2)
            filled = 0;
        System.arraycopy(block, 0, hit, filled, BLOCK);
        filled += BLOCK;
        if (filled == hit.length) {
            filled = 0;
            return Event.READY;
        }
        return filled == BLOCK ? Event.START : Event.WAIT;
    }
}
