part of 'main.dart';

enum _Destination {
  home('Início', Icons.home_outlined, Icons.home),
  records('Registros', Icons.receipt_long_outlined, Icons.receipt_long),
  actions('Ações', Icons.task_alt_outlined, Icons.task_alt),
  profile('Perfil', Icons.person_outline, Icons.person);

  const _Destination(this.label, this.icon, this.selectedIcon);
  final String label;
  final IconData icon;
  final IconData selectedIcon;
}

enum _RecordFilter {
  all('Todos'),
  calculated('Calculados'),
  pending('Pendentes');

  const _RecordFilter(this.label);
  final String label;
}

enum _ActionFilter {
  open('Abertas'),
  completed('Concluídas'),
  canceled('Canceladas');

  const _ActionFilter(this.label);
  final String label;
}

const _commuteModes = {
  'ONIBUS': 'Ônibus',
  'METRO': 'Metrô',
  'TREM': 'Trem',
  'CARRO': 'Carro',
  'MOTO': 'Moto',
  'BICICLETA': 'Bicicleta sem motor',
  'A_PE': 'A pé',
};

const _commuteFuels = {
  'GASOLINA': 'Gasolina',
  'ETANOL': 'Etanol',
  'DIESEL': 'Diesel',
  'BIODIESEL': 'Biodiesel',
  'GNV': 'GNV',
  'ELETRICO': 'Eletricidade',
  'HIDROGENIO': 'Hidrogênio',
};

const _months = [
  'Janeiro',
  'Fevereiro',
  'Março',
  'Abril',
  'Maio',
  'Junho',
  'Julho',
  'Agosto',
  'Setembro',
  'Outubro',
  'Novembro',
  'Dezembro',
];

String _twoDigits(int value) => value.toString().padLeft(2, '0');

String _isoDate(DateTime date) =>
    '${date.year.toString().padLeft(4, '0')}-${_twoDigits(date.month)}-${_twoDigits(date.day)}';

String _displayDate(Object? value) {
  final date = DateTime.tryParse('$value');
  return date == null
      ? '—'
      : '${_twoDigits(date.day)}/${_twoDigits(date.month)}/${date.year}';
}

String _emissions(Object? value) =>
    value == null ? '—' : '${value.toString().replaceAll('.', ',')} kg CO₂e';

String _statusLabel(Object? status) => switch (status) {
  'VALIDA' => 'Calculado',
  'PENDENTE' => 'Pendente',
  'SUBSTITUIDA' => 'Substituído',
  'PLANEJADA' => 'Planejada',
  'EM_ANDAMENTO' => 'Em andamento',
  'CONCLUIDA' => 'Concluída',
  'CANCELADA' => 'Cancelada',
  _ => 'Indefinido',
};

bool _isOpen(Map<String, dynamic> action) =>
    action['state'] == 'PLANEJADA' || action['state'] == 'EM_ANDAMENTO';

extension _Screens on _AuthenticationScreenState {
  ThemeData get _theme => Theme.of(context);
  ColorScheme get _colors => _theme.colorScheme;

  List<Map<String, dynamic>> get _commutes =>
      _activities.where((item) => item['category'] == 'DESLOCAMENTO').toList()
        ..sort(
          (first, second) => (second['periodEnd'] as String).compareTo(
            first['periodEnd'] as String,
          ),
        );

  void _navigate(_Destination destination) {
    _changeView(() {
      _destination = destination;
      _commuteOpen = false;
      _discardCommuteEdit();
      _selectedActionId = null;
      _error = null;
    });
  }

  void _openCommute() {
    final today = _isoDate(DateTime.now());
    _changeView(() {
      if (_periodStartController.text.isEmpty) {
        _periodStartController.text = today;
      }
      if (_periodEndController.text.isEmpty) _periodEndController.text = today;
      _error = null;
      _commuteOpen = true;
    });
  }

  void _editCommute(
    Map<String, dynamic> activity,
    Map<String, dynamic> inputs,
  ) {
    _changeView(() {
      _editingActivityId = activity['id'] as String;
      final mode = inputs['mode'];
      _mode = _commuteModes.containsKey(mode) ? mode as String : '';
      final fuel = inputs['fuel'];
      _fuel = _commuteFuels.containsKey(fuel) ? fuel as String : null;
      _periodStartController.text = activity['periodStart'] as String;
      _periodEndController.text = activity['periodEnd'] as String;
      _regionController.text = inputs['region'] as String? ?? '';
      _distanceController.text =
          inputs['roundTripDistanceKm']?.toString() ?? '';
      _daysController.text = inputs['commutingDays']?.toString() ?? '';
      _occupancyController.text = inputs['occupancy']?.toString() ?? '';
      _error = null;
      _commuteOpen = true;
    });
  }

  Future<void> _refresh(Future<void> Function() loader) async {
    final token = _accessToken;
    _changeView(() {
      _busy = true;
      _error = null;
    });
    try {
      await loader();
    } catch (error) {
      if (mounted && token == _accessToken) {
        _changeView(() => _error = _messageFrom(error));
      }
    } finally {
      if (mounted) _changeView(() => _busy = false);
    }
  }

