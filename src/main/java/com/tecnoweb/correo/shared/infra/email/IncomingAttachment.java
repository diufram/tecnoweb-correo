package com.tecnoweb.correo.shared.infra.email;

import java.util.Arrays;

/**
 * Immutable representation of an email attachment extracted from an incoming MIME message.
 */
public record IncomingAttachment(
        String originalName,
        String extension,
        String contentType,
        byte[] content
) {
    public IncomingAttachment {
        content = content == null ? new byte[0] : Arrays.copyOf(content, content.length);
    }

    @Override
    public byte[] content() {
        return Arrays.copyOf(content, content.length);
    }
}
