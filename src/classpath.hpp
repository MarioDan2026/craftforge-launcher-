#pragma once
#include <string>
#include <vector>

std::string join_classpath(const std::vector<std::string>& jars);
bool sync_lwjgl_sha1(const std::string& so_path, const std::vector<std::string>& jars);