  Widget _buildScreen() {
    final profile = _profile;
    if (profile == null) {
      return _registeringCompany
          ? _companyRegistrationScreen()
          : _loginScreen();
    }
    if (profile['role'] == 'GESTOR') {
      return _memberFormOpen
          ? _detailScreen(
              _editingMemberId == null ? 'Cadastrar membro' : 'Editar membro',
              [_memberRegistrationForm(profile)],
            )
          : _managerScreen(profile);
    }
    if (_commuteOpen) {
      return _detailScreen(
        _editingActivityId == null
            ? 'Registrar deslocamento'
            : 'Corrigir deslocamento',
        _commuteForm(),
      );
    }
    final selected = _actions
        .where((item) => item['id'] == _selectedActionId)
        .firstOrNull;
    if (selected != null) return _actionDetail(selected);

    final title = switch (_destination) {
      _Destination.home => null,
      _Destination.records => 'Meus registros',
      _Destination.actions => 'Minhas ações',
      _Destination.profile => 'Meu perfil',
    };
    final children = switch (_destination) {
      _Destination.home => _home(profile),
      _Destination.records => _records(),
      _Destination.actions => _assignedActions(),
      _Destination.profile => _profileContent(profile),
    };

    return Scaffold(
      appBar: title == null
          ? null
          : AppBar(
              title: Text(title),
              centerTitle: true,
              leading: IconButton(
                tooltip: 'Voltar',
                onPressed: () => _navigate(_Destination.home),
                icon: const BackButtonIcon(),
              ),
              actions: [
                if (_destination == _Destination.records)
                  IconButton(
                    tooltip: 'Atualizar registros',
                    onPressed: _busy ? null : () => _refresh(_loadActivities),
                    icon: const Icon(Icons.refresh),
                  ),
                if (_destination == _Destination.actions)
                  IconButton(
                    tooltip: 'Atualizar ações',
                    onPressed: _busy ? null : () => _refresh(_loadActions),
                    icon: const Icon(Icons.refresh),
                  ),
              ],
            ),
      body: SafeArea(
        bottom: false,
        child: _ScreenList(
          key: ValueKey(_destination),
          children: [
            if (_busy)
              const LinearProgressIndicator(semanticsLabel: 'Carregando'),
            if (_error != null) _errorMessage(),
            ...children,
          ],
        ),
      ),
      bottomNavigationBar: DecoratedBox(
        decoration: BoxDecoration(
          border: Border(top: BorderSide(color: _colors.outlineVariant)),
        ),
        child: NavigationBar(
          selectedIndex: _destination.index,
          onDestinationSelected: _busy
              ? null
              : (index) => _navigate(_Destination.values[index]),
          destinations: [
            for (final item in _Destination.values)
              NavigationDestination(
                icon: Icon(item.icon),
                selectedIcon: Icon(
                  item.selectedIcon,
                  color: _colors.onSecondaryContainer,
                ),
                label: item.label,
              ),
          ],
        ),
      ),
    );
  }

  Widget _loginScreen() => Scaffold(
    body: Stack(
      children: [
        SafeArea(
          child: _ScreenList(
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.end,
                children: [_accessibilityButton(), _themeButton()],
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 16, 16, 24),
                child: Center(
                  child: Image.asset(
                    widget.isDark
                        ? 'assets/branding/acorde-horizontal-inverso.png'
                        : 'assets/branding/acorde-horizontal-principal.png',
                    width: 200,
                    height: 52,
                    fit: BoxFit.contain,
                    semanticLabel: 'Acorde 2.0',
                  ),
                ),
              ),
              _Surface(
                padding: const EdgeInsets.all(22),
                child: Form(
                  key: _formKey,
                  child: AutofillGroup(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        _heading(
                          'Entre na sua conta',
                          _theme.textTheme.headlineSmall,
                        ),
                        const SizedBox(height: 8),
                        Text(
                          'Seus registros e ações, em sintonia.',
                          style: TextStyle(color: _colors.onSurfaceVariant),
                        ),
                        const SizedBox(height: 18),
                        TextFormField(
                          controller: _emailController,
                          enabled: !_busy,
                          keyboardType: TextInputType.emailAddress,
                          autofillHints: const [AutofillHints.username],
                          textInputAction: TextInputAction.next,
                          decoration: const InputDecoration(
                            labelText: 'E-mail',
                            hintText: 'seu.email@organizacao.com',
                          ),
                          validator: (value) =>
                              value == null || value.trim().isEmpty
                              ? 'Informe seu e-mail.'
                              : null,
                          onChanged: (_) {
                            if (_memberships.isNotEmpty) {
                              _changeView(() {
                                _memberships = [];
                                _selectedOrganizationId = null;
                                _error = null;
                              });
                            }
                          },
                        ),
                        const SizedBox(height: 16),
                        TextFormField(
                          controller: _passwordController,
                          enabled: !_busy,
                          obscureText: !_showPassword,
                          autofillHints: const [AutofillHints.password],
                          decoration: InputDecoration(
                            labelText: 'Senha',
                            suffixIcon: IconButton(
                              tooltip: _showPassword
                                  ? 'Ocultar senha'
                                  : 'Mostrar senha',
                              onPressed: _busy
                                  ? null
                                  : () => _changeView(
                                      () => _showPassword = !_showPassword,
                                    ),
                              icon: Icon(
                                _showPassword
                                    ? Icons.visibility_off_outlined
                                    : Icons.visibility_outlined,
                              ),
                            ),
                          ),
                          validator: (value) => value == null || value.isEmpty
                              ? 'Informe sua senha.'
                              : null,
                          onFieldSubmitted: (_) {
                            if (!_busy) _login();
                          },
                        ),
                        if (_memberships.isNotEmpty) ...[
                          const SizedBox(height: 16),
                          DropdownButtonFormField<String>(
                            initialValue: _selectedOrganizationId,
                            isExpanded: true,
                            decoration: const InputDecoration(
                              labelText: 'Organização',
                            ),
                            items: [
                              for (final membership in _memberships)
                                DropdownMenuItem(
                                  value: membership['organizationId'] as String,
                                  child: Text(
                                    membership['organizationName'] as String,
                                    overflow: TextOverflow.ellipsis,
                                  ),
                                ),
                            ],
                            onChanged: _busy
                                ? null
                                : (value) => _changeView(
                                    () => _selectedOrganizationId = value,
                                  ),
                            validator: (value) => value == null
                                ? 'Selecione uma organização.'
                                : null,
                          ),
                        ],
                        if (_error != null) ...[
                          const SizedBox(height: 12),
                          _errorMessage(),
                        ],
                        if (_registrationSuccess != null) ...[
                          const SizedBox(height: 12),
                          Semantics(
                            liveRegion: true,
                            child: Text(_registrationSuccess!),
                          ),
                        ],
                        const SizedBox(height: 18),
                        FilledButton(
                          onPressed: _busy ? null : _login,
                          child: Text(_busy ? 'Entrando…' : 'Entrar'),
                        ),
                        TextButton(
                          onPressed: _busy
                              ? null
                              : () => _changeView(() {
                                  _registeringCompany = true;
                                  _registrationSuccess = null;
                                  _error = null;
                                }),
                          child: const Text('Cadastrar empresa'),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 24),
              Text(
                'Energia, mobilidade e ações de redução.',
                textAlign: TextAlign.center,
                style: _theme.textTheme.bodySmall,
              ),
            ],
          ),
        ),
      ],
    ),
  );

