#include <algorithm>
#include <cstdlib>
#include <filesystem>
#include <iostream>
#include <sstream>
#include <string>
#include <sys/utsname.h>
#include <sys/wait.h>
#include <unistd.h>
#include <vector>

namespace fs = std::filesystem;

static std::string detect_arch() {
    struct utsname buf{};
    if (uname(&buf) == 0 && buf.machine[0] != '\0') {
        return std::string(buf.machine);
    }
    return "aarch64";
}

static std::string get_prefix_java() {
    const char* prefix_env = std::getenv("PREFIX");
    fs::path prefix = prefix_env ? fs::path(prefix_env) : fs::path("/data/data/com.termux/files/usr");
    return (prefix / "bin" / "java").string();
}

static std::string build_classpath(const fs::path& libs_dir) {
    std::vector<std::string> jars;
    if (fs::exists(libs_dir) && fs::is_directory(libs_dir)) {
        for (const auto& entry : fs::directory_iterator(libs_dir)) {
            if (entry.is_regular_file() && entry.path().extension() == ".jar") {
                jars.push_back(entry.path().string());
            }
        }
    }
    std::sort(jars.begin(), jars.end());

    std::string cp;
    for (size_t i = 0; i < jars.size(); ++i) {
        if (i > 0) cp += ":";
        cp += jars[i];
    }
    return cp;
}

static std::vector<std::string> split_ws(const std::string& input) {
    std::istringstream iss(input);
    std::vector<std::string> tokens;
    std::string tok;
    while (iss >> tok) {
        tokens.push_back(tok);
    }
    return tokens;
}

static bool has_flag(const std::vector<std::string>& list, const std::string& flag) {
    return std::find(list.begin(), list.end(), flag) != list.end();
}

static bool has_xmx(const std::vector<std::string>& jvm_args) {
    for (const auto& a : jvm_args) {
        if (a.rfind("-Xmx", 0) == 0) {
            return true;
        }
    }
    return false;
}

int main(int argc, char* argv[]) {
    fs::path root = fs::current_path();
    if (fs::exists("/data/data/com.termux/files/home/mc-launcher-v2")) {
        root = "/data/data/com.termux/files/home/mc-launcher-v2";
    }

    bool advanced = false;
    std::string memory_size = "2G";
    std::vector<std::string> extra_jvm_args;
    std::vector<std::string> positional;

    for (int i = 1; i < argc; ++i) {
        std::string arg = argv[i];
        if (arg == "--advanced" || arg == "-a") {
            advanced = true;
        } else if ((arg == "--memory" || arg == "--mem" || arg == "-m") && i + 1 < argc) {
            memory_size = argv[++i];
        } else if (arg.rfind("--memory=", 0) == 0) {
            memory_size = arg.substr(9);
        } else if (arg.rfind("--mem=", 0) == 0) {
            memory_size = arg.substr(6);
        } else if (arg.rfind("-m=", 0) == 0) {
            memory_size = arg.substr(3);
        } else if (arg.rfind("--jvm=", 0) == 0) {
            advanced = true;
            auto parsed = split_ws(arg.substr(6));
            extra_jvm_args.insert(extra_jvm_args.end(), parsed.begin(), parsed.end());
        } else if (arg == "--jvm" && i + 1 < argc) {
            advanced = true;
            auto parsed = split_ws(argv[++i]);
            extra_jvm_args.insert(extra_jvm_args.end(), parsed.begin(), parsed.end());
        } else {
            positional.push_back(arg);
        }
    }

    std::string arch = detect_arch();
    fs::path native_dir = root / "natives" / arch;
    fs::path lwjgl_so = native_dir / "liblwjgl.so";
    fs::path libs_dir = root / "libs";
    fs::path game_dir = root / "game" / "1.21.4";
    std::string java_exe = get_prefix_java();
    std::string classpath = build_classpath(libs_dir);

    std::cout << "[launcher] Architecture: " << arch << "\n";
    std::cout << "[launcher] Mode:         " << (advanced ? "advanced" : "standard") << "\n";
    std::cout << "[launcher] Memory (-Xmx):" << memory_size << "\n";
    std::cout << "[launcher] Native dir:   " << native_dir << "\n";
    std::cout << "[launcher] LWJGL lib:    " << lwjgl_so << "\n";
    std::cout << "[launcher] Game dir:     " << game_dir << "\n";
    std::cout << "[launcher] Classpath:    " << (classpath.empty() ? "<none>" : classpath) << "\n";
    std::cout << "[launcher] Java binary:  " << java_exe << "\n";

    if (!fs::exists(lwjgl_so)) {
        std::cerr << "[launcher] Warning: liblwjgl.so not found at " << lwjgl_so << "\n";
    }

    if (!fs::exists(java_exe)) {
        std::cerr << "[launcher] Error: java binary not found at " << java_exe << "\n";
        return 1;
    }

    std::string lib_path_prop = "-Djava.library.path=" + native_dir.string();
    std::string lwjgl_path_prop = "-Dorg.lwjgl.librarypath=" + native_dir.string();
    std::string ld_library_path = native_dir.string();
    if (const char* old_ld = std::getenv("LD_LIBRARY_PATH")) {
        if (*old_ld != '\0') {
            ld_library_path += ":" + std::string(old_ld);
        }
    }
    setenv("LD_LIBRARY_PATH", ld_library_path.c_str(), 1);

    std::vector<std::string> args;
    args.push_back(java_exe);
    args.push_back(lib_path_prop);
    args.push_back(lwjgl_path_prop);

    if (!has_xmx(extra_jvm_args)) {
        args.push_back("-Xmx" + memory_size);
    }

    for (const auto& jarg : extra_jvm_args) {
        args.push_back(jarg);
    }

    if (!positional.empty()) {
        if (!classpath.empty()) {
            args.push_back("-cp");
            args.push_back(classpath);
        }

        // First positional item is the main class (e.g., net.minecraft.client.main.Main)
        args.push_back(positional[0]);

        std::vector<std::string> game_args(positional.begin() + 1, positional.end());
        if (!has_flag(game_args, "--version")) {
            game_args.push_back("--version");
            game_args.push_back("1.21.4");
        }
        if (!has_flag(game_args, "--gameDir")) {
            game_args.push_back("--gameDir");
            game_args.push_back(game_dir.string());
        }

        for (const auto& garg : game_args) {
            args.push_back(garg);
        }
    } else {
        args.push_back("-version");
    }

    if (advanced) {
        std::cout << "[launcher] Final exec args:\n";
        for (size_t i = 0; i < args.size(); ++i) {
            std::cout << "  [" << i << "] " << args[i] << "\n";
        }
    }

    std::vector<char*> exec_argv;
    exec_argv.reserve(args.size() + 1);
    for (auto& s : args) {
        exec_argv.push_back(s.data());
    }
    exec_argv.push_back(nullptr);

    pid_t pid = fork();
    if (pid < 0) {
        std::perror("fork");
        return 1;
    }

    if (pid == 0) {
        execv(java_exe.c_str(), exec_argv.data());
        std::perror("execv");
        _exit(127);
    }

    int status = 0;
    if (waitpid(pid, &status, 0) < 0) {
        std::perror("waitpid");
        return 1;
    }

    if (WIFEXITED(status)) {
        int code = WEXITSTATUS(status);
        std::cout << "[launcher] JVM exited with code " << code << "\n";
        return code;
    }

    if (WIFSIGNALED(status)) {
        std::cerr << "[launcher] JVM terminated by signal " << WTERMSIG(status) << "\n";
        return 1;
    }

    return 0;
}
