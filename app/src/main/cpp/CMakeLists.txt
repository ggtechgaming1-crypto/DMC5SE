cmake_minimum_required(VERSION 3.22.1)
project("dmc5se_engine")

add_library(
    dmc5se_engine
    SHARED
    engine_launcher.cpp
)

find_library(log-lib log)

target_link_libraries(
    dmc5se_engine
    ${log-lib}
)
