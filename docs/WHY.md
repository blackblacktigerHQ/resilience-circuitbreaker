# Why We Built Resilience Circuit Breaker

This project originated from a real production challenge in a multi-tenant cloud platform.

One of our customers integrated their applications with external backend services that occasionally became slow or unstable. Requests that should have completed in milliseconds would sometimes take 8–10 seconds and ultimately fail with HTTP 500 errors.

Because these were synchronous calls, application resources remained occupied while waiting for downstream systems to respond. As failures increased, requests accumulated, thread pools became saturated, and latency started increasing across the platform.

The traditional answer to this problem is a circuit breaker.

However, while evaluating existing solutions, we discovered a challenge that was particularly important in multi-tenant SaaS environments.

Most popular circuit breaker implementations are primarily optimized for protecting application-to-dependency interactions and typically maintain circuit state locally within an application instance. While effective for many use cases, multi-tenant SaaS platforms often require finer-grained isolation and coordination across instances.

A failure affecting one customer, one integration, or one external resource should not impact every other customer using the platform.

We needed a different approach.

Instead of managing a small, statically defined set of circuit breakers, we wanted circuit breakers that could be created and managed at the resource level:

- Per customer
- Per integration
- Per endpoint
- Per external dependency
- Per tenant

This allowed us to isolate failures precisely where they occurred and prevent noisy-neighbor scenarios from spreading across the platform.

We also needed platform-oriented capabilities that are not commonly provided together in a single circuit breaker solution:

- Distributed state across multiple application instances
- Redis-backed coordination
- Tenant-aware isolation
- Resource-level protection
- DRY_RUN mode for safe production calibration
- Support for both count-based and time-based sliding windows

The result is Resilience Circuit Breaker.

Rather than viewing circuit breakers as a library feature, we view them as an isolation boundary that protects platform stability in distributed, multi-tenant systems.

Our philosophy is simple:

A failure in one resource should not be allowed to degrade the experience of every other customer on the platform.
