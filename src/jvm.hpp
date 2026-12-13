#pragma once
#include <string>
#include <vector>

struct LaunchConfig {
    std::string java_bin = "java";
    int ram_mb = 1024;
    std::string classpath;
    std::string lwjgl_lib_path;
    std::string main_class;
    std::vector<std::string> game_args;
};

std::vector<std::string> build_jvm_argv(const LaunchConfig& cfg);
void print_dry_run(const std::vector<std::string>& argv);
int run_jvm(const std::vector<std::string>& argv);
