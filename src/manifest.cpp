#include "manifest.hpp"

ManifestData load_manifest(const std::string& version, bool with_sodium) {
    (void)version;
    (void)with_sodium;
    ManifestData data;
    data.main_class = "net.fabricmc.loader.impl.launch.knot.KnotClient";
    return data;
}
