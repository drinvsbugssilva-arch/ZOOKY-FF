cmake_minimum_required(VERSION 3.22.1)
project(zooky)

add_library(zooky SHARED native-lib.cpp)
target_link_libraries(zooky log)
