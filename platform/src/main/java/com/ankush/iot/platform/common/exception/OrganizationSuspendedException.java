package com.ankush.iot.platform.common.exception;

import org.springframework.security.core.AuthenticationException;

public class OrganizationSuspendedException extends AuthenticationException {

    public OrganizationSuspendedException(String message) {
        super(message);
    }
}
