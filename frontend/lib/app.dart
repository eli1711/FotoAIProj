import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'core/providers.dart';
import 'features/auth/auth_page.dart';
import 'features/account/account_page.dart';
import 'features/workspace/dashboard_page.dart';
import 'features/workspace/projects_page.dart';

class _SessionRefresh extends ChangeNotifier {
  _SessionRefresh(Stream<Object?> events) {
    _subscription = events.listen(
      (_) => notifyListeners(),
      onError: (Object _) => notifyListeners(),
    );
  }
  late final StreamSubscription<Object?> _subscription;
  @override
  void dispose() {
    _subscription.cancel();
    super.dispose();
  }
}

final routerProvider = Provider<GoRouter>((ref) {
  final auth = ref.watch(authRepositoryProvider);
  final refresh = _SessionRefresh(auth.sessions);
  final router = GoRouter(
    initialLocation: '/login',
    refreshListenable: refresh,
    redirect: (context, state) {
      final path = state.uri.path;
      if (auth.session == null &&
          !['/login', '/register', '/confirm', '/recover'].contains(path)) {
        return '/login';
      }
      if (auth.session != null &&
          ['/login', '/register', '/confirm'].contains(path)) {
        return '/dashboard';
      }
      return null;
    },
    routes: [
      GoRoute(
        path: '/login',
        builder: (c, s) => const AuthPage(mode: AuthMode.login),
      ),
      GoRoute(
        path: '/register',
        builder: (c, s) => const AuthPage(mode: AuthMode.register),
      ),
      GoRoute(
        path: '/confirm',
        builder: (c, s) => const AuthPage(mode: AuthMode.confirm),
      ),
      GoRoute(
        path: '/recover',
        builder: (c, s) => const AuthPage(mode: AuthMode.recover),
      ),
      GoRoute(path: '/profile', builder: (c, s) => const AccountPage()),
      GoRoute(path: '/dashboard', builder: (c, s) => const DashboardPage()),
      GoRoute(path: '/projects', builder: (c, s) => const ProjectsPage()),
      GoRoute(
        path: '/notifications',
        builder: (c, s) => const NotificationsPage(),
      ),
    ],
  );
  ref.onDispose(() {
    router.dispose();
    refresh.dispose();
  });
  return router;
});

class PhotoAiApp extends ConsumerWidget {
  const PhotoAiApp({super.key});
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final config = ref.watch(configProvider);
    final theme = ThemeData(
      colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xff9aa9ce)),
      useMaterial3: true,
    );
    final dark = ThemeData(
      colorScheme: ColorScheme.fromSeed(
        seedColor: const Color(0xff9aa9ce),
        brightness: Brightness.dark,
      ),
      useMaterial3: true,
    );
    if (!config.configured) {
      return MaterialApp(
        title: config.name,
        theme: dark,
        home: Scaffold(
          appBar: AppBar(title: Text(config.name)),
          body: const Center(
            child: Padding(
              padding: EdgeInsets.all(24),
              child: Text(
                'Configure SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY e API_BASE_URL para iniciar. Consulte docs/PHASE_1.md.',
                textAlign: TextAlign.center,
              ),
            ),
          ),
        ),
      );
    }
    return MaterialApp.router(
      title: config.name,
      theme: theme,
      darkTheme: dark,
      themeMode: ref.watch(themeProvider),
      routerConfig: ref.watch(routerProvider),
    );
  }
}
