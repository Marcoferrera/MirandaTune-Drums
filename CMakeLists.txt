cmake_minimum_required(VERSION 3.22)
project(tuner)
add_library(tuner SHARED src/main/cpp/engine.cpp)
target_compile_options(tuner PRIVATE -O3 -std=c++17)
