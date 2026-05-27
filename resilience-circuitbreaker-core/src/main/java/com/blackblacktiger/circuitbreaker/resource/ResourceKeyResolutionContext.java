package com.blackblacktiger.circuitbreaker.resource;

import java.lang.reflect.Method;

/**
 * Context used to resolve a {@link ResourceKey} from an interception point.
 */
public final class ResourceKeyResolutionContext {

    private final Method method;
    private final Object[] args;
    private final String[] parameterNames;
    private final ResourceType resourceType;
    private final String resourceIdExpression;
    private final String tenantIdExpression;

    public ResourceKeyResolutionContext(
            Method method,
            Object[] args,
            String[] parameterNames,
            ResourceType resourceType,
            String resourceIdExpression,
            String tenantIdExpression) {
        this.method = method;
        this.args = args == null ? new Object[0] : args.clone();
        this.parameterNames = parameterNames == null ? new String[0] : parameterNames.clone();
        this.resourceType = resourceType;
        this.resourceIdExpression = resourceIdExpression;
        this.tenantIdExpression = tenantIdExpression;
    }

    public Method method() {
        return method;
    }

    public Object[] args() {
        return args.clone();
    }

    public String[] parameterNames() {
        return parameterNames.clone();
    }

    public ResourceType resourceType() {
        return resourceType;
    }

    public String resourceIdExpression() {
        return resourceIdExpression;
    }

    public String tenantIdExpression() {
        return tenantIdExpression;
    }
}