  Widget _companyRegistrationScreen() => Scaffold(
    appBar: AppBar(
      title: const Text('Cadastrar empresa'),
      leading: BackButton(
        onPressed: _busy
            ? null
            : () => _changeView(() {
                _registeringCompany = false;
                _error = null;
              }),
      ),
    ),
    body: SafeArea(
      child: _ScreenList(
        children: [
          _Surface(
            child: Form(
              key: _registrationFormKey,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const Text('Crie a empresa e sua conta de gestor.'),
                  const SizedBox(height: 16),
                  TextFormField(
                    controller: _companyNameController,
                    enabled: !_busy,
                    maxLength: 160,
                    decoration: const InputDecoration(
                      labelText: 'Nome da empresa',
                    ),
                    validator: (value) => value!.trim().isEmpty
                        ? 'Informe o nome da empresa.'
                        : null,
                  ),
                  TextFormField(
                    controller: _managerNameController,
                    enabled: !_busy,
                    maxLength: 160,
                    decoration: const InputDecoration(
                      labelText: 'Nome do gestor',
                    ),
                    validator: (value) => value!.trim().isEmpty
                        ? 'Informe o nome do gestor.'
                        : null,
                  ),
                  TextFormField(
                    controller: _registrationEmailController,
                    enabled: !_busy,
                    maxLength: 255,
                    keyboardType: TextInputType.emailAddress,
                    decoration: const InputDecoration(
                      labelText: 'E-mail do gestor',
                    ),
                    validator: (value) =>
                        RegExp(r'^[^\s@]+@[^\s@]+$').hasMatch(value!.trim())
                        ? null
                        : 'Informe um e-mail válido.',
                  ),
                  TextFormField(
                    controller: _registrationPasswordController,
                    enabled: !_busy,
                    obscureText: true,
                    decoration: const InputDecoration(
                      labelText: 'Senha',
                      helperText:
                          'Use pelo menos 12 caracteres e até 72 bytes.',
                      helperMaxLines: 2,
                    ),
                    validator: (value) {
                      final password = value ?? '';
                      if (password.trim().isEmpty ||
                          password.length < 12 ||
                          utf8.encode(password).length > 72) {
                        return 'Confira o tamanho da senha.';
                      }
                      return null;
                    },
                  ),
                  TextFormField(
                    controller: _registrationConfirmController,
                    enabled: !_busy,
                    obscureText: true,
                    decoration: const InputDecoration(
                      labelText: 'Confirmar senha',
                    ),
                    validator: (value) =>
                        value != _registrationPasswordController.text
                        ? 'As senhas não coincidem.'
                        : null,
                  ),
                  if (_error != null) ...[
                    const SizedBox(height: 12),
                    _errorMessage(),
                  ],
                  const SizedBox(height: 18),
                  FilledButton(
                    onPressed: _busy ? null : _registerCompany,
                    child: Text(_busy ? 'Cadastrando…' : 'Cadastrar empresa'),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    ),
  );

  List<Widget> _home(Map<String, dynamic> profile) {
    final records = _commutes;
    final latest = records
        .where(
          (item) =>
              item['state'] == 'VALIDA' &&
              item['current'] == true &&
              item['emissionsKgCo2e'] != null,
        )
        .firstOrNull;
    final givenName = (profile['name'] as String)
        .trim()
        .split(RegExp(r'\s+'))
        .first;
    final openCount = _actions.where(_isOpen).length;

    return [
      Row(
        children: [
          Expanded(
            child: Align(
              alignment: Alignment.centerLeft,
              child: Image.asset(
                widget.isDark
                    ? 'assets/branding/acorde-horizontal-inverso.png'
                    : 'assets/branding/acorde-horizontal-principal.png',
                width: 180,
                height: 46,
                fit: BoxFit.contain,
                semanticLabel: 'Acorde 2.0',
              ),
            ),
          ),
          _accessibilityButton(),
          _themeButton(),
        ],
      ),
      const SizedBox(height: 24),
      _heading('Olá, $givenName!', _theme.textTheme.headlineMedium),
      Text(
        'Acompanhe seus registros e ações ambientais.',
        style: TextStyle(color: _colors.onSurfaceVariant),
      ),
      const SizedBox(height: 24),
      _Surface(
        prominent: true,
        padding: const EdgeInsets.all(24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                const ExcludeSemantics(
                  child: Icon(Icons.cloud_outlined, color: AcordeColors.menta),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: _heading(
                    'Emissões estimadas',
                    _theme.textTheme.titleMedium?.copyWith(
                      color: AcordeColors.branco,
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 20),
            Text(
              latest == null
                  ? 'Sem cálculo válido'
                  : _emissions(latest['emissionsKgCo2e']),
              style: _theme.textTheme.headlineMedium?.copyWith(
                color: AcordeColors.branco,
              ),
            ),
            const SizedBox(height: 8),
            Text(
              'Último deslocamento calculado',
              style: const TextStyle(color: AcordeColors.borda),
            ),
            const SizedBox(height: 4),
            Text(
              latest == null
                  ? 'Consulte o estado dos seus registros.'
                  : _period(latest),
              style: const TextStyle(color: AcordeColors.borda),
            ),
          ],
        ),
      ),
      const SizedBox(height: 24),
      _heading('O que você quer fazer?', _theme.textTheme.titleMedium),
      const SizedBox(height: 12),
      IntrinsicHeight(
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Expanded(
              child: _shortcut(
                Icons.directions_car_outlined,
                'Registrar deslocamento',
                _openCommute,
              ),
            ),
            const SizedBox(width: 16),
            Expanded(
              child: _shortcut(
                Icons.fact_check_outlined,
                'Minhas ações',
                () => _navigate(_Destination.actions),
              ),
            ),
          ],
        ),
      ),
      const SizedBox(height: 24),
      _Surface(
        onTap: _busy ? null : () => _navigate(_Destination.actions),
        semanticLabel: _busy
            ? 'Ações atribuídas a você, carregando'
            : 'Ações atribuídas a você, $openCount em aberto',
        child: Row(
          children: [
            const ExcludeSemantics(child: _IconTile(Icons.task_alt)),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _heading(
                    'Ações atribuídas a você',
                    _theme.textTheme.titleMedium,
                  ),
                  const SizedBox(height: 3),
                  Text(
                    _busy ? 'Carregando…' : '$openCount em aberto',
                    style: TextStyle(color: _colors.onSurfaceVariant),
                  ),
                ],
              ),
            ),
            const ExcludeSemantics(child: Icon(Icons.chevron_right)),
          ],
        ),
      ),
    ];
  }

  Widget _shortcut(IconData icon, String label, VoidCallback tap) => _Surface(
    onTap: _busy ? null : tap,
    semanticLabel: label,
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        ExcludeSemantics(child: _IconTile(icon)),
        const SizedBox(height: 16),
        _heading(label, _theme.textTheme.titleMedium),
      ],
    ),
  );

  Widget _detailScreen(String title, List<Widget> children, {Widget? footer}) =>
      PopScope(
        canPop: false,
        onPopInvokedWithResult: (didPop, _) {
          if (!didPop && !_busy) _closeDetail();
        },
        child: Scaffold(
          appBar: AppBar(
            title: Text(title),
            centerTitle: true,
            leading: IconButton(
              tooltip: 'Voltar',
              onPressed: _busy ? null : _closeDetail,
              icon: const BackButtonIcon(),
            ),
          ),
          body: SafeArea(
            bottom: footer == null,
            child: _ScreenList(
              children: [
                ...children,
                if (_error != null) ...[
                  const SizedBox(height: 12),
                  _errorMessage(),
                ],
              ],
            ),
          ),
          bottomNavigationBar: footer == null
              ? null
              : SafeArea(
                  top: false,
                  minimum: const EdgeInsets.fromLTRB(18, 8, 18, 16),
                  child: Center(
                    heightFactor: 1,
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 524),
                      child: SizedBox(width: double.infinity, child: footer),
                    ),
                  ),
                ),
        ),
      );

  void _closeDetail() => _changeView(() {
    if (_memberFormOpen) _discardMemberRegistration();
    _commuteOpen = false;
    _discardCommuteEdit();
    _selectedActionId = null;
    _error = null;
  });

  List<Widget> _commuteForm() => [
    const Text('Informe seu deslocamento casa–trabalho no período.'),
    const SizedBox(height: 16),
    Row(
      children: [
        Expanded(
          child: _commuteField(
            _periodStartController,
            'Data inicial',
            hint: 'AAAA-MM-DD',
            type: TextInputType.datetime,
          ),
        ),
        const SizedBox(width: 10),
        Expanded(
          child: _commuteField(
            _periodEndController,
            'Data final',
            hint: 'AAAA-MM-DD',
            type: TextInputType.datetime,
          ),
        ),
      ],
    ),
    const SizedBox(height: 16),
    DropdownButtonFormField<String>(
      initialValue: _mode.isEmpty ? null : _mode,
      isExpanded: true,
      decoration: const InputDecoration(
        labelText: 'Modalidade',
        prefixIcon: Icon(Icons.directions_car_outlined),
      ),
      items: [
        for (final mode in _commuteModes.entries)
          DropdownMenuItem(value: mode.key, child: Text(mode.value)),
      ],
      onChanged: _busy
          ? null
          : (value) {
              if (value != null) _changeView(() => _mode = value);
            },
    ),
    const SizedBox(height: 16),
    if (_usesFuel) ...[
      DropdownButtonFormField<String>(
        initialValue: _fuel ?? '',
        isExpanded: true,
        decoration: const InputDecoration(
          labelText: 'Combustível ou propulsão',
        ),
        items: [
          const DropdownMenuItem(value: '', child: Text('Não informado')),
          for (final fuel in _commuteFuels.entries)
            DropdownMenuItem(value: fuel.key, child: Text(fuel.value)),
        ],
        onChanged: _busy
            ? null
            : (value) => _changeView(() => _fuel = value == '' ? null : value),
      ),
      const SizedBox(height: 16),
    ],
    if (_usesOccupancy) ...[
      _commuteField(
        _occupancyController,
        'Ocupação com condutor',
        hint: 'Ex.: 2',
      ),
      const SizedBox(height: 16),
    ],
    _commuteField(
      _distanceController,
      'Distância de ida e volta (km)',
      hint: 'Ex.: 12,0',
    ),
    const SizedBox(height: 16),
    _commuteField(_daysController, 'Dias com deslocamento', hint: 'Ex.: 1'),
    const SizedBox(height: 16),
    _commuteField(
      _regionController,
      'Região',
      hint: 'Ex.: BR-SP',
      type: TextInputType.text,
    ),
    const SizedBox(height: 15),
    _Surface(
      tinted: true,
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(Icons.info_outline, size: 20, color: _colors.primary),
          const SizedBox(width: 9),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                _heading('Cálculo automático', _theme.textTheme.titleMedium),
                const SizedBox(height: 4),
                const Text(
                  'A estimativa usa um fator fictício por modalidade. Caminhada e bicicleta sem motor têm zero operacional direto. O ciclo de vida fica fora da estimativa.',
                ),
              ],
            ),
          ),
        ],
      ),
    ),
    const SizedBox(height: 16),
    FilledButton(
      onPressed: _busy ? null : _submitCommute,
      child: Text(
        _busy
            ? 'Enviando…'
            : _editingActivityId == null
            ? 'Registrar'
            : 'Salvar e recalcular',
      ),
    ),
  ];

  Widget _commuteField(
    TextEditingController controller,
    String label, {
    String? hint,
    TextInputType type = const TextInputType.numberWithOptions(decimal: true),
  }) => TextField(
    controller: controller,
    enabled: !_busy,
    keyboardType: type,
    textInputAction: TextInputAction.next,
    decoration: InputDecoration(labelText: label, hintText: hint),
  );

  List<Widget> _records() {
    final visible = _commutes.where(
      (item) => switch (_recordFilter) {
        _RecordFilter.all => true,
        _RecordFilter.calculated => item['state'] == 'VALIDA',
        _RecordFilter.pending => item['state'] == 'PENDENTE',
      },
    );
    final groups = <String, List<Map<String, dynamic>>>{};
    for (final item in visible) {
      final date = DateTime.tryParse(item['periodEnd'] as String);
      final label = date == null
          ? 'Sem período'
          : '${_months[date.month - 1]}/${date.year}';
      groups.putIfAbsent(label, () => []).add(item);
    }

    return [
      FilledButton.icon(
        onPressed: _busy ? null : _openCommute,
        icon: const Icon(Icons.add),
        label: const Text('Registrar deslocamento'),
      ),
      const SizedBox(height: 12),
      Wrap(
        spacing: 8,
        runSpacing: 4,
        children: [
          for (final filter in _RecordFilter.values)
            ChoiceChip(
              label: Text(filter.label),
              selected: filter == _recordFilter,
              showCheckmark: false,
              onSelected: (selected) {
                if (selected) _changeView(() => _recordFilter = filter);
              },
            ),
        ],
      ),
      const SizedBox(height: 12),
      if (groups.isEmpty && !_busy && _error == null)
        const _EmptyCard(
          Icons.receipt_long_outlined,
          'Nenhum registro disponível neste filtro.',
        ),
      for (final group in groups.entries) ...[
        _heading(group.key, _theme.textTheme.titleMedium),
        const SizedBox(height: 9),
        for (final item in group.value) ...[
          _recordCard(item),
          const SizedBox(height: 8),
        ],
        const SizedBox(height: 10),
      ],
    ];
  }

  Widget _recordCard(Map<String, dynamic> item) => _Surface(
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const _IconTile(Icons.directions_car_outlined),
        const SizedBox(width: 11),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              _heading(
                'Deslocamento casa–trabalho',
                _theme.textTheme.titleMedium,
              ),
              const SizedBox(height: 4),
              Text(
                _emissions(item['emissionsKgCo2e']),
                style: _theme.textTheme.titleLarge,
              ),
              const SizedBox(height: 4),
              Wrap(
                spacing: 10,
                runSpacing: 4,
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [Text(_period(item)), _StatusPill(item['state'])],
              ),
              if (item['justification'] case final String detail) ...[
                const SizedBox(height: 5),
                Text(detail, style: TextStyle(color: _colors.onSurfaceVariant)),
              ],
              if (item['canReprocess'] == true && item['state'] == 'PENDENTE')
                TextButton(
                  onPressed: _busy ? null : () => _reprocessActivity(item),
                  child: const Text('Recalcular estimativa'),
                ),
              if (item['canReprocess'] == true)
                if (item['inputs'] case final Map<String, dynamic> inputs)
                  TextButton(
                    onPressed: _busy ? null : () => _editCommute(item, inputs),
                    child: const Text('Editar dados'),
                  ),
              if (item['canReprocess'] == true)
                TextButton(
                  onPressed: _busy
                      ? null
                      : () async {
                          if (await _confirmDelete(
                                'Excluir este registro de emissão?',
                              ) &&
                              mounted) {
                            await _deleteItem(
                              'carbon/activities/${item['id']}',
                              () => _activities.removeWhere(
                                (entry) => entry['id'] == item['id'],
                              ),
                            );
                          }
                        },
                  child: const Text('Excluir registro'),
                ),
            ],
          ),
        ),
      ],
    ),
  );

  String _period(Map<String, dynamic> item) {
    final start = _displayDate(item['periodStart']);
    final end = _displayDate(item['periodEnd']);
    return start == end ? end : '$start a $end';
  }

  List<Widget> _assignedActions() {
    final visible = _actions.where(
      (item) => switch (_actionFilter) {
        _ActionFilter.open => _isOpen(item),
        _ActionFilter.completed => item['state'] == 'CONCLUIDA',
        _ActionFilter.canceled => item['state'] == 'CANCELADA',
      },
    );
    return [
      Wrap(
        spacing: 6,
        runSpacing: 4,
        children: [
          for (final filter in _ActionFilter.values)
            ChoiceChip(
              label: Text(
                filter == _ActionFilter.open
                    ? 'Abertas (${_actions.where(_isOpen).length})'
                    : filter.label,
              ),
              selected: filter == _actionFilter,
              showCheckmark: false,
              onSelected: (selected) {
                if (selected) _changeView(() => _actionFilter = filter);
              },
            ),
        ],
      ),
      const SizedBox(height: 12),
      if (visible.isEmpty && !_busy && _error == null)
        const _EmptyCard(
          Icons.fact_check_outlined,
          'Nenhuma ação atribuída neste filtro.',
        ),
      for (final item in visible) ...[
        _Surface(
          onTap: _busy
              ? null
              : () => _changeView(() {
                  _selectedActionId = item['id'] as String;
                  _error = null;
                }),
          semanticLabel:
              '${item['title']}, prazo ${_displayDate(item['dueDate'])}, ${_statusLabel(item['state'])}',
          child: Row(
            children: [
              const ExcludeSemantics(
                child: _IconTile(Icons.assignment_outlined),
              ),
              const SizedBox(width: 11),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    _heading(
                      item['title'] as String,
                      _theme.textTheme.titleMedium,
                    ),
                    const SizedBox(height: 6),
                    Text('Prazo: ${_displayDate(item['dueDate'])}'),
                    const SizedBox(height: 7),
                    _StatusPill(item['state']),
                  ],
                ),
              ),
              const ExcludeSemantics(child: Icon(Icons.chevron_right)),
            ],
          ),
        ),
        const SizedBox(height: 9),
      ],
    ];
  }

  Widget _actionDetail(Map<String, dynamic> action) {
    final state = action['state'];
    final next = switch (state) {
      'PLANEJADA' => 'EM_ANDAMENTO',
      'EM_ANDAMENTO' => 'CONCLUIDA',
      _ => null,
    };
    final steps = ['PLANEJADA', 'EM_ANDAMENTO', 'CONCLUIDA'];
    final currentStep = steps.indexOf(state);

    return _detailScreen(
      'Detalhe da ação',
      [
        Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const _IconTile(Icons.task_alt),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _heading(
                    action['title'] as String,
                    _theme.textTheme.headlineSmall,
                  ),
                  const SizedBox(height: 8),
                  _StatusPill(state),
                ],
              ),
            ),
          ],
        ),
        if (action['description'] case final String description
            when description.isNotEmpty) ...[
          const SizedBox(height: 18),
          Text(description),
        ],
        const SizedBox(height: 22),
        _heading('Prazo', _theme.textTheme.titleMedium),
        const SizedBox(height: 7),
        Row(
          children: [
            const Icon(Icons.calendar_today_outlined, size: 19),
            const SizedBox(width: 8),
            Text(_displayDate(action['dueDate'])),
          ],
        ),
        const SizedBox(height: 22),
        _Surface(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              _heading('Andamento da ação', _theme.textTheme.titleMedium),
              const SizedBox(height: 8),
              if (currentStep < 0)
                Text(_statusLabel(state))
              else
                for (final (index, step) in steps.indexed)
                  Padding(
                    padding: const EdgeInsets.symmetric(vertical: 5),
                    child: Semantics(
                      label: index < currentStep
                          ? '${_statusLabel(step)}, etapa concluída'
                          : index == currentStep
                          ? '${_statusLabel(step)}, etapa atual'
                          : '${_statusLabel(step)}, etapa pendente',
                      child: ExcludeSemantics(
                        child: Row(
                          children: [
                            Icon(
                              index < currentStep
                                  ? Icons.check_circle_outline
                                  : index == currentStep
                                  ? Icons.radio_button_checked
                                  : Icons.radio_button_unchecked,
                              size: 19,
                              color: index <= currentStep
                                  ? _colors.primary
                                  : _colors.onSurfaceVariant,
                            ),
                            const SizedBox(width: 8),
                            Expanded(
                              child: Text(
                                index == currentStep
                                    ? '${_statusLabel(step)} · atual'
                                    : _statusLabel(step),
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
            ],
          ),
        ),
      ],
      footer: next == null
          ? null
          : FilledButton(
              onPressed: _busy ? null : () => _updateAction(action, next),
              child: Text(
                _busy
                    ? 'Atualizando…'
                    : next == 'EM_ANDAMENTO'
                    ? 'Iniciar ação'
                    : 'Concluir ação',
              ),
            ),
    );
  }

  Widget _managerScreen(Map<String, dynamic> profile) => Scaffold(
    appBar: AppBar(
      title: const Text('Meu perfil'),
      actions: [_accessibilityButton(), _themeButton()],
    ),
    body: SafeArea(
      child: _ScreenList(
        children: [
          if (_error != null) _errorMessage(),
          ..._profileContent(profile),
          const SizedBox(height: 16),
          _heading('Membros da organização', _theme.textTheme.titleMedium),
          const SizedBox(height: 8),
          FilledButton.icon(
            onPressed: _busy
                ? null
                : () => _changeView(() {
                    _memberFormOpen = true;
                    _error = null;
                  }),
            icon: const Icon(Icons.person_add_alt_1_outlined),
            label: const Text('Cadastrar membro'),
          ),
          for (final member in _members)
            ListTile(
              title: Text(member['name'] as String),
              subtitle: Text(
                '${member['email']} · ${member['role'] == 'GESTOR' ? 'Gestor' : 'Colaborador'}',
              ),
              trailing: PopupMenuButton<String>(
                tooltip: 'Opções para ${member['name']}',
                enabled: !_busy,
                onSelected: (value) async {
                  if (value == 'edit') {
                    _changeView(() {
                      _editingMemberId = member['id'] as String;
                      _memberNameController.text = member['name'] as String;
                      _memberEmailController.text = member['email'] as String;
                      _newMemberRole = member['role'] as String;
                      _memberFormOpen = true;
                      _error = null;
                    });
                  } else if (await _confirmDelete(
                        'Excluir ${member['name']} da organização?',
                      ) &&
                      mounted) {
                    await _deleteItem(
                      'organizations/${profile['organizationId']}/members/${member['id']}',
                      () => _members.removeWhere(
                        (entry) => entry['id'] == member['id'],
                      ),
                    );
                  }
                },
                itemBuilder: (_) => const [
                  PopupMenuItem(value: 'edit', child: Text('Editar')),
                  PopupMenuItem(value: 'delete', child: Text('Excluir')),
                ],
              ),
            ),
          OutlinedButton(
            onPressed: _busy ? null : () => _refresh(_loadMembers),
            child: const Text('Atualizar membros'),
          ),
        ],
      ),
    ),
  );

  Widget _memberRegistrationForm(Map<String, dynamic> profile) => _Surface(
    child: Form(
      key: _memberFormKey,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text('Organização: ${profile['organizationName']}'),
          const SizedBox(height: 16),
          TextFormField(
            controller: _memberNameController,
            enabled: !_busy,
            maxLength: 160,
            textInputAction: TextInputAction.next,
            decoration: const InputDecoration(labelText: 'Nome'),
            validator: (value) =>
                value!.trim().isEmpty ? 'Informe o nome.' : null,
          ),
          const SizedBox(height: 12),
          TextFormField(
            controller: _memberEmailController,
            enabled: !_busy,
            maxLength: 255,
            keyboardType: TextInputType.emailAddress,
            textInputAction: TextInputAction.next,
            decoration: const InputDecoration(labelText: 'E-mail'),
            validator: (value) =>
                RegExp(r'^[^\s@]+@[^\s@]+$').hasMatch(value!.trim())
                ? null
                : 'Informe um e-mail válido.',
          ),
          const SizedBox(height: 12),
          DropdownButtonFormField<String>(
            initialValue: _newMemberRole,
            decoration: const InputDecoration(
              labelText: 'Perfil',
              helperText: 'Gestores podem administrar a equipe.',
            ),
            items: const [
              DropdownMenuItem(
                value: 'COLABORADOR',
                child: Text('Colaborador'),
              ),
              DropdownMenuItem(value: 'GESTOR', child: Text('Gestor')),
            ],
            onChanged: _busy
                ? null
                : (value) => _changeView(() => _newMemberRole = value!),
          ),
          const SizedBox(height: 16),
          if (_editingMemberId == null)
            TextFormField(
              controller: _memberPasswordController,
              enabled: !_busy,
              obscureText: !_showMemberPassword,
              autocorrect: false,
              enableSuggestions: false,
              decoration: InputDecoration(
                labelText: 'Senha inicial',
                helperText: 'Compartilhe a senha por um canal privado.',
                helperMaxLines: 2,
                suffixIcon: IconButton(
                  tooltip: _showMemberPassword
                      ? 'Ocultar senha inicial'
                      : 'Mostrar senha inicial',
                  onPressed: _busy
                      ? null
                      : () => _changeView(
                          () => _showMemberPassword = !_showMemberPassword,
                        ),
                  icon: Icon(
                    _showMemberPassword
                        ? Icons.visibility_off_outlined
                        : Icons.visibility_outlined,
                  ),
                ),
              ),
              validator: (value) {
                final password = value ?? '';
                if (password.trim().isEmpty || password.length < 12) {
                  return 'Use pelo menos 12 caracteres.';
                }
                if (utf8.encode(password).length > 72) {
                  return 'Use até 72 bytes.';
                }
                return null;
              },
            ),
          const SizedBox(height: 18),
          FilledButton(
            onPressed: _busy ? null : _registerMember,
            child: Text(
              _busy
                  ? 'Salvando…'
                  : _editingMemberId == null
                  ? 'Cadastrar membro'
                  : 'Salvar alterações',
            ),
          ),
        ],
      ),
    ),
  );

  Future<bool> _confirmDelete(String message) async =>
      await showDialog<bool>(
        context: context,
        builder: (context) => AlertDialog(
          title: const Text('Confirmar exclusão'),
          content: Text(message),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(context, false),
              child: const Text('Cancelar'),
            ),
            TextButton(
              onPressed: () => Navigator.pop(context, true),
              child: const Text('Excluir'),
            ),
          ],
        ),
      ) ??
      false;

  List<Widget> _profileContent(Map<String, dynamic> profile) => [
    _Surface(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const _IconTile(Icons.person_outline),
          const SizedBox(height: 10),
          _heading(profile['name'] as String, _theme.textTheme.titleLarge),
          Text(profile['email'] as String),
          const Divider(height: 24),
          _heading(
            profile['organizationName'] as String,
            _theme.textTheme.titleMedium,
          ),
          Text(profile['role'] == 'GESTOR' ? 'Gestor' : 'Colaborador'),
        ],
      ),
    ),
    const SizedBox(height: 12),
    OutlinedButton.icon(
      onPressed: () => showAcordeAccessibilityDialog(
        context,
        widget.a11y,
        widget.onUpdateA11y,
      ),
      icon: const Icon(Icons.accessibility_new),
      label: Text(
        widget.a11y.activeCount > 0
            ? 'Acessibilidade (${widget.a11y.activeCount} ativos)'
            : 'Acessibilidade',
      ),
    ),
    const SizedBox(height: 8),
    OutlinedButton.icon(
      onPressed: widget.onToggleTheme,
      icon: Icon(
        widget.isDark ? Icons.light_mode_outlined : Icons.dark_mode_outlined,
      ),
      label: Text(widget.isDark ? 'Ativar tema claro' : 'Ativar tema escuro'),
    ),
    const SizedBox(height: 8),
    FilledButton(onPressed: _busy ? null : _logout, child: const Text('Sair')),
  ];

  Widget _accessibilityButton() => IconButton(
    tooltip: 'Acessibilidade',
    onPressed: () => showAcordeAccessibilityDialog(
      context,
      widget.a11y,
      widget.onUpdateA11y,
    ),
    icon: Badge(
      isLabelVisible: widget.a11y.activeCount > 0,
      label: Text('${widget.a11y.activeCount}'),
      child: const Icon(Icons.accessibility_new),
    ),
  );

  Widget _themeButton() => IconButton(
    tooltip: widget.isDark ? 'Ativar tema claro' : 'Ativar tema escuro',
    onPressed: widget.onToggleTheme,
    icon: Icon(
      widget.isDark ? Icons.light_mode_outlined : Icons.dark_mode_outlined,
    ),
  );

  Widget _errorMessage() => Semantics(
    liveRegion: true,
    child: DecoratedBox(
      decoration: BoxDecoration(
        color: _colors.errorContainer,
        borderRadius: BorderRadius.circular(10),
      ),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Text(_error!, style: TextStyle(color: _colors.onErrorContainer)),
      ),
    ),
  );
}

