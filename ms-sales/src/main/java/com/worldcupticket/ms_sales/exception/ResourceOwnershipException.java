package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** El recurso existe, pero pertenece a otro usuario. */
public class ResourceOwnershipException extends ApiException {

    public ResourceOwnershipException(String resource, Object id) {
        super(HttpStatus.FORBIDDEN, "NOT_RESOURCE_OWNER",
                resource + " with id '" + id + "' does not belong to the authenticated user");
    }
}
