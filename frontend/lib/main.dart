import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:material_ui/material_ui.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'app.dart';
import 'core/config.dart';
import 'core/secure_auth_storage.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  const config = AppConfig();
  try {
    if (config.configured) {
      const storage = FlutterSecureStorage();
      final namespace = Uri.parse(config.supabaseUrl).authority;
      await Supabase.initialize(
        url: config.supabaseUrl,
        publishableKey: config.publishableKey,
        debug: false,
        authOptions: FlutterAuthClientOptions(
          authFlowType: AuthFlowType.pkce,
          localStorage: SecureAuthStorage(storage, namespace),
          pkceAsyncStorage: SecurePkceStorage(storage, namespace),
          detectSessionInUri: false,
        ),
      );
    }
    runApp(const ProviderScope(child: PhotoAiApp()));
  } catch (_) {
    runApp(
      const MaterialApp(
        home: Scaffold(
          body: Center(
            child: Text(
              'Não foi possível inicializar a sessão segura. Verifique a configuração e o cofre do sistema e reinicie.',
            ),
          ),
        ),
      ),
    );
  }
}
