#include "auth.hpp"

AuthSession resolve_session() {
    return AuthSession{"Player", "00000000-0000-0000-0000-000000000000", "0"};
}

std::vector<std::string> build_auth_args(const AuthSession& session) {
    return {
        "--username", session.username,
        "--uuid", session.uuid,
        "--accessToken", session.access_token
    };
}