Widget _heading(String label, TextStyle? style) =>
    Semantics(header: true, child: Text(label, style: style));

class _ScreenList extends StatelessWidget {
  const _ScreenList({required this.children, super.key});
  final List<Widget> children;

  @override
  Widget build(BuildContext context) => Center(
    child: ConstrainedBox(
      constraints: const BoxConstraints(maxWidth: 560),
      child: ListView(
        padding: const EdgeInsets.fromLTRB(20, 16, 20, 32),
        children: children,
      ),
    ),
  );
}

class _Surface extends StatelessWidget {
  const _Surface({
    required this.child,
    this.onTap,
    this.semanticLabel,
    this.tinted = false,
    this.prominent = false,
    this.padding = const EdgeInsets.all(16),
  });
  final Widget child;
  final VoidCallback? onTap;
  final String? semanticLabel;
  final bool tinted;
  final bool prominent;
  final EdgeInsets padding;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final card = Card(
      color: prominent
          ? AcordeColors.verdeProfundo
          : tinted
          ? theme.colorScheme.secondaryContainer
          : null,
      shape: prominent
          ? RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
              side: BorderSide(color: theme.colorScheme.outlineVariant),
            )
          : null,
      clipBehavior: Clip.antiAlias,
      child: onTap == null
          ? Padding(padding: padding, child: child)
          : InkWell(
              onTap: onTap,
              child: Padding(padding: padding, child: child),
            ),
    );
    if (onTap == null) return card;
    return Semantics(
      button: true,
      enabled: true,
      label: semanticLabel,
      excludeSemantics: semanticLabel != null,
      child: card,
    );
  }
}

