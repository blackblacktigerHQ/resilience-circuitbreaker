package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.resource.ResourceKey;
import com.blackblacktiger.circuitbreaker.resource.ResourceKeyResolutionContext;
import com.blackblacktiger.circuitbreaker.resource.ResourceKeyResolver;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.lang.reflect.Method;

/**
 * Resolves resource keys using Spring Expression Language.
 */
public final class SpringExpressionResourceKeyResolver implements ResourceKeyResolver {

    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();

    @Override
    public ResourceKey resolve(ResourceKeyResolutionContext context) {
        Method method = context.method();
        Object[] args = context.args();
        String[] parameterNames = context.parameterNames().length > 0
                ? context.parameterNames()
                : parameterNameDiscoverer.getParameterNames(method);

        StandardEvaluationContext evaluationContext = new StandardEvaluationContext();
        if (parameterNames != null) {
            for (int i = 0; i < parameterNames.length && i < args.length; i++) {
                evaluationContext.setVariable(parameterNames[i], args[i]);
            }
        }

        String resourceId = evaluateExpression(context.resourceIdExpression(), evaluationContext);
        String tenantId = evaluateExpression(context.tenantIdExpression(), evaluationContext);

        if (tenantId == null || tenantId.isBlank()) {
            return ResourceKey.global(context.resourceType(), resourceId);
        }
        return ResourceKey.of(tenantId, context.resourceType(), resourceId);
    }

    private String evaluateExpression(String expression, StandardEvaluationContext evaluationContext) {
        if (expression == null || expression.isBlank()) {
            return null;
        }
        String trimmed = expression.trim();
        if (!trimmed.startsWith("#")) {
            return trimmed;
        }
        Expression spel = parser.parseExpression(trimmed);
        Object value = spel.getValue(evaluationContext);
        if (value == null) {
            throw new IllegalArgumentException("Expression resolved to null: " + trimmed);
        }
        return String.valueOf(value);
    }
}
