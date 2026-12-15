#include <atomic>
static std::atomic<float> bins[128]{};
#include <algorithm>
#include <cmath>
#include <complex>
#include <vector>

constexpr double kPi = 3.14159265358979323846;

static void fft(std::vector<std::complex<double>>& a) {
    int n = a.size();
    for (int i = 1, j = 0; i < n; i++) {
        int bit = n >> 1;
        for (; j & bit; bit >>= 1) j ^= bit;
        j ^= bit;
        if (i < j) std::swap(a[i], a[j]);
    }
    for (int len = 2; len <= n; len <<= 1) {
        double ang = 2 * kPi / len * -1;
        std::complex<double> wlen(cos(ang), sin(ang));
        for (int i = 0; i < n; i += len) {
            std::complex<double> w(1);
            for (int j = 0; j < len / 2; j++) {
                std::complex<double> u = a[i + j];
                std::complex<double> v = a[i + j + len / 2] * w;
                a[i + j] = u + v;
                a[i + j + len / 2] = u - v;
                w *= wlen;
            }
        }
    }
}

static double detect(const double* buffer, int length, int drumType) {
    constexpr int sampleRate = 22050;
    if (buffer == nullptr || length < 2048) return 0.0;

    // A captura começa no ataque. Descartar o primeiro bloco e aguardar a cauda.
    constexpr int startIndex = 256;
    constexpr int window = 4096;
    constexpr int fftSize = 8192;
    if (length < startIndex + window) return 0;
    double early = 0, late = 0;
    int clipped = 0;
    for (int i = 0; i < window; ++i) {
        double x = buffer[startIndex + i];
        if (std::abs(x) > .995) ++clipped;
        if (i < 1536) early += x * x;
        if (i >= window - 1536) late += x * x;
    }
    if (early + late < 3072 * .003 * .003) {
        for (auto& v : bins) v = 0;
        return 0;
    }

    std::vector<std::complex<double>> fftData(fftSize);
    for (int i = 0; i < window; i++) {
        double val = buffer[startIndex + i];
        double hann = 0.5 * (1.0 - std::cos(2.0 * kPi * i / (window - 1)));
        fftData[i] = std::complex<double>(val * hann, 0.0);
    }

    // 3. FFT
    fft(fftData);
    double top = 1e-6;
    for (int i = 0; i < 128; i++) top = std::max(top, std::abs(fftData[i]));
    for (int i = 0; i < 128; i++) bins[i] = std::sqrt(std::abs(fftData[i]) / top);

    // Um tom contínuo ou saturado não confirma uma batida.
    if (clipped > 16 || late >= early * .94) return 0;

    // 4. Busca limitada à faixa da peça, independente da referência.
    double minFreq = 40.0, maxFreq = 300.0;
    if (drumType == 0) {
        minFreq = 140.0;
        maxFreq = 260.0;
    }
    if (drumType == 1) {
        minFreq = 40.0;
        maxFreq = 110.0;
    }
    if (drumType == 2) {
        minFreq = 110.0;
        maxFreq = 220.0;
    }
    if (drumType == 3) {
        minFreq = 90.0;
        maxFreq = 180.0;
    }
    if (drumType == 4) {
        minFreq = 55.0;
        maxFreq = 145.0;
    }

    double binWidth = (double)sampleRate / fftSize;
    const int minBin = std::lround(minFreq / binWidth);
    const int maxBin = std::lround(maxFreq / binWidth);
    auto mag = [&](int i) { return std::abs(fftData[i]); };
    auto peak = [&](int i) { return mag(i) >= mag(i - 1) && mag(i) > mag(i + 1); };
    int peakBin = 0;
    double mean = 0, strongest = 0;
    for (int i = 1; i < fftSize / 2; ++i) {
        mean += mag(i);
        strongest = std::max(strongest, mag(i));
        if (i >= minBin && i <= maxBin && peak(i) && (!peakBin || mag(i) > mag(peakBin)))
            peakBin = i;
    }
    mean /= fftSize / 2 - 1;
    if (!peakBin || mag(peakBin) < std::max(10 * mean, .20 * strongest)) return 0;

    // Só descer uma oitava se houver um pico próprio com energia suficiente.
    for (int i = minBin; i < peakBin - 4; ++i) {
        if (peak(i) && std::abs(2 * i - peakBin) <= 2 && mag(i) >= .25 * mag(peakBin)) {
            peakBin = i;
            break;
        }
    }
    // Duas ressonâncias concorrentes sem relação harmônica são ambíguas.
    for (int i = minBin; i <= maxBin; ++i) {
        if (std::abs(i - peakBin) <= 4 || !peak(i) || mag(i) < .65 * mag(peakBin)) continue;
        if (std::abs(2 * peakBin - i) > 2 && std::abs(3 * peakBin - i) > 2) return 0;
    }
    // 6. Interpolação Parabólica
    double refinedBin = peakBin;
    if (peakBin > 0 && peakBin < fftSize / 2 - 1) {
        double alpha = std::abs(fftData[peakBin - 1]);
        double beta = std::abs(fftData[peakBin]);
        double gamma = std::abs(fftData[peakBin + 1]);
        double denominator = 2 * (2 * beta - gamma - alpha);
        if (denominator != 0) refinedBin = peakBin + (gamma - alpha) / denominator;
    }

    const double frequency = refinedBin * binWidth;
    return (frequency >= minFreq - .15 && frequency <= maxFreq + .15) ? frequency : 0.0;
}

#ifdef __ANDROID__
#include <jni.h>
extern "C" JNIEXPORT jfloatArray JNICALL
Java_io_github_marcoferrera_drums_MainActivity_spectrum(JNIEnv* env, jclass) {
    auto result = env->NewFloatArray(128);
    float values[128];
    for (int i = 0; i < 128; i++) values[i] = bins[i].load();
    env->SetFloatArrayRegion(result, 0, 128, values);
    return result;
}

extern "C" JNIEXPORT jdouble JNICALL Java_io_github_marcoferrera_drums_MainActivity_measure(
    JNIEnv* env, jclass, jshortArray data, jint type) {
    int n = env->GetArrayLength(data);
    std::vector<short> pcm(n);
    env->GetShortArrayRegion(data, 0, n, pcm.data());
    std::vector<double> x(n);
    for (int i = 0; i < n; i++) x[i] = pcm[i] / 32768.;
    return detect(x.data(), n, type);
}
#endif