class _IconTile extends StatelessWidget {
  const _IconTile(this.icon);
  final IconData icon;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    return DecoratedBox(
      decoration: BoxDecoration(
        color: colors.secondaryContainer,
        borderRadius: BorderRadius.circular(10),
      ),
      child: SizedBox.square(
        dimension: 44,
        child: Icon(icon, size: 22, color: colors.onSecondaryContainer),
      ),
    );
  }
}

class _EmptyCard extends StatelessWidget {
  const _EmptyCard(this.icon, this.text);
  final IconData icon;
  final String text;

  @override
  Widget build(BuildContext context) => _Surface(
    padding: const EdgeInsets.all(22),
    child: Column(
      children: [
        _IconTile(icon),
        const SizedBox(height: 9),
        Text(text, textAlign: TextAlign.center),
      ],
    ),
  );
}

class _StatusPill extends StatelessWidget {
  const _StatusPill(this.status);
  final Object? status;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final (background, foreground) = switch (status) {
      'PENDENTE' => (AcordeColors.alertaFundo, AcordeColors.alertaTexto),
      'VALIDA' ||
      'EM_ANDAMENTO' ||
      'CONCLUIDA' => (AcordeColors.sucessoFundo, AcordeColors.sucessoTexto),
      _ => (colors.surfaceContainerHighest, colors.onSurface),
    };
    return DecoratedBox(
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(20),
      ),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
        child: Text(
          _statusLabel(status),
          style: TextStyle(
            fontSize: 12,
            color: foreground,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
    );
  }
}
