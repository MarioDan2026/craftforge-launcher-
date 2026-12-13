#include "classpath.hpp"

std::string join_classpath(const std::vector<std::string>& jars) {
    std::string out;
    for (size_t i = 0; i < jars.size(); ++i) {
        if (i > 0) out += ':';
        out += jars[i];
    }
    return out;
}

bool sync_lwjgl_sha1(const std::string& so_path, const std::vector<std::string>& jars) {
    (void)so_path;
    (void)jars;
    return true;
}
