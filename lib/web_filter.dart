import 'web_filter_platform_interface.dart';

class WebFilter {
  Future<String?> getPlatformVersion() {
    return WebFilterPlatform.instance.getPlatformVersion();
  }

  Future<bool> startVpn(List<String> domains) {
    return WebFilterPlatform.instance.startVpn(domains);
  }

  Future<void> stopVpn() {
    return WebFilterPlatform.instance.stopVpn();
  }
}
