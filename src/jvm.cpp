#include "jvm.hpp"
#include <iostream>
#include <unistd.h>

std::vector<std::string> build_jvm_argv(const LaunchConfig& cfg) {
    std::vector<std::string> argv;
    argv.push_back(cfg.java_bin);
    argv.push_back("-Xmx" + std::to_string(cfg.ram_mb) + "m");
    argv.push_back("-Djna.noclasspath=true");
    argv.push_back("-Djna.nosys=true");
    if (!cfg.lwjgl_lib_path.empty()) {
        argv.push_back("-Dorg.lwjgl.librarypath=" + cfg.lwjgl_lib_path);
    }
    if (!cfg.classpath.empty()) {
        argv.push_back("-cp");
        argv.push_back(cfg.classpath);
    }
    argv.push_back(cfg.main_class);
    for (const auto& arg : cfg.game_args) {
        argv.push_back(arg);
    }
    return argv;
}

void print_dry_run(const std::vector<std::string>& argv) {
    for (size_t i = 0; i < argv.size(); ++i) {
        if (i > 0) std::cout << ' ';
        std::cout << argv[i];
    }
    std::cout << '\n';
}

int run_jvm(const std::vector<std::string>& argv) {
    if (argv.empty()) return 1;
    std::vector<char*> c_args;
    c_args.reserve(argv.size() + 1);
    for (const auto& s : argv) {
        c_args.push_back(const_cast<char*>(s.c_str()));
    }
    c_args.push_back(nullptr);
    execvp(c_args[0], c_args.data());
    perror("execvp failed");
    return 127;
}
