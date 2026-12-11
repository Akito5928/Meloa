cmake_minimum_required(VERSION 3.22.1)
project(meloaffmpeg C CXX)

set(CMAKE_CXX_STANDARD 11)

# FFmpeg static libraries built by scripts/build_ffmpeg_android.sh (repo-root/ffmpeg-android/<abi>/).
set(FFMPEG_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/../../../../ffmpeg-android/${ANDROID_ABI}")

foreach(ffmpeg_lib avutil swresample avcodec)
    add_library(${ffmpeg_lib} STATIC IMPORTED)
    set_target_properties(${ffmpeg_lib} PROPERTIES
            IMPORTED_LOCATION ${FFMPEG_ROOT}/lib/lib${ffmpeg_lib}.a)
endforeach()

include_directories(${FFMPEG_ROOT}/include)
find_library(android_log_lib log)

add_library(meloaffmpeg SHARED ffmpeg_jni.cc)

target_link_libraries(meloaffmpeg
        PRIVATE android
        PRIVATE swresample
        PRIVATE avcodec
        PRIVATE avutil
        PRIVATE ${android_log_lib})

if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_link_options(meloaffmpeg PRIVATE "-Wl,-Bsymbolic")
endif()

# 16 KB ELF alignment (Android 15+ devices with 16 KB memory pages).
target_link_options(meloaffmpeg PRIVATE "-Wl,-z,max-page-size=16384")
