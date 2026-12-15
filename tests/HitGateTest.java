package io.github.marcoferrera.drums;

public class HitGateTest {
    public static void main(String[] args) {
        HitGate gate = new HitGate();
        short[] block = new short[HitGate.BLOCK];
        for (int i = 0; i < 180; i++) {
            double amplitude = i >= 10 && i < 45 ? .25 * Math.exp(-(i - 10) / 9.)
                : i >= 70 && i < 105             ? .04 * Math.exp(-(i - 70) / 12.)
                                                 : .001;
            for (int j = 0; j < block.length; j++)
                block[j] = (short) (32767 * amplitude
                    * Math.sin(2 * Math.PI * 65 * (i * 256 + j) / 22050));
            HitGate.Event expected = i == 10 || i == 70 ? HitGate.Event.START
                : i == 27 || i == 87                    ? HitGate.Event.READY
                                                        : HitGate.Event.WAIT;
            if (gate.accept(block) != expected)
                throw new AssertionError("Block " + i);
        }
        System.out.println("HitGate OK");
    }
}
