package br.com.acorde.auth.dto;

import java.time.Instant;

public record BrowserSession(Instant expiresAt, AuthProfile profile) {}
