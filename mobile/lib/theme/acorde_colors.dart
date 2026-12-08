import 'package:flutter/material.dart';

/// Espelho dos tokens oficiais em assets/branding/Acorde_Brand_Kit/tokens.
/// O Flutter mantém os fontes dentro do pacote para compilação reproduzível.
abstract final class AcordeColors {
  static const Color verdeProfundo = Color(0xFF0F3D34);
  static const Color verdeMedio = Color(0xFF1F6B58);
  static const Color menta = Color(0xFF7FD8B0);
  static const Color verdeClaro = Color(0xFFE8F6F0);
  static const Color offWhite = Color(0xFFF7FAF8);
  static const Color grafite = Color(0xFF1F2A28);
  static const Color cinza = Color(0xFF66746D);
  static const Color borda = Color(0xFFDDEAE4);
  static const Color branco = Color(0xFFFFFFFF);
  static const Color preto = Color(0xFF17231E);

  // Cores funcionais: estados não dependem apenas das cores da marca.
  static const Color alertaFundo = Color(0xFFFFF3D7);
  static const Color alertaTexto = Color(0xFF745100);
  static const Color sucessoFundo = Color(0xFFE0F4E8);
  static const Color sucessoTexto = Color(0xFF17613A);
  static const Color erroFundo = Color(0xFFFFF0ED);
  static const Color erroTexto = Color(0xFF8F281D);
}
