#ifndef PCBU_DESKTOP_RESTCLIENT_H
#define PCBU_DESKTOP_RESTCLIENT_H

#include <cstdint>
#include <string>

class RestClient {
public:
  static std::string CheckForUpdates(const std::string &product, const std::string &platform);

  // Italock: versao nova publicada no GitHub (ex.: "1.10.2") ou vazio (em dia, sem internet ou erro). Bloqueia ate
  // ~10 s na primeira vez; depois devolve o resultado guardado por 12 h. So pede a versao: nao manda nada do PC.
  static std::string NewerItalockVersion();
  // Endereco do instalador mais novo deste sistema (Windows ou Linux).
  static std::string ItalockDownloadUrl();
  // "1.10.1" e mais nova que "1.10.0" (numero a numero; texto depois de "-" e ignorado).
  static bool IsNewerVersion(const std::string &candidate, const std::string &current);

private:
  RestClient() = default;
};

#endif // PCBU_DESKTOP_RESTCLIENT_H
