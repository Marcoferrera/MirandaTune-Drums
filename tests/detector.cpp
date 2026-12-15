#include <iostream>
#include <random>

#include "../src/main/cpp/engine.cpp"
int main() {
    const int n = 4608;
    double x[n] = {};
    if (detect(x, n, 0) != 0) return 1;
    std::mt19937 gen(42);
    std::normal_distribution<double> noise(0, 0.02);
    for (auto& v : x) v = noise(gen);
    if (detect(x, n, 0) != 0) return 2;
    std::pair<double, int> samples[] = {{196, 0}, {146.83, 2}, {110, 3},
                                        {98, 4},  {65.41, 1},  {95, 1}};
    for (auto [f, t] : samples) {
        for (int i = 0; i < n; i++)
            x[i] = 0.55 * sin(2 * kPi * f * i / 22050) * exp(-0.6 * i / n) + noise(gen) * .05;
        double y = detect(x, n, t);
        std::cout << f << " -> " << y << std::endl;
        if (!(y > 0) || fabs(y - f) > 1) return 3;
    }
    auto hit = [&](double hz, double other, double strength, double decay, int type) {
        for (int i = 0; i < n; ++i) {
            double t = 2 * kPi * i / 22050;
            x[i] = (.26 * sin(t * hz) + strength * sin(t * other)) * exp(-decay * i / n);
        }
        return detect(x, n, type);
    };
    if (std::abs(hit(48, 96, .58, 2, 1) - 48) > 1) return 4;
    if (hit(92, 129, .24, 1, 4) != 0) return 5;
    if (hit(65, 0, 0, 0, 1) != 0) return 6;
    if (hit(350, 0, 0, 1, 0) != 0) return 7;
    if (hit(150, 0, 0, 1, 0) == 0) return 8;
    for (auto& v : x) v = 1;
    if (detect(x, n, 0) != 0) return 9;
    int tested = 0;
    double worst = 0;
    const int ranges[][2] = {{140, 260}, {40, 110}, {110, 220}, {90, 180}, {55, 145}};
    for (int type = 0; type < 5; ++type) {
        for (int f = ranges[type][0]; f <= ranges[type][1]; ++f) {
            double y = hit(f, f * 2, .09, 2, type);
            if (!(std::abs(y - f) <= 1)) {
                std::cerr << "FAIL type " << type << " " << f << " -> " << y << std::endl;
                return 10;
            }
            ++tested;
            worst = std::max(worst, std::abs(y - f));
        }
    }
    std::cout << tested << " pitches, max Hz " << worst << std::endl;
}
