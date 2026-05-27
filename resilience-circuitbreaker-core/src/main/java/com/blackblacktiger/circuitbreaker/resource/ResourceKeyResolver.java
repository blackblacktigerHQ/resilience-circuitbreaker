package com.blackblacktiger.circuitbreaker.resource;

/**
 * Resolves a resource key from an interception context.
 */
public interface ResourceKeyResolver {

    ResourceKey resolve(ResourceKeyResolutionContext context);
}
