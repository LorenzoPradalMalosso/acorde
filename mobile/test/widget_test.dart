import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

import 'package:acorde_mobile/main.dart';
import 'package:acorde_mobile/theme/acorde_colors.dart';

void main() {
  testWidgets('shows accessible sign-in form before a session exists', (
    WidgetTester tester,
  ) async {
    await tester.pumpWidget(const AcordeApp());

    expect(find.bySemanticsLabel('Acorde 2.0'), findsOneWidget);
    expect(find.text('Entre na sua conta'), findsOneWidget);
    expect(find.widgetWithText(FilledButton, 'Entrar'), findsOneWidget);
    expect(find.byType(TextFormField), findsNWidgets(2));
    expect(find.text('E-mail'), findsOneWidget);
    expect(find.text('Senha'), findsOneWidget);

    await tester.tap(find.byTooltip('Mostrar senha'));
    await tester.pump();
    expect(find.byTooltip('Ocultar senha'), findsOneWidget);
  });

  testWidgets('allows switching between light and dark themes', (
    WidgetTester tester,
  ) async {
    await tester.pumpWidget(const AcordeApp());

    expect(
      tester.widget<MaterialApp>(find.byType(MaterialApp)).themeMode,
      ThemeMode.light,
    );

    await tester.tap(find.byTooltip('Ativar tema escuro'));
    await tester.pumpAndSettle();

    expect(
      tester.widget<MaterialApp>(find.byType(MaterialApp)).themeMode,
      ThemeMode.dark,
    );
    expect(find.byTooltip('Ativar tema claro'), findsOneWidget);
  });

  testWidgets('uses a readable heading color for each theme', (tester) async {
    await tester.pumpWidget(const AcordeApp());
    final app = tester.widget<MaterialApp>(find.byType(MaterialApp));

    for (final (theme, foreground) in [
      (app.theme!, AcordeColors.grafite),
      (app.darkTheme!, AcordeColors.offWhite),
    ]) {
      expect(theme.textTheme.headlineMedium?.color, foreground);
      expect(theme.textTheme.headlineSmall?.color, foreground);
      expect(theme.textTheme.titleLarge?.color, foreground);
      expect(theme.textTheme.titleMedium?.color, foreground);
    }
  });

  testWidgets('allows a manager to register a new manager in their team', (
    tester,
  ) async {
    await tester.binding.setSurfaceSize(const Size(420, 1000));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    const membersPath = '/api/organizations/org-teste/members';
    final client = MockClient((request) async {
      if (request.url.path == '/api/auth/login') {
        return http.Response(
          jsonEncode({
            'accessToken': 'token-de-teste',
            'expiresAt': DateTime.now()
                .toUtc()
                .add(const Duration(minutes: 15))
                .toIso8601String(),
            'profile': {
              'name': 'Gestor de teste',
              'email': 'gestor@example.test',
              'role': 'GESTOR',
              'organizationId': 'org-teste',
              'organizationName': 'Empresa de teste',
            },
          }),
          200,
        );
      }
      expect(request.url.path, membersPath);
      expect(request.headers['authorization'], 'Bearer token-de-teste');
      if (request.method == 'GET') return http.Response('[]', 200);
      expect(request.method, 'POST');
      expect(jsonDecode(request.body), {
        'name': 'Nova gestora',
        'email': 'nova@example.test',
        'password': 'senha-ficticia-12',
        'role': 'GESTOR',
      });
      return http.Response(
        jsonEncode({
          'id': 'membro-teste',
          'name': 'Nova gestora',
          'email': 'nova@example.test',
          'role': 'GESTOR',
        }),
        201,
      );
    });

    await http.runWithClient(() async {
      await tester.pumpWidget(const AcordeApp());
      final fields = find.byType(TextFormField);
      await tester.enterText(fields.at(0), 'gestor@example.test');
      await tester.enterText(fields.at(1), 'senha-ficticia-12');
      await tester.tap(find.widgetWithText(FilledButton, 'Entrar'));
      await tester.pumpAndSettle();

      await tester.tap(find.text('Cadastrar membro'));
      await tester.pumpAndSettle();
      expect(find.text('Organização: Empresa de teste'), findsOneWidget);
      expect(find.text('Colaborador'), findsOneWidget);
      await tester.enterText(fields.at(0), 'Nova gestora');
      await tester.enterText(fields.at(1), 'nova@example.test');
      await tester.tap(find.byType(DropdownButtonFormField<String>));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Gestor').last);
      await tester.pumpAndSettle();
      await tester.enterText(fields.at(2), 'senha-ficticia-12');
      await tester.tap(find.widgetWithText(FilledButton, 'Cadastrar membro'));
      await tester.pumpAndSettle();

      expect(find.text('Nova gestora'), findsOneWidget);
      expect(find.text('nova@example.test · Gestor'), findsOneWidget);
      await tester.pumpWidget(const SizedBox.shrink());
    }, () => client);
  });

  testWidgets('registers a company and returns to sign-in', (tester) async {
    await tester.binding.setSurfaceSize(const Size(420, 1100));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    final client = MockClient((request) async {
      expect(request.method, 'POST');
      expect(request.url.path, '/api/organizations');
      expect(jsonDecode(request.body), {
        'organizationName': 'Empresa de teste',
        'managerName': 'Gestora de teste',
        'email': 'gestora@example.test',
        'password': 'senha-ficticia-12',
      });
      return http.Response('', 201);
    });
    await http.runWithClient(() async {
      await tester.pumpWidget(const AcordeApp());
      await tester.tap(find.text('Cadastrar empresa'));
      await tester.pumpAndSettle();
      final fields = find.byType(TextFormField);
      await tester.enterText(fields.at(0), 'Empresa de teste');
      await tester.enterText(fields.at(1), 'Gestora de teste');
      await tester.enterText(fields.at(2), 'gestora@example.test');
      await tester.enterText(fields.at(3), 'senha-ficticia-12');
      await tester.enterText(fields.at(4), 'senha-ficticia-12');
      await tester.tap(find.widgetWithText(FilledButton, 'Cadastrar empresa'));
      await tester.pumpAndSettle();
      expect(find.text('Entre na sua conta'), findsOneWidget);
      expect(
        find.text(
          'Empresa cadastrada. Entre com seu e-mail e senha de gestor.',
        ),
        findsOneWidget,
      );
      expect(find.text('gestora@example.test'), findsOneWidget);
    }, () => client);
  });

  for (final dark in [false, true]) {
    testWidgets(
      'small screen and enlarged text remain usable (${dark ? 'dark' : 'light'})',
      (tester) async {
        await tester.binding.setSurfaceSize(const Size(320, 700));
        tester.platformDispatcher.textScaleFactorTestValue = 1.5;
        addTearDown(() {
          tester.binding.setSurfaceSize(null);
          tester.platformDispatcher.clearTextScaleFactorTestValue();
        });
        final client = MockClient((request) async {
          if (request.url.path == '/api/auth/login') {
            return http.Response(
              jsonEncode({
                'accessToken': 'token-de-teste',
                'expiresAt': DateTime.now()
                    .toUtc()
                    .add(const Duration(minutes: 15))
                    .toIso8601String(),
                'profile': {
                  'name': 'Colaboradora de teste',
                  'email': 'colaboradora@example.test',
                  'role': 'COLABORADOR',
                  'organizationId': 'org-teste',
                  'organizationName':
                      'Organização com nome longo para teste de layout',
                },
              }),
              200,
            );
          }
          expect([
            '/api/carbon/activities',
            '/api/actions',
          ], contains(request.url.path));
          return http.Response('[]', 200);
        });
        await http.runWithClient(() async {
          await tester.pumpWidget(const AcordeApp());
          if (dark) {
            await tester.tap(find.byTooltip('Ativar tema escuro'));
            await tester.pumpAndSettle();
          }
          expect(tester.takeException(), isNull);
          await tester.enterText(
            find.byType(TextFormField).at(0),
            'colaboradora@example.test',
          );
          await tester.enterText(
            find.byType(TextFormField).at(1),
            'senha-ficticia-12',
          );
          final login = find.widgetWithText(FilledButton, 'Entrar');
          await tester.ensureVisible(login);
          await tester.tap(login);
          await tester.pumpAndSettle();
          expect(find.text('Olá, Colaboradora!'), findsOneWidget);
          expect(tester.takeException(), isNull);

          final commute = find.text('Registrar deslocamento');
          for (
            var scroll = 0;
            commute.hitTestable().evaluate().isEmpty && scroll < 20;
            scroll++
          ) {
            await tester.drag(
              find.byType(ListView).first,
              const Offset(0, -100),
            );
            await tester.pumpAndSettle();
          }
          expect(commute.hitTestable(), findsOneWidget);
          await tester.tap(commute);
          await tester.pumpAndSettle();
          expect(find.byType(TextField), findsWidgets);
          expect(tester.takeException(), isNull);
          await tester.pumpWidget(const SizedBox.shrink());
        }, () => client);
      },
    );
  }

  testWidgets(
    'accessibility preferences dialog updates text scale, motion and contrast',
    (tester) async {
      await tester.binding.setSurfaceSize(const Size(420, 900));
      addTearDown(() => tester.binding.setSurfaceSize(null));

      await tester.pumpWidget(const AcordeApp());

      await tester.tap(find.byTooltip('Acessibilidade'));
      await tester.pumpAndSettle();

      expect(find.text('Acessibilidade'), findsOneWidget);
      expect(find.text('Tamanho do texto'), findsOneWidget);

      for (final label in [
        'Grande (115%)',
        'Alto contraste',
        'Reduzir animações',
        'Espaçamento de leitura',
      ]) {
        final target = find.text(label);
        await tester.ensureVisible(target);
        await tester.pumpAndSettle();
        await tester.tap(target);
        await tester.pumpAndSettle();
      }

      await tester.tap(find.widgetWithText(FilledButton, 'Fechar'));
      await tester.pumpAndSettle();

      final media = MediaQuery.of(
        tester.element(find.text('Entre na sua conta')),
      );
      expect(media.textScaler.scale(10), closeTo(11.5, 0.01));
      expect(media.disableAnimations, isTrue);
      expect(media.highContrast, isTrue);
      expect(tester.takeException(), isNull);

      await tester.tap(find.byTooltip('Acessibilidade'));
      await tester.pumpAndSettle();
      final reset = find.text('Restaurar padrão');
      await tester.ensureVisible(reset);
      await tester.tap(reset);
      await tester.pumpAndSettle();
      await tester.tap(find.widgetWithText(FilledButton, 'Fechar'));
      await tester.pumpAndSettle();

      final resetMedia = MediaQuery.of(
        tester.element(find.text('Entre na sua conta')),
      );
      expect(resetMedia.textScaler.scale(10), closeTo(10.0, 0.01));
      expect(resetMedia.highContrast, isFalse);
    },
  );

  testWidgets('meets Flutter accessibility guidelines on sign-in screen', (
    tester,
  ) async {
    await tester.binding.setSurfaceSize(const Size(420, 900));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    final handle = tester.ensureSemantics();
    try {
      await tester.pumpWidget(const AcordeApp());
      await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
      await expectLater(tester, meetsGuideline(iOSTapTargetGuideline));
      await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
      await expectLater(tester, meetsGuideline(textContrastGuideline));
    } finally {
      handle.dispose();
    }
  });
}
