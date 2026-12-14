#include <atomic>
static std::atomic<float> bins[128]{};
#include <string>
#include <vector>
#include <cmath>
#include <complex>
#include <algorithm>

constexpr double kPi = 3.14159265358979323846;

#if defined(_WIN32)
#define DSP_EXPORT __declspec(dllexport)
#else
#define DSP_EXPORT __attribute__((visibility("default")))
#endif

void fft(std::vector<std::complex<double>>& a) {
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

extern "C" DSP_EXPORT double processAudioBuffer(
    double* buffer, 
    int length, 
    int sampleRate,
    int drumType,
    double targetHz
) {
    if (buffer == nullptr || length < 2048 || sampleRate <= 0) return 0.0;

    // 1. Achar o Onset (janela de 256 amostras para precisão)
    int onsetIndex = 0;
    double maxRms = 0.0;
    int hopSize = 256;
    for (int i = 0; i <= length - hopSize; i += hopSize) {
        double sum = 0.0;
        for (int j = 0; j < hopSize; j++) sum += buffer[i + j] * buffer[i + j];
        double rms = std::sqrt(sum / hopSize);
        if (rms > maxRms) { maxRms = rms; onsetIndex = i; }
    }
    if(maxRms < .01){for(auto& v:bins)v=0;return 0;}

    // 2. Pular o estalo inicial e pegar até 4096 amostras (com zero-padding)
    int fftSize = 8192;
    int window = 4096;
    int startIndex = std::max(0, std::min(onsetIndex + 128, length - window)); // Pula o transiente de 128 amostras (aprox 6ms)

    std::vector<std::complex<double>> fftData(fftSize);
    for (int i = 0; i < window; i++) {
        double val = 0.0;
        if (startIndex + i < length) {
            val = buffer[startIndex + i];
        }
        double hann = 0.5 * (1.0 - std::cos(2.0 * kPi * i / (window - 1)));
        fftData[i] = std::complex<double>(val * hann, 0.0);
    }

    // 3. FFT
    fft(fftData);
    double top=1e-6;
    for(int i=0;i<128;i++) top=std::max(top,std::abs(fftData[i]));
    for(int i=0;i<128;i++) bins[i]=std::sqrt(std::abs(fftData[i])/top);

    // 4. A faixa física da peça limita a busca. O alvo orienta apenas a escolha
    // entre picos plausíveis; não deve ocultar uma afinação distante.
    double minFreq = 40.0, maxFreq = 300.0;
    if (drumType == 0) { minFreq = 140.0; maxFreq = 260.0; }
    if (drumType == 1) { minFreq = 40.0;  maxFreq = 110.0; }
    if (drumType == 2) { minFreq = 110.0; maxFreq = 220.0; }
    if (drumType == 3) { minFreq = 90.0;  maxFreq = 180.0; }
    if (drumType == 4) { minFreq = 55.0;  maxFreq = 145.0; }

    double binWidth = (double)sampleRate / fftSize;
    int minBin = std::max(1, (int)std::ceil(minFreq / binWidth));
    int maxBin = std::min(fftSize / 2 - 2, (int)std::floor(maxFreq / binWidth));
    if (minBin > maxBin) return 0.0;

    double maxMag = 0.0;
    int peakBin = minBin;
    for (int i = minBin; i <= maxBin && i < fftSize / 2; i++) {
        double m = std::abs(fftData[i]);
        if (m > maxMag) { maxMag = m; peakBin = i; }
    }

    if (maxMag <= 1e-8) return 0.0;
    // 5. Proeminência tonal em todo o espectro: ruído branco não tem pico dominante.
    //    Relação pico/média medida: seno puro > 400x, ruído branco ~3x. Limiar 8.0 separa bem.
    double globalSumMag = 0.0;
    int halfBins = fftSize / 2;
    for (int i = 1; i < halfBins; i++) {
        double m = std::abs(fftData[i]);
        globalSumMag += m;
    }
    double globalMeanMag = globalSumMag / (double)(halfBins - 1);
    const double tonalRatio = 8.0;
    // Exige que o pico escolhido, e não um pico fora da faixa, seja tonal.
    if (globalMeanMag <= 0.0 || maxMag < tonalRatio * globalMeanMag) return 0.0;

    // Se houver vários picos relevantes, use o alvo para desempatar. Um pico
    // isolado longe do alvo permanece válido (por exemplo 95 Hz, alvo 65 Hz).
    if (std::isfinite(targetHz) && targetHz > 0.0) {
        const double minCandidateRatio = 0.25;
        double bestDistance = std::abs(peakBin * binWidth - targetHz);
        for (int i = minBin; i <= maxBin && i < halfBins; i++) {
            const double m = std::abs(fftData[i]);
            if (m < minCandidateRatio * maxMag || m < tonalRatio * globalMeanMag) continue;
            if (m < std::abs(fftData[i - 1]) || m < std::abs(fftData[i + 1])) continue;
            const double distance = std::abs(i * binWidth - targetHz);
            if (distance < bestDistance) {
                peakBin = i;
                bestDistance = distance;
            }
        }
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
    return (frequency >= minFreq && frequency <= maxFreq) ? frequency : 0.0;
}


#ifdef __ANDROID__
#include <jni.h>
extern "C" JNIEXPORT jfloatArray JNICALL
Java_io_github_marcoferrera_drums_MainActivity_spectrum(JNIEnv* env,jclass){
    auto result=env->NewFloatArray(128);
    float values[128];
    for(int i=0;i<128;i++) values[i]=bins[i].load();
    env->SetFloatArrayRegion(result,0,128,values);
    return result;
}
#endif

static double detect(double* x,int n,int type){
    return processAudioBuffer(x,n,22050,type,0);
}
#ifdef __ANDROID__
#include <jni.h>
extern "C" JNIEXPORT jdouble JNICALL
Java_io_github_marcoferrera_drums_MainActivity_measure(JNIEnv* env,jclass,jshortArray data,jint type){
    int n=env->GetArrayLength(data);
    std::vector<short> pcm(n);
    env->GetShortArrayRegion(data,0,n,pcm.data());
    std::vector<double> x(n);
    for(int i=0;i<n;i++) x[i]=pcm[i]/32768.;
    return detect(x.data(),n,type);
}
#endif
