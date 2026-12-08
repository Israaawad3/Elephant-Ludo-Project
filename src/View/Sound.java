package View;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.prefs.Preferences;
import javax.sound.sampled.*;

/**
 * Short sound effects, synthesized in code (no audio files): dice, a step, a capture, a finished piece, a right or
 * wrong answer, a surprise, the end of the game and a soft click for every button. They play on one background thread, so the game never waits
 * for a sound. A computer without audio simply stays silent. Mute is remembered between runs.
 */
public final class Sound {
    private Sound() {}

    /** The sound effects of the game. */
    public enum Effect { DICE, STEP, CAPTURE, FINISH, RIGHT, WRONG, SURPRISE, FANFARE, CLICK }

    private static final float RATE = 22050f;
    private static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);
    private static final BlockingQueue<byte[]> QUEUE = new ArrayBlockingQueue<>(6);
    private static final byte[][] CLIPS = new byte[Effect.values().length][];
    private static final Preferences PREFS = prefs();
    private static volatile boolean muted = PREFS != null && PREFS.getBoolean("muted", false);
    private static volatile boolean broken;
    private static Thread player;

    /** @return true if the sound effects are switched off */
    public static boolean isMuted() { return muted; }

    /** @param m true to switch the sound effects off (remembered for the next start) */
    public static void setMuted(boolean m) {
        muted = m;
        if (m) QUEUE.clear();
        if (PREFS != null) { try { PREFS.putBoolean("muted", m); } catch (Exception ignored) { } }
    }

    /** Plays an effect unless muted. Never blocks: if several sounds are waiting, a step tick is dropped. */
    public static void play(Effect e) {
        if (muted || broken) return;
        if ((e == Effect.STEP || e == Effect.CLICK) && !QUEUE.isEmpty()) return;   // do not let steps or clicks pile up behind other sounds
        start();
        QUEUE.offer(clip(e));
    }

    /**
     * Whether a click on this component should play the button click: an enabled button, toggle, check box,
     * radio button or drop-down list (and anything inside one, such as the arrow of a drop-down list).
     *
     * @param c the component under the mouse (may be null)
     * @return true for a clickable control
     */
    public static boolean isClickTarget(java.awt.Component c) {
        for (java.awt.Component x = c; x != null; x = x.getParent()) {
            if (x instanceof javax.swing.AbstractButton || x instanceof javax.swing.JComboBox) return x.isEnabled() && isEnabledChain(x);
            if (x instanceof java.awt.Window) return false;
        }
        return false;
    }
    private static boolean isEnabledChain(java.awt.Component c) {
        for (java.awt.Component x = c; x != null && !(x instanceof java.awt.Window); x = x.getParent()) if (!x.isEnabled()) return false;
        return true;
    }

    /**
     * Plays the button click for every button in the program, with one listener for the whole application
     * (mouse presses on buttons and drop-down lists, and Space / Enter on a focused button). Installed once by
     * {@link MainFrame}; muted together with the other effects.
     */
    public static synchronized void installButtonClicks() {
        if (clicksInstalled) return;
        clicksInstalled = true;
        try {
            java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(ev -> {
                if (ev.getID() == java.awt.event.MouseEvent.MOUSE_PRESSED) {
                    java.awt.event.MouseEvent me = (java.awt.event.MouseEvent) ev;
                    if (javax.swing.SwingUtilities.isLeftMouseButton(me) && isClickTarget(me.getComponent())) play(Effect.CLICK);
                } else if (ev.getID() == java.awt.event.KeyEvent.KEY_PRESSED) {
                    java.awt.event.KeyEvent ke = (java.awt.event.KeyEvent) ev;
                    int k = ke.getKeyCode();
                    if ((k == java.awt.event.KeyEvent.VK_SPACE || k == java.awt.event.KeyEvent.VK_ENTER) && !ke.isConsumed()
                            && ke.getComponent() instanceof javax.swing.AbstractButton && isClickTarget(ke.getComponent())) play(Effect.CLICK);
                }
            }, java.awt.AWTEvent.MOUSE_EVENT_MASK | java.awt.AWTEvent.KEY_EVENT_MASK);
        } catch (SecurityException | java.awt.HeadlessException ignored) { }
    }
    private static boolean clicksInstalled;

    private static synchronized void start() {
        if (player != null) return;
        player = new Thread(Sound::loop, "sound");
        player.setDaemon(true);
        player.start();
    }

    private static void loop() {
        try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
            line.open(FORMAT, 4096);
            line.start();
            while (true) {
                byte[] b = QUEUE.take();
                if (!muted) line.write(b, 0, b.length);
            }
        } catch (Exception | LinkageError ex) {
            broken = true;                                                  // no audio device (or headless): stay silent
        }
    }

    private static synchronized byte[] clip(Effect e) {
        if (CLIPS[e.ordinal()] == null) CLIPS[e.ordinal()] = toBytes(make(e));
        return CLIPS[e.ordinal()];
    }

    /* ---------- synthesis ---------- */

    private static double[] make(Effect e) {
        switch (e) {
            case DICE: {                                                    // a short rattle of clicks
                double[] out = silence(330);
                java.util.Random r = new java.util.Random(7);
                for (int i = 0; i < 7; i++) add(out, noise(14 + r.nextInt(8), 0.35, r), ms(i * 42 + r.nextInt(10)));
                return out;
            }
            case STEP: return tone(1150, 18, 0.12, 'q');
            case CLICK: { double[] out = tone(1800, 14, 0.10, 's'); add(out, noise(6, 0.10, new java.util.Random(3)), 0); return out; }
            case CAPTURE: return sweep(620, 170, 230, 0.32);
            case FINISH: return seq(new double[]{523, 659, 784, 1047}, 85, 0.28, 's');
            case RIGHT: return seq(new double[]{660, 880}, 120, 0.30, 's');
            case WRONG: return seq(new double[]{233, 175}, 170, 0.26, 't');
            case SURPRISE: return seq(new double[]{1319, 1760, 1319, 1760, 2093}, 45, 0.18, 's');
            case FANFARE: {
                double[] a = seq(new double[]{523, 659, 784}, 120, 0.30, 's'), b = tone(1047, 420, 0.30, 's');
                double[] out = silence(a.length * 1000 / (int) RATE + 440); add(out, a, 0); add(out, b, a.length); return out;
            }
            default: return silence(10);
        }
    }

    private static int ms(int m) { return (int) (RATE * m / 1000); }
    private static double[] silence(int m) { return new double[ms(m)]; }
    private static void add(double[] out, double[] in, int at) { for (int i = 0; i < in.length && at + i < out.length; i++) out[at + i] += in[i]; }

    /** A tone with a short attack and an exponential decay. wave: s = sine, q = square, t = triangle. */
    private static double[] tone(double f, int m, double vol, char wave) {
        double[] b = new double[ms(m)];
        for (int i = 0; i < b.length; i++) {
            double t = i / RATE, ph = (f * t) % 1.0, v;
            v = wave == 'q' ? (ph < 0.5 ? 1 : -1) * 0.6 : wave == 't' ? 4 * Math.abs(ph - 0.5) - 1 : Math.sin(2 * Math.PI * ph);
            double env = Math.min(1, i / (RATE * 0.004)) * Math.exp(-3.2 * i / (double) b.length);
            b[i] = v * vol * env;
        }
        return b;
    }
    private static double[] seq(double[] fs, int m, double vol, char wave) {
        double[] out = new double[ms(m) * fs.length];
        for (int i = 0; i < fs.length; i++) add(out, tone(fs[i], m, vol, wave), i * ms(m));
        return out;
    }
    private static double[] sweep(double f0, double f1, int m, double vol) {
        double[] b = new double[ms(m)]; double ph = 0;
        for (int i = 0; i < b.length; i++) {
            double k = i / (double) b.length, f = f0 + (f1 - f0) * k;
            ph += f / RATE;
            b[i] = ((ph % 1.0) < 0.5 ? 1 : -1) * 0.5 * vol * (1 - k);
        }
        return b;
    }
    private static double[] noise(int m, double vol, java.util.Random r) {
        double[] b = new double[ms(m)];
        for (int i = 0; i < b.length; i++) b[i] = (r.nextDouble() * 2 - 1) * vol * Math.exp(-6.0 * i / b.length);
        return b;
    }
    private static byte[] toBytes(double[] d) {
        byte[] out = new byte[d.length * 2];
        for (int i = 0; i < d.length; i++) {
            int s = (int) Math.round(Math.max(-1, Math.min(1, d[i])) * 32767);
            out[2 * i] = (byte) s; out[2 * i + 1] = (byte) (s >> 8);
        }
        return out;
    }
    private static Preferences prefs() {
        try { return Preferences.userNodeForPackage(Sound.class); } catch (Exception | Error e) { return null; }
    }
}
