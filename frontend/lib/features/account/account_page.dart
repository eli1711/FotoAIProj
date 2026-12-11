import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/providers.dart';

class AccountPage extends ConsumerStatefulWidget {
  const AccountPage({super.key});
  @override
  ConsumerState<AccountPage> createState() => _AccountPageState();
}

class _AccountPageState extends ConsumerState<AccountPage> {
  final _name = TextEditingController(), _business = TextEditingController();
  final _form = GlobalKey<FormState>();
  bool _loaded = false, _busy = false;
  String _theme = 'DARK', _performance = 'ECONOMICAL';
  String? _message;
  @override
  void dispose() {
    _name.dispose();
    _business.dispose();
    super.dispose();
  }

  Future<void> _save() async {
    if (!_form.currentState!.validate()) return;
    setState(() {
      _busy = true;
      _message = null;
    });
    try {
      final dio = ref.read(dioProvider);
      await dio.patch(
        '/photographers/me',
        data: {
          'displayName': _name.text.trim(),
          'businessName': _business.text.trim(),
        },
      );
      await dio.patch(
        '/settings',
        data: {'theme': _theme, 'performanceProfile': _performance},
      );
      ref.read(themeProvider.notifier).select(_theme);
      ref.invalidate(accountProvider);
      if (mounted) setState(() => _message = 'Perfil e preferências salvos.');
    } catch (_) {
      if (mounted) {
        setState(
          () => _message = 'Não foi possível salvar tudo. Confira a conexão e tente novamente.',
        );
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _logout() async {
    setState(() => _busy = true);
    try {
      await ref.read(authRepositoryProvider).logout();
      ref.invalidate(accountProvider);
      ref.read(themeProvider.notifier).select('DARK');
    } catch (_) {
      if (mounted) {
        setState(
          () => _message = 'Não foi possível confirmar a saída no servidor. Tente novamente com conexão.',
        );
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final account = ref.watch(accountProvider);
    return Scaffold(
      appBar: AppBar(
        leading: IconButton(
          tooltip: 'Painel',
          onPressed: () => context.go('/dashboard'),
          icon: const Icon(Icons.dashboard_outlined),
        ),
        title: Text(ref.watch(configProvider).name),
        actions: [
          TextButton(
            onPressed: _busy ? null : _logout,
            child: const Text('Sair'),
          ),
        ],
      ),
      body: account.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stack) => Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Text(
                'Não foi possível carregar sua conta. Verifique a sessão e o servidor.',
              ),
              TextButton(
                onPressed: () => ref.invalidate(accountProvider),
                child: const Text('Tentar novamente'),
              ),
            ],
          ),
        ),
        data: (data) {
          if (!_loaded) {
            _loaded = true;
            _name.text = data.$1['displayName'] as String? ?? '';
            _business.text = data.$1['businessName'] as String? ?? '';
            _theme = data.$2['theme'] as String? ?? 'DARK';
            _performance =
                data.$2['performanceProfile'] as String? ?? 'ECONOMICAL';
            WidgetsBinding.instance.addPostFrameCallback((_) {
              if (mounted) ref.read(themeProvider.notifier).select(_theme);
            });
          }
          return Align(
            alignment: Alignment.topCenter,
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(24),
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 640),
                child: Form(
                  key: _form,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Text(
                        'Seu perfil',
                        style: Theme.of(context).textTheme.headlineMedium,
                      ),
                      const SizedBox(height: 8),
                      const Text(
                        'Configure sua conta. Projetos e biblioteca serão entregues na Fase 2.',
                      ),
                      const SizedBox(height: 24),
                      TextFormField(
                        controller: _name,
                        enabled: !_busy,
                        decoration: const InputDecoration(labelText: 'Nome'),
                        maxLength: 160,
                        validator: (v) => (v ?? '').trim().isEmpty
                            ? 'Informe seu nome.'
                            : null,
                      ),
                      TextFormField(
                        controller: _business,
                        enabled: !_busy,
                        maxLength: 160,
                        decoration: const InputDecoration(
                          labelText: 'Identificação profissional',
                        ),
                      ),
                      const SizedBox(height: 16),
                      DropdownButtonFormField<String>(
                        initialValue: _theme,
                        decoration: const InputDecoration(labelText: 'Tema'),
                        items: const [
                          DropdownMenuItem(
                            value: 'DARK',
                            child: Text('Escuro'),
                          ),
                          DropdownMenuItem(
                            value: 'LIGHT',
                            child: Text('Claro'),
                          ),
                          DropdownMenuItem(
                            value: 'SYSTEM',
                            child: Text('Sistema'),
                          ),
                        ],
                        onChanged: _busy
                            ? null
                            : (v) => setState(() => _theme = v!),
                      ),
                      const SizedBox(height: 16),
                      DropdownButtonFormField<String>(
                        initialValue: _performance,
                        decoration: const InputDecoration(
                          labelText: 'Perfil de desempenho',
                        ),
                        items: const [
                          DropdownMenuItem(
                            value: 'ECONOMICAL',
                            child: Text('Econômico'),
                          ),
                          DropdownMenuItem(
                            value: 'BALANCED',
                            child: Text('Equilibrado'),
                          ),
                          DropdownMenuItem(
                            value: 'HIGH_QUALITY',
                            child: Text('Alta qualidade'),
                          ),
                        ],
                        onChanged: _busy
                            ? null
                            : (v) => setState(() => _performance = v!),
                      ),
                      if (_message != null)
                        Padding(
                          padding: const EdgeInsets.symmetric(vertical: 16),
                          child: Semantics(
                            liveRegion: true,
                            child: Text(_message!),
                          ),
                        ),
                      const SizedBox(height: 24),
                      FilledButton(
                        onPressed: _busy ? null : _save,
                        child: Text(_busy ? 'Salvando…' : 'Salvar'),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          );
        },
      ),
    );
  }
}
