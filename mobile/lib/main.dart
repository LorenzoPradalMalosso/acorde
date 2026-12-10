import 'dart:async';
import 'dart:convert';
import 'dart:math';

import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;

import 'accessibility.dart';
import 'theme/acorde_colors.dart';
import 'theme/acorde_theme.dart';

part 'screens.dart';

void main() => runApp(const AcordeApp());

class AcordeApp extends StatefulWidget {
  const AcordeApp({super.key});

  @override
  State<AcordeApp> createState() => _AcordeAppState();
}

class _AcordeAppState extends State<AcordeApp> {
  bool _darkMode = false;
  AcordeAccessibilityPrefs _a11y = const AcordeAccessibilityPrefs();

  @override
  Widget build(BuildContext context) => MaterialApp(
    debugShowCheckedModeBanner: false,
    title: 'Acorde 2.0',
    theme: acordeTheme(
      Brightness.light,
      highContrast: _a11y.highContrast,
      readingSpacing: _a11y.readingSpacing,
    ),
    darkTheme: acordeTheme(
      Brightness.dark,
      highContrast: _a11y.highContrast,
      readingSpacing: _a11y.readingSpacing,
    ),
    themeMode: _darkMode ? ThemeMode.dark : ThemeMode.light,
    builder: (context, child) {
      final media = MediaQuery.of(context);
      final scaled = media.textScaler.scale(1.0) * _a11y.fontScale;
      return MediaQuery(
        data: media.copyWith(
          textScaler: TextScaler.linear(scaled),
          disableAnimations: media.disableAnimations || _a11y.reduceMotion,
          highContrast: media.highContrast || _a11y.highContrast,
        ),
        child: child!,
      );
    },
    home: AuthenticationScreen(
      isDark: _darkMode,
      onToggleTheme: () => setState(() => _darkMode = !_darkMode),
      a11y: _a11y,
      onUpdateA11y: (next) => setState(() => _a11y = next),
    ),
  );
}

class AuthenticationScreen extends StatefulWidget {
  const AuthenticationScreen({
    required this.isDark,
    required this.onToggleTheme,
    required this.a11y,
    required this.onUpdateA11y,
    super.key,
  });

  final bool isDark;
  final VoidCallback onToggleTheme;
  final AcordeAccessibilityPrefs a11y;
  final ValueChanged<AcordeAccessibilityPrefs> onUpdateA11y;

  @override
  State<AuthenticationScreen> createState() => _AuthenticationScreenState();
}

class _AuthenticationScreenState extends State<AuthenticationScreen> {
  final _formKey = GlobalKey<FormState>();
  final _registrationFormKey = GlobalKey<FormState>();
  final _companyNameController = TextEditingController();
  final _managerNameController = TextEditingController();
  final _registrationEmailController = TextEditingController();
  final _registrationPasswordController = TextEditingController();
  final _registrationConfirmController = TextEditingController();
  final _memberFormKey = GlobalKey<FormState>();
  final _emailController = TextEditingController();
  final _passwordController = TextEditingController();
  final _memberNameController = TextEditingController();
  final _memberEmailController = TextEditingController();
  final _memberPasswordController = TextEditingController();
  final _regionController = TextEditingController(text: 'BR-SP');
  final _distanceController = TextEditingController();
  final _daysController = TextEditingController();
  final _occupancyController = TextEditingController();
  final _periodStartController = TextEditingController();
  final _periodEndController = TextEditingController();
  late final String _baseUrl;
  String? _accessToken;
  String? _expiresAt;
  Map<String, dynamic>? _profile;
  List<Map<String, dynamic>> _memberships = [];
  List<Map<String, dynamic>> _members = [];
  List<Map<String, dynamic>> _activities = [];
  List<Map<String, dynamic>> _actions = [];
  String _mode = 'ONIBUS';
  String? _fuel;
  String? _editingActivityId;
  String? _pendingIdempotencyKey;
  String? _selectedOrganizationId;
  String? _error;
  bool _busy = false;
  bool _showPassword = false;
  bool _registeringCompany = false;
  String? _registrationSuccess;
  bool _memberFormOpen = false;
  String? _editingMemberId;
  bool _showMemberPassword = false;
  String _newMemberRole = 'COLABORADOR';
  _Destination _destination = _Destination.home;
  _RecordFilter _recordFilter = _RecordFilter.all;
  _ActionFilter _actionFilter = _ActionFilter.open;
  bool _commuteOpen = false;
  String? _selectedActionId;
  Timer? _expirationTimer;
  String? _pendingFingerprint;

