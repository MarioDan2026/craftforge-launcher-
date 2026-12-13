#pragma once
#include <string>
#include <vector>

struct ManifestData {
    std::string main_class;
    std::vector<std::string> jar_paths;
    std::vector<std::string> game_args;
};

ManifestData load_manifest(const std::string& version, bool with_sodium);
