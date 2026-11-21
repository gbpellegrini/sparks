package com.aerialt.sparks.security;

import java.time.Instant;

/** Un JWT firmado y su fecha de vencimiento. */
public record TokenEmitido(String valor, Instant expira) {
}
