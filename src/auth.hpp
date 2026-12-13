#pragma once
#include <string>
#include <vector>

struct AuthSession {
    std::string username;
    std::string uuid;
    std::string access_token;
};

AuthSession resolve_session();
std::vector<std::string> build_auth_args(const AuthSession& session);
