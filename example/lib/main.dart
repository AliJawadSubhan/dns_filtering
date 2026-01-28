import 'package:flutter/material.dart';
import 'dart:async';

import 'package:flutter/services.dart';
import 'package:web_filter/web_filter.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatefulWidget {
  const MyApp({super.key});

  @override
  State<MyApp> createState() => _MyAppState();
}

class _MyAppState extends State<MyApp> {
  String _platformVersion = 'Unknown';
  bool _vpnActive = false;
  final _webFilterPlugin = WebFilter();
  final _domainController = TextEditingController(
    text: 'facebook.com, twitter.com',
  );

  @override
  void initState() {
    super.initState();
    initPlatformState();
  }

  Future<void> initPlatformState() async {
    String platformVersion;
    try {
      platformVersion =
          await _webFilterPlugin.getPlatformVersion() ??
          'Unknown platform version';
    } on PlatformException {
      platformVersion = 'Failed to get platform version.';
    }

    if (!mounted) return;

    setState(() {
      _platformVersion = platformVersion;
    });
  }

  Future<void> _toggleVpn() async {
    try {
      if (_vpnActive) {
        await _webFilterPlugin.stopVpn();
        setState(() => _vpnActive = false);
      } else {
        final domains = _domainController.text
            .split(',')
            .map((e) => e.trim())
            .where((e) => e.isNotEmpty)
            .toList();
        final success = await _webFilterPlugin.startVpn(domains);
        setState(() => _vpnActive = success);
      }
    } on PlatformException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(
        context,
      ).showSnackBar(SnackBar(content: Text('Error: ${e.message}')));
    }
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      home: Scaffold(
        appBar: AppBar(title: const Text('Web Filter Plugin Example')),
        body: Padding(
          padding: const EdgeInsets.all(16.0),
          child: Column(
            children: [
              Text('Running on: $_platformVersion'),
              const SizedBox(height: 20),
              TextField(
                controller: _domainController,
                decoration: const InputDecoration(
                  labelText: 'Blocked Domains (comma separated)',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 20),
              ElevatedButton(
                onPressed: _toggleVpn,
                style: ElevatedButton.styleFrom(
                  backgroundColor: _vpnActive ? Colors.red : Colors.green,
                  foregroundColor: Colors.white,
                ),
                child: Text(_vpnActive ? 'Stop VPN' : 'Start VPN'),
              ),
              const SizedBox(height: 20),
              Text(
                'Status: ${_vpnActive ? "ACTIVE" : "INACTIVE"}',
                style: TextStyle(
                  fontWeight: FontWeight.bold,
                  color: _vpnActive ? Colors.green : Colors.grey,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
//a