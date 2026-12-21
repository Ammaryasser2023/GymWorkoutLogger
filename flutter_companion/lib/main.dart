import 'dart:async';
import 'package:flutter/material.dart';
import 'package:app_links/app_links.dart';
import 'screens/calorie_calculator_screen.dart';
import 'screens/hiit_timer_screen.dart';

void main() {
  runApp(const GymCompanionApp());
}

/// Main entry point for the Gym Companion Flutter application.
/// Manages top-level navigation, deep links handling, and app theming.
class GymCompanionApp extends StatefulWidget {
  const GymCompanionApp({super.key});


  @override
  State<GymCompanionApp> createState() => _GymCompanionAppState();
}

class _GymCompanionAppState extends State<GymCompanionApp> {
  final _appLinks = AppLinks();
  StreamSubscription<Uri>? _linkSubscription;
  int _currentIndex = 0;

  @override
  void initState() {
    super.initState();
    _initDeepLinks();
  }

  void _initDeepLinks() async {
    _linkSubscription = _appLinks.uriLinkStream.listen((uri) {
      debugPrint('Received Deep Link: $uri');
      _handleDeepLink(uri);
    }, onError: (err) {
      debugPrint('Deep Link Error: $err');
    });
  }

  void _handleDeepLink(Uri uri) {
    if (uri.scheme == 'gymcompanion') {
      if (uri.host == 'hiit-timer' || uri.path.contains('hiit')) {
        setState(() => _currentIndex = 1);
      } else if (uri.host == 'calorie-calculator' || uri.path.contains('calorie')) {
        setState(() => _currentIndex = 0);
      }
    }
  }

  @override
  void dispose() {
    _linkSubscription?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Gym Companion',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFF1E88E5),
          brightness: Brightness.light,
        ),
        useMaterial3: true,
      ),
      darkTheme: ThemeData(
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFF1E88E5),
          brightness: Brightness.dark,
        ),
        useMaterial3: true,
      ),
      home: Scaffold(
        body: IndexedStack(
          index: _currentIndex,
          children: const [
            CalorieCalculatorScreen(),
            HiitTimerScreen(),
          ],
        ),
        bottomNavigationBar: NavigationBar(
          selectedIndex: _currentIndex,
          onDestinationSelected: (index) {
            setState(() => _currentIndex = index);
          },
          destinations: const [
            NavigationDestination(
              icon: Icon(Icons.calculate_outlined),
              selectedIcon: Icon(Icons.calculate),
              label: 'Calorie Calculator',
            ),
            NavigationDestination(
              icon: Icon(Icons.timer_outlined),
              selectedIcon: Icon(Icons.timer),
              label: 'HIIT Timer',
            ),
          ],
        ),
      ),
    );
  }
}
