import 'package:plugin_platform_interface/plugin_platform_interface.dart';

import 'web_filter_method_channel.dart';

abstract class WebFilterPlatform extends PlatformInterface {
  /// Constructs a WebFilterPlatform.
  WebFilterPlatform() : super(token: _token);

  static final Object _token = Object();

  static WebFilterPlatform _instance = MethodChannelWebFilter();

  /// The default instance of [WebFilterPlatform] to use.
  ///
  /// Defaults to [MethodChannelWebFilter].
  static WebFilterPlatform get instance => _instance;

  /// Platform-specific implementations should set this with their own
  /// platform-specific class that extends [WebFilterPlatform] when
  /// they register themselves.
  static set instance(WebFilterPlatform instance) {
    PlatformInterface.verifyToken(instance, _token);
    _instance = instance;
  }

  Future<String?> getPlatformVersion() {
    throw UnimplementedError('platformVersion() has not been implemented.');
  }

  Future<bool> startVpn(List<String> domains) {
    throw UnimplementedError('startVpn() has not been implemented.');
  }

  Future<void> stopVpn() {
    throw UnimplementedError('stopVpn() has not been implemented.');
  }
}
