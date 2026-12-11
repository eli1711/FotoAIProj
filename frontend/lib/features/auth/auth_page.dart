import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/providers.dart';

enum AuthMode { login, register, confirm, recover }

class AuthPage extends ConsumerStatefulWidget {
  const AuthPage({required this.mode, super.key});
  final AuthMode mode;
  @override
  ConsumerState<AuthPage> createState() => _AuthPageState();
}

class _AuthPageState extends ConsumerState<AuthPage> {
  final _form = GlobalKey<FormState>();
  final _email = TextEditingController();
  final _password = TextEditingController();
  final _code = TextEditingController();
  bool _busy = false;
  int _recoveryStep = 0;
  String? _message;
  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    _code.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_form.currentState!.validate()) return;
    setState(() {
      _busy = true;
      _message = null;
    });
    final auth = ref.read(authRepositoryProvider);
    final email = _email.text.trim();
    try {
      switch (widget.mode) {
        case AuthMode.login:
          await auth.login(email, _password.text);
          if (mounted) context.go('/dashboard');
        case AuthMode.register:
          await auth.register(email, _password.text);
          if (mounted) {
            context.go(auth.session == null ? '/confirm' : '/dashboard');
          }
        case AuthMode.confirm:
          await auth.verify(email, _code.text.trim(), recovery: false);
          if (mounted) context.go('/dashboard');
        case AuthMode.recover:
          if (_recoveryStep == 0) {
            await auth.requestRecovery(email);
            if (mounted) {
              setState(() {
                _recoveryStep = 1;
                _message =
                    'Se houver cadastro, um código será enviado ao seu e-mail.';
              });
            }
          } else if (_recoveryStep == 1) {
            await auth.verify(email, _code.text.trim(), recovery: true);
            if (mounted) {
              setState(() {
                _recoveryStep = 2;
                _message = 'Código validado. Escolha uma nova senha.';
              });
            }
          } else {
            await auth.changePassword(_password.text);
            if (mounted) context.go('/login');
          }
      }
    } catch (_) {
      if (mounted) {
        setState(
          () => _message = 'Não foi possível concluir. Confira os dados, o código e a conexão e tente novamente.',
        );
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final title = switch (widget.mode) {
      AuthMode.login => 'Entrar',
      AuthMode.register => 'Criar conta',
      AuthMode.confirm => 'Confirmar cadastro',
      AuthMode.recover => 'Recuperar senha',
    };
    final showPassword =
        widget.mode == AuthMode.login ||
        widget.mode == AuthMode.register ||
        (widget.mode == AuthMode.recover && _recoveryStep == 2);
    final showCode =
        widget.mode == AuthMode.confirm ||
        (widget.mode == AuthMode.recover && _recoveryStep == 1);
    return Scaffold(
      appBar: AppBar(title: Text(ref.watch(configProvider).name)),
      body: Center(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(24),
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 420),
            child: AutofillGroup(
              child: Form(
                key: _form,
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    const Icon(Icons.camera_alt_outlined, size: 52),
                    const SizedBox(height: 16),
                    Text(
                      title,
                      style: Theme.of(context).textTheme.headlineMedium,
                    ),
                    const SizedBox(height: 24),
                    TextFormField(
                      controller: _email,
                      enabled: !_busy && _recoveryStep == 0,
                      decoration: const InputDecoration(labelText: 'E-mail'),
                      keyboardType: TextInputType.emailAddress,
                      autofillHints: const [AutofillHints.email],
                      validator: (v) => (v ?? '').contains('@')
                          ? null
                          : 'Informe um e-mail válido.',
                    ),
                    if (showPassword) ...[
                      const SizedBox(height: 16),
                      TextFormField(
                        controller: _password,
                        enabled: !_busy,
                        obscureText: true,
                        decoration: InputDecoration(
                          labelText: _recoveryStep == 2
                              ? 'Nova senha'
                              : 'Senha',
                        ),
                        autofillHints: [
                          widget.mode == AuthMode.login
                              ? AutofillHints.password
                              : AutofillHints.newPassword,
                        ],
                        validator: (v) => (v ?? '').length >= 12
                            ? null
                            : 'Use ao menos 12 caracteres.',
                      ),
                    ],
                    if (showCode) ...[
                      const SizedBox(height: 16),
                      TextFormField(
                        controller: _code,
                        enabled: !_busy,
                        decoration: const InputDecoration(
                          labelText: 'Código do e-mail',
                        ),
                        keyboardType: TextInputType.number,
                        autofillHints: const [AutofillHints.oneTimeCode],
                        validator: (v) =>
                            RegExp(r'^\d{6}$').hasMatch((v ?? '').trim())
                            ? null
                            : 'Informe o código de 6 dígitos.',
                      ),
                    ],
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
                      onPressed: _busy ? null : _submit,
                      child: _busy
                          ? const SizedBox(
                              width: 20,
                              height: 20,
                              child: CircularProgressIndicator(strokeWidth: 2),
                            )
                          : Text(
                              widget.mode == AuthMode.recover
                                  ? 'Continuar'
                                  : title,
                            ),
                    ),
                    const SizedBox(height: 8),
                    if (widget.mode == AuthMode.login) ...[
                      TextButton(
                        onPressed: _busy ? null : () => context.go('/register'),
                        child: const Text('Criar uma conta'),
                      ),
                      TextButton(
                        onPressed: _busy ? null : () => context.go('/recover'),
                        child: const Text('Esqueci minha senha'),
                      ),
                    ] else
                      TextButton(
                        onPressed: _busy ? null : () => context.go('/login'),
                        child: const Text('Voltar para entrar'),
                      ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
