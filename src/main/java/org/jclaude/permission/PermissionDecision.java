package org.jclaude.permission;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class PermissionDecision {

    private boolean allowed;

    private String message;

    public static PermissionDecision allow() {
        return new PermissionDecision(true, "Allowed");
    }

    public static PermissionDecision deny(String message) {
        return new PermissionDecision(false, message);
    }
}
