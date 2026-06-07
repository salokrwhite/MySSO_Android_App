cmake_minimum_required(VERSION 3.22.1)

project(mysso_hardening)

add_library(mysso_hardening SHARED native_hardening.cpp)

target_compile_definitions(mysso_hardening PRIVATE
    MYSSO_EXPECTED_PACKAGE="${MYSSO_EXPECTED_PACKAGE}"
    MYSSO_EXPECTED_SIGNATURE_SHA256="${MYSSO_EXPECTED_SIGNATURE_SHA256}"
    MYSSO_ALLOW_UNKNOWN_INSTALLER=${MYSSO_ALLOW_UNKNOWN_INSTALLER}
)

target_link_libraries(mysso_hardening log)
