package br.com.tastebook.contas;

import java.util.UUID;

public record AuthorInfo(UUID id, String username, String displayName, int avatarColor) {
}
