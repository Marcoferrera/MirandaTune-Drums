package io.github.marcoferrera.drums;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    static {
        System.loadLibrary("tuner");
    }
    static native double measure(short[] data, int type);
    static final int BG = 0xff0b1016, WHITE = 0xfff1f6fa, GRAY = 0xffa0adbe, BLUE = 0xff80cbff,
                     GREEN = 0xff50f2b5, RED = 0xffff656b, CARD = 0xff161f29, RATE = 22050;
    static final String[] NOTES = "C C♯ D D♯ E F F♯ G G♯ A A♯ B".split(" ");
    static String note(int m) {
        return NOTES[Math.floorMod(m, 12)] + (Math.floorDiv(m, 12) - 1);
    }
    double a4 = 440;
    double hz(int m) {
        return a4 * Math.pow(2, (m - 69) / 12.);
    }
    double midi(double f) {
        return 69 + 12 * Math.log(f / a4) / Math.log(2);
    }
    String fmt(double f) {
        return String.format(new Locale("pt", "BR"), "%.1f Hz", f);
    }
    SharedPreferences prefs;
    Panel view;
    int color = GRAY;
    String state = "";
    double frequency;
    volatile int generation, part;
    boolean active, playing;
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    final Runnable expire = () -> reset();
    void reset() {
        view.removeCallbacks(expire);
        color = GRAY;
        frequency = 0;
        state = idle();
        view.invalidate();
    }
    void changed() {
        reset();
        start();
    }
    void info() {
        new AlertDialog.Builder(this)
            .setTitle("MirandaTune Drums · 1.1.0")
            .setMessage("Afinador offline de código aberto.\n\nO microfone é usado apenas para "
                        + "medir o som em memória. Nenhum áudio é salvo ou enviado. As "
                        + "preferências ficam no aparelho.\n\n"
                + help() + "\n\n© 2026 Marcos Aurelio Ferreira Miranda · MIT")
            .setPositiveButton("Fechar", null)
            .show();
    }
    void choose(
        String heading, String[] options, int selected, java.util.function.IntConsumer action) {
        new AlertDialog.Builder(this)
            .setTitle(heading)
            .setSingleChoiceItems(options, selected,
                (dialog, i) -> {
                    dialog.dismiss();
                    action.accept(i);
                })
            .setNegativeButton("Voltar", null)
            .show();
    }
    void menu(String title, String[] options, java.util.function.IntConsumer fn) {
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options, (dialog, i) -> fn.accept(i))
            .setNegativeButton("Voltar", null)
            .show();
    }
    void number(
        String title, int low, int high, int current, java.util.function.IntConsumer action) {
        NumberPicker p = new NumberPicker(this);
        p.setMinValue(low);
        p.setMaxValue(high);
        p.setValue(current);
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setView(p)
            .setPositiveButton("Aplicar",
                (dialog, i) -> {
                    p.clearFocus();
                    action.accept(p.getValue());
                    changed();
                })
            .setNegativeButton("Cancelar", null)
            .show();
    }
    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        prefs = getSharedPreferences("local", MODE_PRIVATE);
        view = new Panel(this);
        load();
        setContentView(view);
        reset();
        if (!allowed())
            requestPermissions(new String[] {android.Manifest.permission.RECORD_AUDIO}, 7);
    }
    boolean allowed() {
        return checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED;
    }
    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] result) {
        super.onRequestPermissionsResult(code, perms, result);
        start();
    }
    @Override
    protected void onResume() {
        super.onResume();
        active = true;
        start();
    }
    @Override
    protected void onPause() {
        active = false;
        generation++;
        playing = false;
        reset();
        super.onPause();
    }
    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
    void start() {
        if (!active || playing)
            return;
        int token = ++generation;
        reset();
        if (!allowed()) {
            state = "Toque para permitir o microfone";
            view.invalidate();
            return;
        }
        worker.execute(() -> capture(token));
    }
    @android.annotation.SuppressLint("MissingPermission")
    void capture(int token) {
        if (token != generation)
            return;
        AudioRecord mic = null;
        try {
            int channel = AudioFormat.CHANNEL_IN_MONO, encoding = AudioFormat.ENCODING_PCM_16BIT;
            int bytes = Math.max(16384, AudioRecord.getMinBufferSize(RATE, channel, encoding) * 2);
            mic = new AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, channel, encoding, bytes);
            mic.startRecording();
            if (mic.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING)
                throw new IllegalStateException();
            HitGate gate = new HitGate();
            short[] block = new short[HitGate.BLOCK];
            short[] live = new short[gate.hit.length];
            int filled = 0, liveCount = 0;
            while (generation == token) {
                int count =
                    mic.read(block, filled, block.length - filled, AudioRecord.READ_NON_BLOCKING);
                if (count == 0) {
                    SystemClock.sleep(8);
                    continue;
                }
                if (count < 0)
                    throw new IllegalStateException();
                filled += count;
                if (filled < block.length)
                    continue;
                filled = 0;
                if (showingSpectrum) {
                    System.arraycopy(block, 0, live, liveCount, block.length);
                    liveCount += block.length;
                    if (liveCount == live.length) {
                        measure(live, part);
                        liveCount -= 1536;
                        System.arraycopy(live, 1536, live, 0, liveCount);
                    }
                } else
                    liveCount = 0;
                HitGate.Event event = gate.accept(block);
                if (event == HitGate.Event.START) {
                    runOnUiThread(() -> {
                        if (token != generation)
                            return;
                        reset();
                        state = "Analisando…";
                        color = BLUE;
                    });
                } else if (event == HitGate.Event.READY) {
                    double f = measure(gate.hit, part);
                    runOnUiThread(() -> {
                        if (token != generation)
                            return;
                        reset();
                        if (f > 0 && Double.isFinite(f)) {
                            frequency = f;
                            update(f);
                        } else
                            state = "Bata novamente";
                        view.postDelayed(expire, holdTime());
                    });
                }
            }
        } catch (RuntimeException e) {
            runOnUiThread(() -> {
                if (token == generation) {
                    reset();
                    state = "Falha no microfone · toque para repetir";
                }
            });
        } finally {
            if (mic != null)
                mic.release();
        }
    }
    void play(double f) {
        if (playing || !active)
            return;
        AudioManager audio = getSystemService(AudioManager.class);
        if (audio != null
            && (audio.isStreamMute(AudioManager.STREAM_MUSIC)
                || audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0)) {
            Toast
                .makeText(
                    this, "Aumente o volume de mídia para ouvir a referência.", Toast.LENGTH_LONG)
                .show();
            return;
        }
        playing = true;
        int token = ++generation;
        int drum = selected;
        reset();
        state = "Preparando referência…";
        worker.execute(() -> {
            boolean done = false;
            for (int rate : new int[] {48000, 44100}) {
                if (token != generation)
                    return;
                try {
                    streamTone(f, rate, token, drum);
                    done = true;
                    break;
                } catch (RuntimeException e) {
                    android.util.Log.w(
                        "MirandaTune", "Saída de mídia indisponível a " + rate + " Hz", e);
                }
            }
            boolean success = done;
            // Não analisar o fim da nota ou o eco como se fossem uma batida.
            view.postDelayed(() -> {
                if (token != generation)
                    return;
                playing = false;
                if (!success)
                    Toast
                        .makeText(this,
                            "Não foi possível tocar. Confira a saída de mídia e tente novamente.",
                            Toast.LENGTH_LONG)
                        .show();
                start();
            }, 250);
        });
    }
    void streamTone(double f, int rate, int token, int drum) {
        short[] pcm = ReferenceTone.render(f, rate, drum);
        int channel = AudioFormat.CHANNEL_OUT_MONO, encoding = AudioFormat.ENCODING_PCM_16BIT;
        int min = AudioTrack.getMinBufferSize(rate, channel, encoding);
        if (min <= 0)
            throw new IllegalStateException("Formato de áudio incompatível");
        AudioTrack tr = new AudioTrack.Builder()
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build())
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setSampleRate(rate)
                                    .setChannelMask(channel)
                                    .setEncoding(encoding)
                                    .build())
                            .setBufferSizeInBytes(Math.max(min, rate / 5))
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .build();
        try {
            if (tr.getState() != AudioTrack.STATE_INITIALIZED)
                throw new IllegalStateException("Saída indisponível");
            int written = 0, head = 0;
            long last = SystemClock.elapsedRealtime();
            boolean started = false;
            while (token == generation && head < pcm.length) {
                if (written < pcm.length) {
                    int n =
                        tr.write(pcm, written, pcm.length - written, AudioTrack.WRITE_NON_BLOCKING);
                    if (n < 0)
                        throw new IllegalStateException("Erro de escrita " + n);
                    written += n;
                    if (!started && written > 0) {
                        tr.play();
                        started = true;
                    }
                }
                int next = tr.getPlaybackHeadPosition();
                if (next > head) {
                    if (head == 0)
                        runOnUiThread(() -> {
                            if (token == generation) {
                                state = "Tocando " + fmt(f);
                                view.invalidate();
                            }
                        });
                    head = next;
                    last = SystemClock.elapsedRealtime();
                } else if (SystemClock.elapsedRealtime() - last > 1500) {
                    throw new IllegalStateException("Reprodução interrompida");
                }
                SystemClock.sleep(8);
            }
            if (head >= pcm.length
                && (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)
                    != 0)
                android.util.Log.i(
                    "MirandaTune", "Referência concluída: " + pcm.length + " amostras");
        } finally {
            tr.release();
        }
    }
    class Panel extends View {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float x0, y0, w, h, scale;
        Panel(Context c) {
            super(c);
            setBackgroundColor(BG);
            setOnApplyWindowInsetsListener((v, i) -> {
                setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                    i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
                return i;
            });
        }
        void text(Canvas c, String s, float x, float y, float size, int col, float max) {
            paint.setColor(col);
            paint.setTypeface(size >= 16 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            paint.setTextSize(size * scale);
            paint.setTextAlign(Paint.Align.CENTER);
            if (paint.measureText(s) > max * w)
                paint.setTextSize(size * scale * max * w / paint.measureText(s));
            c.drawText(s, x * w, y * h - (paint.ascent() + paint.descent()) / 2, paint);
        }
        void box(Canvas c, float x, float y, float width, float height, float r, int col) {
            paint.setColor(col);
            c.drawRoundRect((x - width / 2) * w, (y - height / 2) * h, (x + width / 2) * w,
                (y + height / 2) * h, r * scale, r * scale, paint);
        }
        @Override
        protected void onDraw(Canvas c) {
            w = getWidth() - getPaddingLeft() - getPaddingRight();
            h = getHeight() - getPaddingTop() - getPaddingBottom();
            if (w <= 0 || h <= 0)
                return;
            scale = Math.min(w / 360, h / 600);
            c.translate(getPaddingLeft(), getPaddingTop());
            text(c, "Sobre", .10f, .043f, 14, BLUE, .16f);
            text(c, "MirandaTune Drums", .5f, .043f, 17, WHITE, .60f);
            drawPanel(this, c);
        }
        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }
        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = (e.getX() - getPaddingLeft()) / w, y = (e.getY() - getPaddingTop()) / h;
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                x0 = x;
                y0 = y;
            }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                performClick();
                if (y < .095 && x < .22)
                    info();
                else if (y >= .69 && y < .8) {
                    if (playing) {
                        int stopped = ++generation;
                        state = "Parando…";
                        invalidate();
                        postDelayed(() -> {
                            if (stopped == generation) {
                                playing = false;
                                start();
                            }
                        }, 250);
                    } else
                        play(targets[selected]);
                } else if (!allowed())
                    requestPermissions(new String[] {android.Manifest.permission.RECORD_AUDIO}, 7);
                else if (state.startsWith("Falha"))
                    start();
                else if (!playing)
                    tap(x, y, x - x0);
            }
            return true;
        }
    }
    static final int HOLD = 3500;
    volatile boolean showingSpectrum;
    final String[] names = {"Caixa", "Tom 1", "Tom 2", "Surdo", "Bumbo"};
    final int[] types = {0, 2, 3, 4, 1}, low = {140, 110, 90, 55, 40},
                high = {260, 220, 180, 145, 110};
    final double[] targets = {196, 146.832, 110, 98, 65.406};
    int selected;
    static native float[] spectrum();
    void load() {
        selected = prefs.getInt("drum", 0);
        part = types[selected];
        for (int i = 0; i < 5; i++) targets[i] = prefs.getFloat("ref" + i, (float) targets[i]);
    }
    String idle() {
        return "Aguardando batida…";
    }
    String help() {
        return "Deslize para mudar a peça. Toque na referência para ajustar a nota ou os Hz. Toque "
               + "na leitura para ver o espectro. Verde indica até 2 Hz de diferença. O pico "
               + "dominante é uma estimativa da fundamental.";
    }
    void update(double f) {
        boolean ok = Math.abs(f - targets[selected]) <= 2;
        state = ok ? "AFINADO" : f < targets[selected] ? "GRAVE · APERTE" : "AGUDO · SOLTE";
        color = ok ? GREEN : RED;
    }
    void drawPanel(Panel v, Canvas c) {
        float r = Math.min(v.w * .26f, v.h * .141f);
        for (int k = -1; k <= 1; k++) {
            int i = (selected + k + 5) % 5;
            float x = (.5f + k * .61f) * v.w, y = .249f * v.h;
            int edge = k == 0 ? BLUE : 0xff36506a;
            v.paint.setColor(edge);
            c.drawCircle(x, y, r, v.paint);
            v.paint.setColor(CARD);
            c.drawCircle(x, y, r * .958f, v.paint);
            v.paint.setColor(edge);
            c.drawCircle(x, y, r * .91f, v.paint);
            v.paint.setColor(k == 0 ? 0xff1b2b3d : BG);
            c.drawCircle(x, y, r * .90f, v.paint);
            v.paint.setColor(edge);
            for (int j = 0; j < 8; j++)
                c.drawCircle(x + r * .91f * (float) Math.sin(j * Math.PI / 4),
                    y + r * .91f * (float) Math.cos(j * Math.PI / 4), r * .049f, v.paint);
            if (k == 0)
                v.text(c, names[i], .5f, .249f, 25, WHITE, .4f);
        }
        for (int i = 0; i < 5; i++) {
            v.paint.setColor(i == selected ? BLUE : GRAY);
            c.drawCircle(
                v.w * (.40f + i * .05f), v.h * .433f, v.scale * (i == selected ? 5 : 3), v.paint);
        }
        v.text(c, frequency > 0 ? fmt(frequency) : "–– Hz", .5f, .555f, 48, color, .86f);
        v.text(c, frequency > 0 ? note((int) Math.round(midi(frequency))) : "––", .31f, .625f, 17,
            GRAY, .17f);
        v.box(c, .599f, .625f, .36f, .048f, 20, CARD);
        v.text(c, "Ref. " + fmt(targets[selected]), .599f, .625f, 14, BLUE, .33f);
        v.text(c, playing ? "■   Parar referência" : "▷   Ouvir referência", .5f, .737f, 16, BLUE,
            .85f);
        v.box(c, .5f, .85f, .76f, .082f, 32, color == GRAY ? CARD : color);
        v.text(c, state, .5f, .85f, 17, color == GRAY ? GRAY : BG, .71f);
        v.text(c, "Ajustar resposta", .5f, .94f, 13, GRAY, .7f);
    }
    void tap(float x, float y, float dx) {
        if (y < .475) {
            if (Math.abs(dx) > .08)
                selected = (selected + (dx < 0 ? 1 : 4)) % 5;
            else if (y > .4)
                selected = Math.max(0, Math.min(4, Math.round((x - .4f) / .05f)));
            else if (x < .24 || x > .76)
                selected = (selected + (x > .76 ? 1 : 4)) % 5;
            else {
                reference();
                return;
            }
            part = types[selected];
            prefs.edit().putInt("drum", selected).apply();
            changed();
        } else if (y < .592)
            showSpectrum();
        else if (y < .69)
            reference();

        else if (y > .9)
            choose("Duração da leitura",
                new String[] {"Curta · 1 s", "Normal · 3,5 s", "Longa · 8 s"},
                prefs.getInt("hold", 1), i -> prefs.edit().putInt("hold", i).apply());
        else
            guide(0);
    }
    int holdTime() {
        return new int[] {1000, HOLD, 8000}[prefs.getInt("hold", 1)];
    }
    void guide(int i) {
        String[] steps = {"Escolha a peça e uma nota de referência. Abafe as outras peças para "
                          + "reduzir ressonâncias.",
            "Bata uma vez no centro da pele e aguarde a leitura. O microfone estima o pico tonal "
            + "na faixa da peça.",
            "Se estiver grave, aperte aos poucos. Se estiver agudo, solte. Alterne parafusos "
            + "opostos e repita a batida até ficar verde."};
        new AlertDialog.Builder(this)
            .setTitle("Afinar " + names[selected] + " · " + (i + 1) + "/3")
            .setMessage(steps[i])
            .setPositiveButton(i < 2 ? "Próximo" : "Concluir",
                (dialog, n) -> {
                    if (i < 2)
                        guide(i + 1);
                })
            .setNegativeButton("Fechar", null)
            .show();
    }
    void setTarget(double f) {
        targets[selected] = Math.max(low[selected], Math.min(high[selected], f));
        prefs.edit().putFloat("ref" + selected, (float) targets[selected]).apply();
        changed();
    }
    void reference() {
        int k = selected;
        double current = frequency;
        menu("Referência · " + names[k],
            new String[] {"Escolher nota", "Definir Hz", "Usar última medição",
                "Sugestão por diâmetro", "Estilo musical", "Guia de afinação", "Espectro ao vivo"},
            i -> {
                if (i == 0) {
                    int first = (int) Math.ceil(midi(low[k])),
                        last = (int) Math.floor(midi(high[k]));
                    String[] rows = new String[last - first + 1];
                    for (int j = 0; j < rows.length; j++)
                        rows[j] = note(first + j) + " · " + fmt(hz(first + j));
                    choose("Nota", rows, (int) Math.round(midi(targets[k])) - first,
                        j -> setTarget(hz(first + j)));
                } else if (i == 1)
                    number("Referência em Hz", low[k], high[k], (int) Math.round(targets[k]),
                        this::setTarget);
                else if (i == 2) {
                    if (current > 0)
                        setTarget(current);
                    else
                        Toast.makeText(this, "Primeiro, toque o tambor.", Toast.LENGTH_SHORT)
                            .show();
                } else if (i == 3) {
                    int size = new int[] {14, 10, 12, 16, 22}[k];
                    number("Diâmetro em polegadas", size - 3, size + 3, size,
                        n -> setTarget(new double[] {196, 147, 110, 98, 65}[k] * size / n));
                } else if (i == 4)
                    menu("Pontos de partida", new String[] {"Rock", "Pop", "Jazz"},
                        j
                        -> setTarget(new int[][] {{180, 131, 104, 82, 55}, {196, 147, 110, 98, 65},
                            {220, 175, 147, 110, 82}}[j][k]));
                else if (i == 5)
                    guide(0);
                else
                    showSpectrum();
            });
    }
    void showSpectrum() {
        showingSpectrum = true;
        View graph = new View(this) {
            Paint p = new Paint();
            protected void onMeasure(int w, int h) {
                setMeasuredDimension(MeasureSpec.getSize(w),
                    (int) (200 * getResources().getDisplayMetrics().density));
            }
            protected void onDraw(Canvas c) {
                float[] a = spectrum();
                float w = getWidth() / 128f, h = getHeight();
                p.setColor(BLUE);
                for (int j = 0; j < 128; j++)
                    c.drawRect(j * w, h * (1 - a[j]), (j + .8f) * w, h, p);
                postInvalidateDelayed(75);
            }
        };
        new AlertDialog.Builder(this)
            .setTitle("Espectro · 0 a 342 Hz")
            .setView(graph)
            .setOnDismissListener(dialog -> showingSpectrum = false)
            .setPositiveButton("Fechar", null)
            .show();
    }
}
