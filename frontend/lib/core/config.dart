class AppConfig {
  const AppConfig({
    this.name = const String.fromEnvironment(
      'APP_NAME',
      defaultValue: 'PhotoAI Studio',
    ),
    this.supabaseUrl = const String.fromEnvironment('SUPABASE_URL'),
    this.publishableKey = const String.fromEnvironment(
      'SUPABASE_PUBLISHABLE_KEY',
    ),
    this.apiBaseUrl = const String.fromEnvironment(
      'API_BASE_URL',
      defaultValue: 'http://127.0.0.1:8080/api/v1',
    ),
  });
  final String name, supabaseUrl, publishableKey, apiBaseUrl;
  bool get configured =>
      publishableKey.isNotEmpty &&
      safeEndpoint(supabaseUrl) &&
      safeEndpoint(apiBaseUrl);
  static bool safeEndpoint(String value) {
    final uri = Uri.tryParse(value);
    if (uri == null ||
        !uri.hasAuthority ||
        uri.userInfo.isNotEmpty ||
        uri.hasQuery ||
        uri.hasFragment) {
      return false;
    }
    return uri.scheme == 'https' ||
        (uri.scheme == 'http' &&
            ['localhost', '127.0.0.1', '::1'].contains(uri.host));
  }
}
