cmake_minimum_required(VERSION 3.22)

project("grimsh")

set(CMAKE_CXX_STANDARD 17)

add_compile_options(-Werror=format -fdata-sections -ffunction-sections -fno-exceptions -fno-rtti -fno-threadsafe-statics)

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    message("Building Release...")
    add_compile_options(-Os -flto -fvisibility=hidden -fvisibility-inlines-hidden)
    add_link_options(-flto -Wl,--exclude-libs,ALL -Wl,--gc-sections -Wl,--strip-all)
else()
    message("Building Debug...")
    add_definitions(-DDEBUG)
endif()

find_package(cxx REQUIRED CONFIG)

# Packaged as libgrimsh.so so it lands in nativeLibraryDir, where exec is allowed (W^X).
add_executable(libgrimsh.so
        main.cpp transport.cpp daemon.cpp)

target_link_libraries(libgrimsh.so log cxx::cxx)

# Server side: the JNI library behind PtyHost, which forks the remote shell on a PTY or pipes.
add_library(grimsh_host SHARED
        host/pty_host.cpp host/pts.cpp)

target_link_libraries(grimsh_host log cxx::cxx)

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    add_custom_command(TARGET libgrimsh.so POST_BUILD
            COMMAND ${CMAKE_STRIP} --remove-section=.comment "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}/libgrimsh.so")
    add_custom_command(TARGET grimsh_host POST_BUILD
            COMMAND ${CMAKE_STRIP} --remove-section=.comment "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}/libgrimsh_host.so")
endif()
