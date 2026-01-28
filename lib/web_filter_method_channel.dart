import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import 'web_filter_platform_interface.dart';

/// An implementation of [WebFilterPlatform] that uses method channels.
class MethodChannelWebFilter extends WebFilterPlatform {
  /// The method channel used to interact with the native platform.
  @visibleForTesting
  final methodChannel = const MethodChannel('web_filter');

  @override
  Future<String?> getPlatformVersion() async {
    final version = await methodChannel.invokeMethod<String>(
      'getPlatformVersion',
    );
    return version;
  }

  @override
  Future<bool> startVpn(List<String> domains) async {
    final result = await methodChannel.invokeMethod<bool>('startVpn', {
      'domains': domains,
    });
    return result ?? false;
  }

  @override
  Future<void> stopVpn() async {
    await methodChannel.invokeMethod<void>('stopVpn');
  }
}
