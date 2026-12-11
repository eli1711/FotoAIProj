import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import 'workspace_api.dart';
import 'workspace_shell.dart';

class ProjectsPage extends ConsumerStatefulWidget {
  const ProjectsPage({super.key});
  @override
  ConsumerState<ProjectsPage> createState() => _ProjectsPageState();
}

class _ProjectsPageState extends ConsumerState<ProjectsPage> {
  final List<Map<String, dynamic>> _items = [];
  String _status = 'ACTIVE';
  String? _next, _error;
  bool _loading = true;
  @override
  void initState() {
    super.initState();
    Future.microtask(() => _load(reset: true));
  }

  Future<void> _load({bool reset = false}) async {
    if (!mounted) return;
    setState(() {
      _loading = true;
      _error = null;
      if (reset) {
        _items.clear();
        _next = null;
      }
    });
    try {
      final page = await ref
          .read(workspaceApiProvider)
          .projects(status: _status, cursor: reset ? null : _next);
      if (mounted) {
        setState(() {
          _items.addAll((page['items'] as List).cast<Map<String, dynamic>>());
          _next = page['nextCursor'] as String?;
        });
      }
    } catch (e) {
      if (mounted) setState(() => _error = workspaceError(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _edit([Map<String, dynamic>? project]) async {
    final draft = await showDialog<Map<String, dynamic>>(
      context: context,
      builder: (c) => ProjectDialog(project: project),
    );
    if (draft == null) return;
    await _perform(() async {
      final api = ref.read(workspaceApiProvider);
      if (project == null) {
        await api.create(draft);
      } else {
        await api.update(project, draft);
      }
    });
  }

  Future<void> _perform(Future<void> Function() action) async {
    try {
      await action();
      ref.invalidate(dashboardProvider);
      ref.invalidate(notificationsProvider);
      await _load(reset: true);
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(SnackBar(content: Text(workspaceError(e))));
      }
    }
  }

  Future<void> _action(String action, Map<String, dynamic> project) async {
    final api = ref.read(workspaceApiProvider);
    switch (action) {
      case 'edit':
        await _edit(project);
      case 'archive':
        await _perform(() async {
          await api.archive(project, project['status'] == 'ACTIVE');
        });
      case 'duplicate':
        await _perform(() async {
          await api.duplicate(project);
        });
      case 'delete':
        final confirmed = await showDialog<bool>(
          context: context,
          builder: (c) => AlertDialog(
            title: const Text('Excluir projeto?'),
            content: const Text(
              'O projeto será ocultado. As fotografias originais serão preservadas.',
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(c, false),
                child: const Text('Cancelar'),
              ),
              FilledButton(
                onPressed: () => Navigator.pop(c, true),
                child: const Text('Excluir'),
              ),
            ],
          ),
        );
        if (confirmed == true) await _perform(() => api.delete(project));
    }
  }

  @override
  Widget build(BuildContext context) => WorkspaceShell(
    title: 'Projetos',
    selected: 1,
    actions: [
      IconButton(
        tooltip: 'Atualizar projetos',
        onPressed: _loading ? null : () => _load(reset: true),
        icon: const Icon(Icons.refresh),
      ),
      IconButton(
        tooltip: 'Novo projeto',
        onPressed: () => _edit(),
        icon: const Icon(Icons.add),
      ),
    ],
    body: Column(
      children: [
        Padding(
          padding: const EdgeInsets.all(16),
          child: Row(
            children: [
              Expanded(
                child: DropdownButtonFormField<String>(
                  initialValue: _status,
                  decoration: const InputDecoration(labelText: 'Mostrar'),
                  items: const [
                    DropdownMenuItem(value: 'ACTIVE', child: Text('Ativos')),
                    DropdownMenuItem(
                      value: 'ARCHIVED',
                      child: Text('Arquivados'),
                    ),
                    DropdownMenuItem(value: 'ALL', child: Text('Todos')),
                  ],
                  onChanged: _loading
                      ? null
                      : (value) {
                          _status = value!;
                          _load(reset: true);
                        },
                ),
              ),
              const SizedBox(width: 16),
              FilledButton.icon(
                onPressed: () => _edit(),
                icon: const Icon(Icons.add),
                label: const Text('Novo projeto'),
              ),
            ],
          ),
        ),
        if (_loading) const LinearProgressIndicator(),
        if (_error != null)
          Padding(padding: const EdgeInsets.all(16), child: Text(_error!)),
        Expanded(
          child: _items.isEmpty && !_loading
              ? const Center(child: Text('Nenhum projeto neste filtro.'))
              : ListView.builder(
                  padding: const EdgeInsets.symmetric(horizontal: 16),
                  itemCount: _items.length + (_next != null ? 1 : 0),
                  itemBuilder: (context, index) {
                    if (index == _items.length) {
                      return TextButton(
                        onPressed: _loading ? null : () => _load(),
                        child: const Text('Carregar mais projetos'),
                      );
                    }
                    final p = _items[index];
                    return Card(
                      child: ListTile(
                        leading: Icon(
                          p['status'] == 'ACTIVE'
                              ? Icons.folder_outlined
                              : Icons.inventory_2_outlined,
                        ),
                        title: Text(p['name'] as String),
                        subtitle: Text(
                          '${p['category']}${p['eventDate'] == null ? '' : ' · ${p['eventDate']}'}',
                        ),
                        onTap: () => _edit(p),
                        trailing: PopupMenuButton<String>(
                          tooltip: 'Ações do projeto',
                          onSelected: (a) => _action(a, p),
                          itemBuilder: (c) => [
                            const PopupMenuItem(
                              value: 'edit',
                              child: Text('Editar'),
                            ),
                            PopupMenuItem(
                              value: 'archive',
                              child: Text(
                                p['status'] == 'ACTIVE'
                                    ? 'Arquivar'
                                    : 'Reativar',
                              ),
                            ),
                            const PopupMenuItem(
                              value: 'duplicate',
                              child: Text('Duplicar'),
                            ),
                            const PopupMenuItem(
                              value: 'delete',
                              child: Text('Excluir'),
                            ),
                          ],
                        ),
                      ),
                    );
                  },
                ),
        ),
      ],
    ),
  );
}

class ProjectDialog extends StatefulWidget {
  const ProjectDialog({this.project, super.key});
  final Map<String, dynamic>? project;
  @override
  State<ProjectDialog> createState() => _ProjectDialogState();
}

class _ProjectDialogState extends State<ProjectDialog> {
  final _form = GlobalKey<FormState>();
  late final TextEditingController _name,
      _description,
      _category,
      _width,
      _height;
  late String _format;
  late int _quality;
  late bool _removeGps;
  DateTime? _date;
  @override
  void initState() {
    super.initState();
    final p = widget.project;
    final options = p?['exportSettings'] as Map<String, dynamic>?;
    _name = TextEditingController(text: p?['name'] as String? ?? '');
    _description = TextEditingController(
      text: p?['description'] as String? ?? '',
    );
    _category = TextEditingController(
      text: p?['category'] as String? ?? 'Corridas',
    );
    _width = TextEditingController(
      text: options?['maxWidth']?.toString() ?? '',
    );
    _height = TextEditingController(
      text: options?['maxHeight']?.toString() ?? '',
    );
    _format = options?['format'] as String? ?? 'JPEG';
    _quality = options?['quality'] as int? ?? 90;
    _removeGps = options?['removeGps'] as bool? ?? true;
    _date = DateTime.tryParse(p?['eventDate']?.toString() ?? '');
  }

  @override
  void dispose() {
    for (final c in [_name, _description, _category, _width, _height]) {
      c.dispose();
    }
    super.dispose();
  }

  void _save() {
    if (!_form.currentState!.validate()) return;
    Navigator.pop(context, {
      'name': _name.text.trim(),
      'description': _description.text.trim(),
      'category': _category.text.trim(),
      'eventDate': _date?.toIso8601String().split('T').first,
      'sourceRef': widget.project?['sourceRef'],
      'exportSettings': {
        'format': _format,
        'quality': _quality,
        'maxWidth': int.tryParse(_width.text),
        'maxHeight': int.tryParse(_height.text),
        'removeGps': _removeGps,
      },
    });
  }

  @override
  Widget build(BuildContext context) => AlertDialog(
    title: Text(widget.project == null ? 'Novo projeto' : 'Editar projeto'),
    content: SizedBox(
      width: 500,
      child: SingleChildScrollView(
        child: Form(
          key: _form,
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              TextFormField(
                controller: _name,
                decoration: const InputDecoration(labelText: 'Nome do projeto'),
                maxLength: 160,
                validator: (v) =>
                    (v ?? '').trim().isEmpty ? 'Informe um nome.' : null,
              ),
              TextFormField(
                controller: _description,
                decoration: const InputDecoration(labelText: 'Descrição'),
                maxLines: 2,
                maxLength: 4000,
              ),
              TextFormField(
                controller: _category,
                decoration: const InputDecoration(
                  labelText: 'Categoria',
                  helperText:
                      'Corridas, eventos, retratos ou uma categoria própria',
                ),
                maxLength: 80,
                validator: (v) =>
                    (v ?? '').trim().isEmpty ? 'Informe uma categoria.' : null,
              ),
              ListTile(
                contentPadding: EdgeInsets.zero,
                title: const Text('Data do evento'),
                subtitle: Text(
                  _date == null
                      ? 'Não definida'
                      : _date!.toIso8601String().split('T').first,
                ),
                trailing: IconButton(
                  tooltip: 'Escolher data',
                  icon: const Icon(Icons.calendar_month),
                  onPressed: () async {
                    final date = await showDatePicker(
                      context: context,
                      initialDate: _date ?? DateTime.now(),
                      firstDate: DateTime(1900),
                      lastDate: DateTime(2200),
                    );
                    if (date != null && mounted) setState(() => _date = date);
                  },
                ),
              ),
              const Divider(),
              const Align(
                alignment: Alignment.centerLeft,
                child: Text('Preferências de entrega'),
              ),
              DropdownButtonFormField<String>(
                initialValue: _format,
                decoration: const InputDecoration(labelText: 'Formato'),
                items: const [
                  DropdownMenuItem(value: 'JPEG', child: Text('JPEG')),
                  DropdownMenuItem(value: 'PNG', child: Text('PNG')),
                  DropdownMenuItem(value: 'TIFF', child: Text('TIFF')),
                ],
                onChanged: (v) => setState(() => _format = v!),
              ),
              Row(
                children: [
                  const Text('Qualidade'),
                  Expanded(
                    child: Slider(
                      value: _quality.toDouble(),
                      min: 1,
                      max: 100,
                      divisions: 99,
                      label: '$_quality',
                      onChanged: (v) => setState(() => _quality = v.round()),
                    ),
                  ),
                  Text('$_quality'),
                ],
              ),
              Row(
                children: [
                  Expanded(
                    child: TextFormField(
                      controller: _width,
                      decoration: const InputDecoration(
                        labelText: 'Largura máxima',
                      ),
                      keyboardType: TextInputType.number,
                      validator: _dimension,
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: TextFormField(
                      controller: _height,
                      decoration: const InputDecoration(
                        labelText: 'Altura máxima',
                      ),
                      keyboardType: TextInputType.number,
                      validator: _dimension,
                    ),
                  ),
                ],
              ),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: const Text('Remover GPS na entrega'),
                value: _removeGps,
                onChanged: (v) => setState(() => _removeGps = v),
              ),
            ],
          ),
        ),
      ),
    ),
    actions: [
      TextButton(
        onPressed: () => Navigator.pop(context),
        child: const Text('Cancelar'),
      ),
      FilledButton(onPressed: _save, child: const Text('Salvar projeto')),
    ],
  );
  String? _dimension(String? value) {
    if (value == null || value.isEmpty) return null;
    final number = int.tryParse(value);
    return number == null || number < 1 || number > 100000
        ? 'Use 1 a 100.000.'
        : null;
  }
}
