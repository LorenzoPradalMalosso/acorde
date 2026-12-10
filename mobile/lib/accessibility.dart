import 'package:flutter/material.dart';

@immutable
class AcordeAccessibilityPrefs {
  const AcordeAccessibilityPrefs({
    this.fontScale = 1.0,
    this.highContrast = false,
    this.reduceMotion = false,
    this.readingSpacing = false,
  });

  final double fontScale;
  final bool highContrast;
  final bool reduceMotion;
  final bool readingSpacing;

  int get activeCount =>
      (fontScale != 1.0 ? 1 : 0) +
      (highContrast ? 1 : 0) +
      (reduceMotion ? 1 : 0) +
      (readingSpacing ? 1 : 0);

  AcordeAccessibilityPrefs copyWith({
    double? fontScale,
    bool? highContrast,
    bool? reduceMotion,
    bool? readingSpacing,
  }) => AcordeAccessibilityPrefs(
    fontScale: fontScale ?? this.fontScale,
    highContrast: highContrast ?? this.highContrast,
    reduceMotion: reduceMotion ?? this.reduceMotion,
    readingSpacing: readingSpacing ?? this.readingSpacing,
  );
}

Future<void> showAcordeAccessibilityDialog(
  BuildContext context,
  AcordeAccessibilityPrefs current,
  ValueChanged<AcordeAccessibilityPrefs> onChanged,
) {
  var prefs = current;
  return showDialog<void>(
    context: context,
    builder: (dialogContext) => StatefulBuilder(
      builder: (dialogContext, setDialogState) {
        void update(AcordeAccessibilityPrefs next) {
          setDialogState(() => prefs = next);
          onChanged(next);
        }

        final scales = <({double value, String label})>[
          (value: 1.0, label: 'Padrão (100%)'),
          (value: 1.15, label: 'Grande (115%)'),
          (value: 1.3, label: 'Extra (130%)'),
        ];

        return AlertDialog(
          insetPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 24),
          title: Semantics(
            header: true,
            child: const Text('Acessibilidade'),
          ),
          content: Scrollbar(
            thumbVisibility: true,
            child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  'Tamanho do texto',
                  style: Theme.of(dialogContext).textTheme.titleMedium,
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    for (final option in scales)
                      ChoiceChip(
                        label: Text(option.label),
                        selected: prefs.fontScale == option.value,
                        onSelected: (selected) {
                          if (selected) {
                            update(prefs.copyWith(fontScale: option.value));
                          }
                        },
                      ),
                  ],
                ),
                const SizedBox(height: 12),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Alto contraste'),
                  subtitle: const Text(
                    'Reforça contraste de textos e bordas nos temas claro e escuro.',
                  ),
                  value: prefs.highContrast,
                  onChanged: (value) =>
                      update(prefs.copyWith(highContrast: value)),
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Reduzir animações'),
                  subtitle: const Text(
                    'Minimiza transições visuais entre telas e controles.',
                  ),
                  value: prefs.reduceMotion,
                  onChanged: (value) =>
                      update(prefs.copyWith(reduceMotion: value)),
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Espaçamento de leitura'),
                  subtitle: const Text(
                    'Amplia distância entre linhas e letras dos textos.',
                  ),
                  value: prefs.readingSpacing,
                  onChanged: (value) =>
                      update(prefs.copyWith(readingSpacing: value)),
                ),
              ],
            ),
          ),
          ),
          actions: [
            TextButton(
              onPressed: () => update(const AcordeAccessibilityPrefs()),
              child: const Text('Restaurar padrão'),
            ),
            FilledButton(
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('Fechar'),
            ),
          ],
        );
      },
    ),
  );
}
