package com.clienthub.user;

public record UserRow(Long id, String fullName, String email, Role role, String clientName, boolean active) {
}
