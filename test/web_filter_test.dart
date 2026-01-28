import 'package:flutter_test/flutter_test.dart';
import 'package:web_filter/web_filter.dart';
import 'package:web_filter/web_filter_platform_interface.dart';
import 'package:web_filter/web_filter_method_channel.dart';
import 'package:plugin_platform_interface/plugin_platform_interface.dart';

class MockWebFilterPlatform
    with MockPlatformInterfaceMixin
    implements WebFilterPlatform {
  @override
  Future<String?> getPlatformVersion() => Future.value('42');

  @override
  Future<bool> startVpn(List<String> domains) => Future.value(true);

  @override
  Future<void> stopVpn() => Future.value();
}

void main() {
  final WebFilterPlatform initialPlatform = WebFilterPlatform.instance;

  test('$MethodChannelWebFilter is the default instance', () {
    expect(initialPlatform, isInstanceOf<MethodChannelWebFilter>());
  });

  test('getPlatformVersion', () async {
    WebFilter webFilterPlugin = WebFilter();
    MockWebFilterPlatform fakePlatform = MockWebFilterPlatform();
    WebFilterPlatform.instance = fakePlatform;

    expect(await webFilterPlugin.getPlatformVersion(), '42');
  });
}
