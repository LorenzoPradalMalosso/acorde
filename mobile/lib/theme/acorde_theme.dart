import 'package:flutter/material.dart';

import 'acorde_colors.dart';

ThemeData acordeTheme(
  Brightness brightness, {
  bool highContrast = false,
  bool readingSpacing = false,
}) {
  final dark = brightness == Brightness.dark;
  final canvas = highContrast
      ? (dark ? const Color(0xFF000000) : AcordeColors.branco)
      : (dark ? AcordeColors.preto : AcordeColors.offWhite);
  final surface = highContrast
      ? (dark ? const Color(0xFF0A1210) : AcordeColors.branco)
      : (dark
            ? Color.lerp(AcordeColors.preto, AcordeColors.verdeProfundo, .25)!
            : AcordeColors.branco);
  final foreground = highContrast
      ? (dark ? AcordeColors.branco : const Color(0xFF000000))
      : (dark ? AcordeColors.offWhite : AcordeColors.grafite);
  final muted = highContrast
      ? (dark ? AcordeColors.offWhite : AcordeColors.grafite)
      : (dark ? AcordeColors.borda : AcordeColors.cinza);
  final border = highContrast
      ? (dark ? AcordeColors.menta : AcordeColors.verdeProfundo)
      : (dark
            ? Color.lerp(AcordeColors.preto, AcordeColors.borda, .28)!
            : AcordeColors.borda);
  final outlineColor = highContrast
      ? (dark ? AcordeColors.branco : const Color(0xFF000000))
      : (dark ? AcordeColors.borda : AcordeColors.cinza);
  final scheme =
      ColorScheme.fromSeed(
        seedColor: AcordeColors.verdeProfundo,
        brightness: brightness,
      ).copyWith(
        primary: dark ? AcordeColors.menta : AcordeColors.verdeProfundo,
        onPrimary: dark
            ? (highContrast ? const Color(0xFF000000) : AcordeColors.verdeProfundo)
            : AcordeColors.branco,
        secondary: dark ? AcordeColors.menta : AcordeColors.verdeMedio,
        onSecondary: dark
            ? (highContrast ? const Color(0xFF000000) : AcordeColors.verdeProfundo)
            : AcordeColors.branco,
        surface: surface,
        onSurface: foreground,
        onSurfaceVariant: muted,
        surfaceContainerLowest: canvas,
        surfaceContainerLow: surface,
        surfaceContainer: surface,
        surfaceContainerHigh: dark
            ? AcordeColors.verdeProfundo
            : AcordeColors.offWhite,
        surfaceContainerHighest: dark
            ? AcordeColors.verdeProfundo
            : AcordeColors.borda,
        secondaryContainer: dark
            ? AcordeColors.verdeProfundo
            : AcordeColors.verdeClaro,
        onSecondaryContainer: dark
            ? AcordeColors.offWhite
            : AcordeColors.verdeProfundo,
        outline: outlineColor,
        outlineVariant: border,
        error: dark ? AcordeColors.erroFundo : AcordeColors.erroTexto,
        onError: dark ? AcordeColors.erroTexto : AcordeColors.branco,
        errorContainer: AcordeColors.erroFundo,
        onErrorContainer: AcordeColors.erroTexto,
      );
  final base = ThemeData(
    colorScheme: scheme,
    fontFamily: 'Inter',
    materialTapTargetSize: MaterialTapTargetSize.padded,
  );
  final lineScale = readingSpacing ? 1.75 : 1.55;
  final letterStep = readingSpacing ? 0.4 : 0.0;
  final heading = TextStyle(
    color: foreground,
    fontFamily: 'Manrope',
    fontWeight: FontWeight.w700,
    fontVariations: [FontVariation.weight(700)],
    letterSpacing: readingSpacing ? 0.2 : -.4,
    height: readingSpacing ? 1.4 : 1.25,
  );
  const controlRadius = BorderRadius.all(Radius.circular(10));
  final outline = OutlineInputBorder(
    borderRadius: controlRadius,
    borderSide: BorderSide(color: scheme.outline, width: highContrast ? 2 : 1),
  );
  final buttonStyle = ButtonStyle(
    minimumSize: const WidgetStatePropertyAll(Size(48, 48)),
    padding: const WidgetStatePropertyAll(
      EdgeInsets.symmetric(horizontal: 20, vertical: 14),
    ),
    shape: const WidgetStatePropertyAll(
      RoundedRectangleBorder(borderRadius: controlRadius),
    ),
    textStyle: const WidgetStatePropertyAll(
      TextStyle(
        fontFamily: 'Inter',
        fontWeight: FontWeight.w600,
        fontVariations: [FontVariation.weight(600)],
        fontSize: 14,
      ),
    ),
  );
  return base.copyWith(
    scaffoldBackgroundColor: canvas,
    appBarTheme: AppBarThemeData(
      backgroundColor: canvas,
      foregroundColor: foreground,
      surfaceTintColor: Colors.transparent,
      elevation: 0,
      scrolledUnderElevation: 0,
      toolbarHeight: 64,
      titleTextStyle: heading.copyWith(fontSize: 20),
    ),
    textTheme: base.textTheme.copyWith(
      headlineMedium: heading.copyWith(fontSize: 28),
      headlineSmall: heading.copyWith(fontSize: 24),
      titleLarge: heading.copyWith(fontSize: 20),
      titleMedium: heading.copyWith(fontSize: 16),
      bodyLarge: base.textTheme.bodyLarge?.copyWith(
        height: readingSpacing ? 1.75 : 1.6,
        letterSpacing: letterStep,
      ),
      bodyMedium: base.textTheme.bodyMedium?.copyWith(
        height: lineScale,
        letterSpacing: letterStep,
      ),
      bodySmall: base.textTheme.bodySmall?.copyWith(
        color: muted,
        height: readingSpacing ? 1.7 : 1.5,
        letterSpacing: letterStep,
      ),
    ),
    inputDecorationTheme: InputDecorationThemeData(
      filled: true,
      fillColor: surface,
      border: outline,
      enabledBorder: outline,
      focusedBorder: outline.copyWith(
        borderSide: BorderSide(color: scheme.primary, width: 2),
      ),
      errorBorder: outline.copyWith(
        borderSide: BorderSide(color: scheme.error),
      ),
      focusedErrorBorder: outline.copyWith(
        borderSide: BorderSide(color: scheme.error, width: 2),
      ),
      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 18),
      floatingLabelBehavior: FloatingLabelBehavior.always,
      labelStyle: TextStyle(color: muted, fontSize: 14),
      hintStyle: TextStyle(color: muted, fontSize: 14),
      errorMaxLines: 3,
    ),
    filledButtonTheme: FilledButtonThemeData(style: buttonStyle),
    outlinedButtonTheme: OutlinedButtonThemeData(style: buttonStyle),
    textButtonTheme: TextButtonThemeData(style: buttonStyle),
    iconButtonTheme: IconButtonThemeData(
      style: IconButton.styleFrom(minimumSize: const Size(48, 48)),
    ),
    cardTheme: CardThemeData(
      color: surface,
      surfaceTintColor: Colors.transparent,
      elevation: 0,
      margin: EdgeInsets.zero,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: BorderSide(color: border, width: highContrast ? 2 : 1),
      ),
    ),
    dividerTheme: DividerThemeData(color: border, thickness: 1, space: 32),
    chipTheme: base.chipTheme.copyWith(
      backgroundColor: surface,
      selectedColor: scheme.secondaryContainer,
      side: BorderSide(color: border),
      shape: const RoundedRectangleBorder(borderRadius: controlRadius),
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 10),
      labelStyle: TextStyle(color: foreground, fontSize: 13),
    ),
    navigationBarTheme: NavigationBarThemeData(
      backgroundColor: surface,
      surfaceTintColor: Colors.transparent,
      indicatorColor: scheme.secondaryContainer,
      elevation: 0,
      height: 76,
      labelTextStyle: WidgetStateProperty.resolveWith(
        (states) => TextStyle(
          fontFamily: 'Inter',
          fontSize: 12,
          fontWeight: states.contains(WidgetState.selected)
              ? FontWeight.w700
              : FontWeight.w500,
          color: states.contains(WidgetState.selected) ? foreground : muted,
        ),
      ),
    ),
    snackBarTheme: SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
    ),
  );
}
