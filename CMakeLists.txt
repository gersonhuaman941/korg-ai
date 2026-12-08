cmake_minimum_required(VERSION 3.22.1)
project(musicstyleaudio LANGUAGES CXX)

add_library(musicstyleaudio SHARED fluidsynth_jni.cpp)
target_compile_features(musicstyleaudio PRIVATE cxx_std_17)
target_compile_options(musicstyleaudio PRIVATE -Wall -Wextra -Werror=return-type)
find_library(log-lib log)
find_library(dl-lib dl)
target_link_libraries(musicstyleaudio PRIVATE ${log-lib} ${dl-lib})
