#include "RestClient.h"

#define CPPHTTPLIB_OPENSSL_SUPPORT
#include <httplib.h>
#include <nlohmann/json.hpp>
#include <spdlog/spdlog.h>

#include "AppInfo.h"

#include <algorithm>
#include <chrono>
#include <mutex>
#include <sstream>
#include <vector>

std::string RestClient::CheckForUpdates(const std::string &product, const std::string &platform) {
  httplib::Client client("https://meis-apps.com");
  client.set_connection_timeout(5, 0);
  client.set_read_timeout(5, 0);
  client.set_write_timeout(5, 0);
  auto result = client.Get(fmt::format("/rest/checkUpdates?product={}&platform={}&currVersion={}", product, platform, AppInfo::GetVersion()));
  if(!result)
    throw std::runtime_error(to_string(result.error()));
  auto resultJson = nlohmann::json::parse(result->body);
  return resultJson["version"];
}

static std::vector<int> VersionParts(const std::string &v) {
  std::vector<int> parts{};
  std::stringstream ss(v.substr(0, v.find('-')));
  std::string item{};
  while(std::getline(ss, item, '.')) {
    try {
      parts.push_back(std::stoi(item));
    } catch(...) {
      parts.push_back(0);
    }
  }
  return parts;
}

bool RestClient::IsNewerVersion(const std::string &candidate, const std::string &current) {
  auto a = VersionParts(candidate);
  auto b = VersionParts(current);
  for(size_t i = 0; i < std::max(a.size(), b.size()); i++) {
    int x = i < a.size() ? a[i] : 0;
    int y = i < b.size() ? b[i] : 0;
    if(x != y)
      return x > y;
  }
  return false;
}

std::string RestClient::NewerItalockVersion() {
  static std::mutex mutex{};
  static std::string latest{};
  static std::chrono::steady_clock::time_point checkedAt{};
  static bool checked = false;
  std::lock_guard lock(mutex);
  auto now = std::chrono::steady_clock::now();
  if(!checked || now - checkedAt > std::chrono::hours(12)) {
    try {
      httplib::Client client("https://api.github.com");
      client.set_connection_timeout(10, 0);
      client.set_read_timeout(10, 0);
      client.set_follow_location(true);
      auto result = client.Get("/repos/Oitalao/Italock/releases/latest", {{"User-Agent", "Italock"}, {"Accept", "application/vnd.github+json"}});
      if(result && result->status == 200) {
        auto tag = nlohmann::json::parse(result->body).value("tag_name", std::string());
        if(!tag.empty() && (tag[0] == 'v' || tag[0] == 'V'))
          tag = tag.substr(1);
        latest = tag;
        checked = true;
        checkedAt = now;
      } else {
        spdlog::info("Procura de versao nova: sem resposta ({}).", result ? std::to_string(result->status) : to_string(result.error()));
      }
    } catch(const std::exception &ex) {
      spdlog::info("Procura de versao nova falhou: {}", ex.what());
    }
  }
  return !latest.empty() && IsNewerVersion(latest, AppInfo::GetItalockVersion()) ? latest : std::string();
}

std::string RestClient::ItalockDownloadUrl() {
#ifdef WINDOWS
  return "https://github.com/Oitalao/Italock/releases/latest/download/ItalockWindows.exe";
#else
  return "https://github.com/Oitalao/Italock/releases/latest/download/ItalockLinux.run";
#endif
}
