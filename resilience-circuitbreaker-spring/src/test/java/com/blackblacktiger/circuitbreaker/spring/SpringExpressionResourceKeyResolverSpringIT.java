package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceKeyResolutionContext;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("spring")
class SpringExpressionResourceKeyResolverSpringIT {

    private final SpringExpressionResourceKeyResolver resolver = new SpringExpressionResourceKeyResolver();

    @Test
    void resolvesDynamicResourceIdFromMethodArgument() throws Exception {
        // Given a SpEL expression for resourceId on a method parameter
        Method method = SpelHandler.class.getDeclaredMethod("handle", SpelRequest.class);
        SpelRequest request = new SpelRequest("tenant-a", "template-42");
        ResourceKeyResolutionContext context = new ResourceKeyResolutionContext(
                method,
                new Object[] {request},
                new String[] {"request"},
                ResourceType.EXTERNAL_API,
                "#request.templateId",
                "");

        // When the resource key is resolved
        ResourceKey resourceKey = resolver.resolve(context);

        // Then the dynamic resource id is used with the global tenant
        assertThat(resourceKey.toCanonicalString()).isEqualTo("GLOBAL:EXTERNAL_API:template-42");
    }

    @Test
    void resolvesDynamicTenantIdFromMethodArgument() throws Exception {
        // Given a SpEL expression for tenantId on a method parameter
        Method method = SpelHandler.class.getDeclaredMethod("handleWithTenant", String.class, String.class);
        ResourceKeyResolutionContext context = new ResourceKeyResolutionContext(
                method,
                new Object[] {"tenant-b", "orders.create"},
                new String[] {"tenantId", "resourceId"},
                ResourceType.EXTERNAL_API,
                "#resourceId",
                "#tenantId");

        // When the resource key is resolved
        ResourceKey resourceKey = resolver.resolve(context);

        // Then the tenant and resource id are both applied
        assertThat(resourceKey.toCanonicalString()).isEqualTo("tenant-b:EXTERNAL_API:orders.create");
    }

    record SpelRequest(String tenantId, String templateId) {
    }

    static class SpelHandler {
        void handle(SpelRequest request) {
        }

        void handleWithTenant(String tenantId, String resourceId) {
        }
    }
}
