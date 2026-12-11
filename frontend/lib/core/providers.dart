import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import '../features/auth/auth_repository.dart';
import 'config.dart';

final configProvider = Provider<AppConfig>((ref) => const AppConfig());
final authRepositoryProvider = Provider<AuthRepository>(
  (ref) => SupabaseAuthRepository(Supabase.instance.client),
);
final sessionProvider = StreamProvider<Session?>((ref) async* {
  final auth = ref.watch(authRepositoryProvider);
  yield auth.session;
  yield* auth.sessions;
});

class ThemeController extends Notifier<ThemeMode> {
  @override
  ThemeMode build() => ThemeMode.dark;
  void select(String value) => state = switch (value) {
    'LIGHT' => ThemeMode.light,
    'SYSTEM' => ThemeMode.system,
    _ => ThemeMode.dark,
  };
}

final themeProvider = NotifierProvider<ThemeController, ThemeMode>(
  ThemeController.new,
);

final dioProvider = Provider<Dio>((ref) {
  final base = Uri.parse(ref.watch(configProvider).apiBaseUrl);
  final auth = ref.watch(authRepositoryProvider);
  final dio = Dio(
    BaseOptions(
      baseUrl: base.toString(),
      connectTimeout: const Duration(seconds: 10),
      receiveTimeout: const Duration(seconds: 15),
      followRedirects: false,
    ),
  );
  dio.interceptors.add(
    QueuedInterceptorsWrapper(
      onRequest: (options, handler) async {
        if (options.uri.origin != base.origin ||
            !options.uri.path.startsWith('${base.path}/')) {
          handler.reject(
            DioException(
              requestOptions: options,
              message: 'Unauthorized API destination',
            ),
          );
          return;
        }
        try {
          final token = await auth.accessToken();
          options.headers.remove('Authorization');
          if (token != null) options.headers['Authorization'] = 'Bearer $token';
          handler.next(options);
        } catch (_) {
          handler.reject(
            DioException(
              requestOptions: options,
              message: 'Session unavailable',
            ),
          );
        }
      },
    ),
  );
  ref.onDispose(() => dio.close(force: true));
  return dio;
});

final accountProvider =
    FutureProvider<(Map<String, dynamic>, Map<String, dynamic>)>((ref) async {
      final session = ref.watch(sessionProvider);
      if (session.value == null) throw StateError('Authentication required');
      final dio = ref.watch(dioProvider);
      final profile = await dio.get<Map<String, dynamic>>('/photographers/me');
      final settings = await dio.get<Map<String, dynamic>>('/settings');
      return (profile.data!, settings.data!);
    });