  @override
  void initState() {
    super.initState();
    const configured = String.fromEnvironment('ACORDE_API_URL');
    const defaultUrl = 'https://acorde-api.onrender.com';
    _baseUrl = (configured.isEmpty ? defaultUrl : configured).replaceFirst(
      RegExp(r'/$'),
      '',
    );
  }

  @override
  void dispose() {
    _expirationTimer?.cancel();
    _emailController.dispose();
    _passwordController.dispose();
    _companyNameController.dispose();
    _managerNameController.dispose();
    _registrationEmailController.dispose();
    _registrationPasswordController.dispose();
    _registrationConfirmController.dispose();
    _memberNameController.dispose();
    _memberEmailController.dispose();
    _memberPasswordController.dispose();
    _regionController.dispose();
    _distanceController.dispose();
    _daysController.dispose();
    _occupancyController.dispose();
    _periodStartController.dispose();
    _periodEndController.dispose();
    super.dispose();
  }

  Future<void> _login() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    final body = <String, dynamic>{
      'email': _emailController.text.trim(),
      'password': _passwordController.text,
      if (_selectedOrganizationId != null)
        'organizationId': _selectedOrganizationId,
    };
    try {
      final response = await http.post(
        Uri.parse('$_baseUrl/api/auth/login'),
        headers: {'Content-Type': 'application/json'},
        body: jsonEncode(body),
      );
      if (!mounted) return;
      final result = jsonDecode(response.body) as Map<String, dynamic>;
      if (response.statusCode == 409 &&
          result['code'] == 'organization_selection_required') {
        setState(() {
          _memberships = (result['memberships'] as List<dynamic>)
              .cast<Map<String, dynamic>>();
          _error = 'Selecione a organização para continuar.';
        });
        return;
      }
      if (response.statusCode != 200) {
        throw Exception(result['message'] ?? 'Não foi possível entrar.');
      }
      setState(() {
        _accessToken = result['accessToken'] as String;
        _expiresAt = result['expiresAt'] as String;
        _profile = result['profile'] as Map<String, dynamic>;
        _memberships = [];
        _selectedOrganizationId = null;
        _showPassword = false;
        _passwordController.clear();
      });
      _scheduleExpiration(_expiresAt!);
      if (_profile!['role'] == 'GESTOR') await _loadMembers();
      if (_profile?['role'] == 'COLABORADOR') {
        await Future.wait([_loadActivities(), _loadActions()]);
      }
    } catch (error) {
      if (mounted && (_profile != null || _error == null)) {
        setState(() => _error = _messageFrom(error));
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _registerCompany() async {
    if (_busy || !_registrationFormKey.currentState!.validate()) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      final response = await http.post(
        Uri.parse('$_baseUrl/api/organizations'),
        headers: {'Content-Type': 'application/json'},
        body: jsonEncode({
          'organizationName': _companyNameController.text.trim(),
          'managerName': _managerNameController.text.trim(),
          'email': _registrationEmailController.text.trim(),
          'password': _registrationPasswordController.text,
        }),
      );
      if (!mounted) return;
      if (response.statusCode != 201) {
        final body = jsonDecode(response.body) as Map<String, dynamic>;
        throw Exception(
          body['message'] ?? 'Não foi possível cadastrar a empresa.',
        );
      }
      setState(() {
        _emailController.text = _registrationEmailController.text.trim();
        _passwordController.clear();
        _registrationPasswordController.clear();
        _registrationConfirmController.clear();
        _registeringCompany = false;
        _registrationSuccess =
            'Empresa cadastrada. Entre com seu e-mail e senha de gestor.';
      });
    } catch (error) {
      if (mounted) setState(() => _error = _messageFrom(error));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Uri get _membersEndpoint => Uri.parse(
    '$_baseUrl/api/organizations/${_profile!['organizationId']}/members',
  );

  Future<void> _loadMembers() async {
    final token = _accessToken;
    final response = await http.get(
      _membersEndpoint,
      headers: {'Authorization': 'Bearer $token'},
    );
    if (!mounted || token != _accessToken) return;
    if (response.statusCode == 401) {
      _clearSession('A sessão expirou. Entre novamente.');
      return;
    }
    if (response.statusCode != 200) {
      throw Exception('Não foi possível carregar os membros da organização.');
    }
    final data = jsonDecode(response.body) as List<dynamic>;
    if (mounted) {
      setState(() => _members = data.cast<Map<String, dynamic>>());
    }
  }

  Future<void> _registerMember() async {
    final token = _accessToken;
    if (token == null || _busy || !_memberFormKey.currentState!.validate()) {
      return;
    }
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      final editingId = _editingMemberId;
      final save = editingId == null ? http.post : http.put;
      final response = await save(
        editingId == null
            ? _membersEndpoint
            : Uri.parse('$_membersEndpoint/$editingId'),
        headers: {
          'Authorization': 'Bearer $token',
          'Content-Type': 'application/json',
        },
        body: jsonEncode({
          'name': _memberNameController.text.trim(),
          'email': _memberEmailController.text.trim(),
          if (editingId == null) 'password': _memberPasswordController.text,
          'role': _newMemberRole,
        }),
      );
      if (!mounted || token != _accessToken) return;
      if (response.statusCode == 401) {
        _clearSession('A sessão expirou. Entre novamente.');
        return;
      }
      final body = jsonDecode(response.body) as Map<String, dynamic>;
      if (response.statusCode != (editingId == null ? 201 : 200)) {
        throw Exception(
          body['message'] ?? 'Não foi possível cadastrar o membro.',
        );
      }
      setState(() {
        _members = editingId == null
            ? [..._members, body]
            : [
                for (final member in _members)
                  if (member['id'] == editingId) body else member,
              ];
        _discardMemberRegistration();
      });
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            editingId == null ? 'Membro cadastrado.' : 'Membro atualizado.',
          ),
        ),
      );
    } catch (error) {
      if (mounted && token == _accessToken) {
        setState(() => _error = _messageFrom(error));
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  void _discardMemberRegistration() {
    _memberFormOpen = false;
    _editingMemberId = null;
    _showMemberPassword = false;
    _newMemberRole = 'COLABORADOR';
    _memberNameController.clear();
    _memberEmailController.clear();
    _memberPasswordController.clear();
  }

  Future<void> _deleteItem(String path, VoidCallback onDeleted) async {
    final token = _accessToken;
    if (token == null || _busy) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      final response = await http.delete(
        Uri.parse('$_baseUrl/api/$path'),
        headers: {'Authorization': 'Bearer $token'},
      );
      if (!mounted || token != _accessToken) return;
      if (response.statusCode == 401) {
        _clearSession('A sessão expirou. Entre novamente.');
        return;
      }
      if (response.statusCode != 204) {
        final body = jsonDecode(response.body) as Map<String, dynamic>;
        throw Exception(body['message'] ?? 'Não foi possível excluir.');
      }
      setState(onDeleted);
      ScaffoldMessenger.of(context)
          .showSnackBar(const SnackBar(content: Text('Registro excluído.')));
    } catch (error) {
      if (mounted && token == _accessToken) {
        setState(() => _error = _messageFrom(error));
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _loadActivities() async {
    final token = _accessToken;
    final response = await http.get(
      Uri.parse('$_baseUrl/api/carbon/activities'),
      headers: {'Authorization': 'Bearer $token'},
    );
    if (!mounted || token != _accessToken) return;
    if (response.statusCode == 401) {
      _clearSession('A sessão expirou. Entre novamente.');
      return;
    }
    if (response.statusCode != 200) {
      throw Exception(
        'Não foi possível carregar o histórico de deslocamentos.',
      );
    }
    final data = jsonDecode(response.body) as List<dynamic>;
    if (mounted) {
      setState(() => _activities = data.cast<Map<String, dynamic>>());
    }
  }

  Future<void> _reprocessActivity(Map<String, dynamic> activity) async {
    final token = _accessToken;
    if (token == null || _busy) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      final response = await http.post(
        Uri.parse(
          '$_baseUrl/api/carbon/activities/${activity['id']}/reprocess',
        ),
        headers: {'Authorization': 'Bearer $token'},
      );
      if (!mounted || token != _accessToken) return;
      if (response.statusCode == 401) {
        _clearSession('A sessão expirou. Entre novamente.');
        return;
      }
      final updated = jsonDecode(response.body) as Map<String, dynamic>;
      if (response.statusCode != 200) {
        throw Exception(updated['message'] ?? 'Não foi possível recalcular.');
      }
      setState(() {
        _activities = [
          for (final item in _activities)
            if (item['id'] == updated['id']) updated else item,
        ];
        if (updated['state'] == 'VALIDA') _recordFilter = _RecordFilter.all;
      });
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            updated['state'] == 'VALIDA'
                ? 'Emissão estimada atualizada: ${_emissions(updated['emissionsKgCo2e'])}.'
                : 'O cálculo continua pendente. Confira o motivo no registro.',
          ),
        ),
      );
    } catch (error) {
      if (mounted && token == _accessToken) {
        setState(() => _error = _messageFrom(error));
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _loadActions() async {
    final token = _accessToken;
    final response = await http.get(
      Uri.parse('$_baseUrl/api/actions'),
      headers: {'Authorization': 'Bearer $token'},
    );
    if (!mounted || token != _accessToken) return;
    if (response.statusCode == 401) {
      _clearSession('A sessão expirou. Entre novamente.');
      return;
    }
    if (response.statusCode != 200) {
      throw Exception('Não foi possível carregar as ações atribuídas.');
    }
    final data = jsonDecode(response.body) as List<dynamic>;
    if (mounted) setState(() => _actions = data.cast<Map<String, dynamic>>());
  }

  Future<void> _updateAction(Map<String, dynamic> action, String state) async {
    final token = _accessToken;
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      final response = await http.patch(
        Uri.parse('$_baseUrl/api/actions/${action['id']}/state'),
        headers: {
          'Authorization': 'Bearer $token',
          'Content-Type': 'application/json',
        },
        body: jsonEncode({'state': state}),
      );
      if (!mounted || token != _accessToken) return;
      if (response.statusCode == 401) {
        _clearSession('A sessão expirou. Entre novamente.');
        return;
      }
      if (response.statusCode != 200) {
        final body = jsonDecode(response.body) as Map<String, dynamic>;
        throw Exception(
          body['message'] ?? 'Não foi possível atualizar a ação.',
        );
      }
      final updated = jsonDecode(response.body) as Map<String, dynamic>;
      setState(
        () => _actions = [
          for (final item in _actions)
            if (item['id'] == updated['id']) updated else item,
        ],
      );
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Andamento da ação atualizado.')),
      );
    } catch (error) {
      if (mounted && token == _accessToken) {
        setState(() => _error = _messageFrom(error));
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  String _newIdempotencyKey() {
    final random = Random.secure();
    final bytes = List<int>.generate(16, (_) => random.nextInt(256));
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    final hex = bytes
        .map((byte) => byte.toRadixString(16).padLeft(2, '0'))
        .join();
    return '${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20)}';
  }

  Future<void> _submitCommute() async {
    final token = _accessToken;
    if (token == null || _busy) return;
    final editedActivity = _editingActivityId;
    final startText = _periodStartController.text.trim();
    final endText = _periodEndController.text.trim();
    final start = DateTime.tryParse(startText);
    final end = DateTime.tryParse(endText);
    final distanceValue = _distanceController.text.trim().replaceAll(',', '.');
    final daysValue = _daysController.text.trim().replaceAll(',', '.');
    final distance = double.tryParse(distanceValue);
    final days = double.tryParse(daysValue);
    final occupancyValue = _occupancyController.text.trim().replaceAll(
      ',',
      '.',
    );
    final occupancy = double.tryParse(occupancyValue);
    if (_usesOccupancy &&
        occupancyValue.isNotEmpty &&
        (occupancy == null || !occupancy.isFinite || occupancy < 1)) {
      setState(() => _error = 'Informe a ocupação incluindo o condutor.');
      return;
    }
    final minDate = DateTime(2000, 1, 1);
    final now = DateTime.now();
    final maxDate = DateTime(now.year + 5, now.month, now.day);
    if (start != null &&
        end != null &&
        (start.isBefore(minDate) || end.isAfter(maxDate))) {
      setState(
        () => _error =
            'O período deve estar entre 01/01/2000 e ${_displayDate(_isoDate(maxDate))}.',
      );
      return;
    }
    if (start == null ||
        end == null ||
        _isoDate(start) != startText ||
        _isoDate(end) != endText ||
        !_commuteModes.containsKey(_mode) ||
        start.isAfter(end) ||
        distance == null ||
        !distance.isFinite ||
        distance <= 0 ||
        days == null ||
        !days.isFinite ||
        days <= 0 ||
        _regionController.text.trim().isEmpty) {
      setState(
        () => _error =
            'Confira modalidade, período, região, distância e dias informados.',
      );
      return;
    }
    setState(() {
      _busy = true;
      _error = null;
    });
    final fingerprint = jsonEncode([
      startText,
      endText,
      _regionController.text.trim(),
      _mode,
      distanceValue,
      daysValue,
      _fuel,
      if (_usesOccupancy) occupancyValue,
    ]);
    if (fingerprint != _pendingFingerprint) {
      _pendingIdempotencyKey = _newIdempotencyKey();
      _pendingFingerprint = fingerprint;
    }
    try {
      final save = editedActivity == null ? http.post : http.put;
      final response = await save(
        Uri.parse(
          '$_baseUrl/api/carbon/activities/${editedActivity ?? 'commutes'}',
        ),
        headers: {
          'Authorization': 'Bearer $token',
          'Content-Type': 'application/json',
        },
        body: jsonEncode({
          if (editedActivity == null) 'idempotencyKey': _pendingIdempotencyKey,
          'periodStart': startText,
          'periodEnd': endText,
          'region': _regionController.text.trim(),
          'mode': _mode,
          'roundTripDistanceKm': distanceValue,
          'commutingDays': daysValue,
          if (_usesFuel && _fuel != null) 'fuel': _fuel,
          if (_usesOccupancy && occupancyValue.isNotEmpty)
            'occupancy': occupancyValue,
        }),
      );
      if (!mounted || token != _accessToken) return;
      if (response.statusCode == 401) {
        _clearSession('A sessão expirou. Entre novamente.');
        return;
      }
      if (response.statusCode != (editedActivity == null ? 201 : 200)) {
        final body = jsonDecode(response.body) as Map<String, dynamic>;
        throw Exception(
          body['message'] ?? 'Não foi possível registrar o deslocamento.',
        );
      }
      _pendingIdempotencyKey = null;
      _pendingFingerprint = null;
      _distanceController.clear();
      _daysController.clear();
      _occupancyController.clear();
      final created = jsonDecode(response.body) as Map<String, dynamic>;
      setState(() {
        _activities = [
          created,
          ..._activities.where((activity) => activity['id'] != created['id']),
        ];
        _commuteOpen = false;
        _discardCommuteEdit();
        _destination = _Destination.records;
        _recordFilter = _RecordFilter.all;
      });
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            created['state'] == 'VALIDA'
                ? 'Emissão estimada: ${_emissions(created['emissionsKgCo2e'])}.'
                : 'Deslocamento salvo. Cálculo pendente.',
          ),
        ),
      );
    } catch (error) {
      if (mounted && token == _accessToken) {
        setState(() => _error = _messageFrom(error));
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _logout() async {
    if (_accessToken == null) return;
    setState(() => _busy = true);
    try {
      final response = await http.post(
        Uri.parse('$_baseUrl/api/auth/logout'),
        headers: {'Authorization': 'Bearer $_accessToken'},
      );
      if (response.statusCode != 204) {
        throw Exception('API não confirmou o logout.');
      }
      _clearSession(null);
    } catch (_) {
      _clearSession(
        'Não foi possível confirmar o logout na API. O token local foi removido e expira em até 15 minutos.',
      );
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  void _scheduleExpiration(String expiresAt) {
    _expirationTimer?.cancel();
    final expiry = DateTime.parse(expiresAt).toLocal();
    final wait = expiry.difference(DateTime.now());
    _expirationTimer = Timer(wait.isNegative ? Duration.zero : wait, () {
      _clearSession('A sessão expirou. Entre novamente.');
    });
  }

  void _clearSession(String? message) {
    _expirationTimer?.cancel();
    if (!mounted) return;
    setState(() {
      _accessToken = null;
      _expiresAt = null;
      _profile = null;
      _members = [];
      _discardMemberRegistration();
      _activities = [];
      _actions = [];
      _pendingIdempotencyKey = null;
      _pendingFingerprint = null;
      _destination = _Destination.home;
      _recordFilter = _RecordFilter.all;
      _actionFilter = _ActionFilter.open;
      _commuteOpen = false;
      _selectedActionId = null;
      _mode = 'ONIBUS';
      _fuel = null;
      _editingActivityId = null;
      _regionController.text = 'BR-SP';
      _periodStartController.clear();
      _periodEndController.clear();
      _distanceController.clear();
      _daysController.clear();
      _occupancyController.clear();
      _error = message;
    });
  }

  String _messageFrom(Object error) =>
      error.toString().replaceFirst('Exception: ', '');

  bool get _usesFuel =>
      _mode.isNotEmpty && _mode != 'A_PE' && _mode != 'BICICLETA';
  bool get _usesOccupancy => _mode == 'CARRO' || _mode == 'MOTO';

  void _discardCommuteEdit() {
    if (_editingActivityId == null) return;
    _editingActivityId = null;
    _mode = 'ONIBUS';
    _fuel = null;
    _regionController.text = 'BR-SP';
    _periodStartController.clear();
    _periodEndController.clear();
    _distanceController.clear();
    _daysController.clear();
    _occupancyController.clear();
    _pendingIdempotencyKey = null;
    _pendingFingerprint = null;
  }

  void _changeView(VoidCallback change) => setState(change);

  @override
  Widget build(BuildContext context) => _buildScreen();
}
