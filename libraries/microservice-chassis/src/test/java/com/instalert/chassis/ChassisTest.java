package com.instalert.chassis;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class ChassisTest {
  @Test
  void composesOwnerAndAdministratorPolicies() {
    var rule = Policies.ownerOrAdmin(7);
    assertTrue(rule.isSatisfiedBy(new Actor("owner", 7, Set.of("ROLE_USER"))));
    assertTrue(rule.isSatisfiedBy(new Actor("admin", 8, Set.of("ROLE_ADMIN"))));
    assertFalse(rule.isSatisfiedBy(new Actor("other", 8, Set.of("ROLE_USER"))));
    assertFalse(rule.isSatisfiedBy(null));
  }

  @Test
  void andCompositionRequiresBothRules() {
    var rule = Policies.owner(7).and(Policies.role("ROLE_ADMIN"));
    assertFalse(rule.isSatisfiedBy(new Actor("owner", 7, Set.of("ROLE_USER"))));
    assertTrue(rule.isSatisfiedBy(new Actor("admin", 7, Set.of("ROLE_ADMIN"))));
  }

  @Test
  void actorRolesCannotBeChangedByTheCaller() {
    var roles = new HashSet<>(Set.of("ROLE_USER"));
    var actor = new Actor("a", 1, roles);
    roles.add("ROLE_ADMIN");
    assertFalse(actor.roles().contains("ROLE_ADMIN"));
    assertThrows(UnsupportedOperationException.class, () -> actor.roles().add("ROLE_ADMIN"));
  }

  @Test
  void opensAndDoesNotInvokeDependencyUntilCooldown() throws Exception {
    var now = new AtomicLong();
    var breaker = new CircuitBreaker(2, Duration.ofNanos(10), now::get);
    for (int i = 0; i < 2; i++)
      assertThrows(
          IllegalStateException.class,
          () ->
              breaker.execute(
                  () -> {
                    throw new IllegalStateException();
                  },
                  e -> true));
    assertEquals(CircuitBreaker.State.OPEN, breaker.state());
    assertThrows(
        CircuitBreaker.OpenCircuitException.class,
        () -> breaker.execute(() -> fail("Dependency must not run"), e -> true));
    now.set(10);
    assertEquals("ok", breaker.execute(() -> "ok", e -> true));
    assertEquals(CircuitBreaker.State.CLOSED, breaker.state());
  }

  @Test
  void nonTransientRejectionsDoNotOpenTheCircuit() {
    var breaker = new CircuitBreaker(1, Duration.ofSeconds(1));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            breaker.execute(
                () -> {
                  throw new IllegalArgumentException();
                },
                e -> false));
    assertEquals(CircuitBreaker.State.CLOSED, breaker.state());
  }

  @Test
  void successfulCallResetsConsecutiveFailureCount() throws Exception {
    var breaker = new CircuitBreaker(2, Duration.ofSeconds(1));
    assertThrows(
        Exception.class,
        () ->
            breaker.execute(
                () -> {
                  throw new Exception();
                },
                e -> true));
    breaker.execute(() -> true, e -> true);
    assertThrows(
        Exception.class,
        () ->
            breaker.execute(
                () -> {
                  throw new Exception();
                },
                e -> true));
    assertEquals(CircuitBreaker.State.CLOSED, breaker.state());
  }

  @Test
  void failedProbeReopensTheCircuit() {
    var now = new AtomicLong();
    var breaker = new CircuitBreaker(1, Duration.ofNanos(10), now::get);
    assertThrows(
        Exception.class,
        () ->
            breaker.execute(
                () -> {
                  throw new Exception();
                },
                e -> true));
    now.set(10);
    assertThrows(
        Exception.class,
        () ->
            breaker.execute(
                () -> {
                  throw new Exception();
                },
                e -> true));
    assertEquals(CircuitBreaker.State.OPEN, breaker.state());
  }

  @Test
  void halfOpenAllowsOnlyOneProbe() throws Exception {
    var now = new AtomicLong();
    var breaker = new CircuitBreaker(1, Duration.ofNanos(10), now::get);
    assertThrows(
        Exception.class,
        () ->
            breaker.execute(
                () -> {
                  throw new Exception();
                },
                e -> true));
    now.set(10);
    var entered = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    try (var pool = Executors.newSingleThreadExecutor()) {
      var result =
          pool.submit(
              () ->
                  breaker.execute(
                      () -> {
                        entered.countDown();
                        release.await(3, TimeUnit.SECONDS);
                        return true;
                      },
                      e -> true));
      assertTrue(entered.await(3, TimeUnit.SECONDS));
      try {
        assertThrows(
            CircuitBreaker.OpenCircuitException.class,
            () -> breaker.execute(() -> false, e -> true));
      } finally {
        release.countDown();
      }
      assertTrue(result.get(3, TimeUnit.SECONDS));
    }
  }

  @Test
  void bulkheadRejectsConcurrentCallsWithoutQueuing() throws Exception {
    var bulkhead = new Bulkhead(1);
    var entered = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    try (var pool = Executors.newSingleThreadExecutor()) {
      var result =
          pool.submit(
              () ->
                  bulkhead.execute(
                      () -> {
                        entered.countDown();
                        release.await(3, TimeUnit.SECONDS);
                        return true;
                      }));
      assertTrue(entered.await(3, TimeUnit.SECONDS));
      try {
        assertThrows(Bulkhead.FullException.class, () -> bulkhead.execute(() -> false));
      } finally {
        release.countDown();
      }
      assertTrue(result.get(3, TimeUnit.SECONDS));
      assertTrue(bulkhead.execute(() -> true));
    }
  }

  @Test
  void bulkheadReleasesSlotsAfterFailure() throws Exception {
    var bulkhead = new Bulkhead(1);
    assertThrows(
        Exception.class,
        () ->
            bulkhead.execute(
                () -> {
                  throw new Exception();
                }));
    assertEquals(4, bulkhead.execute(() -> 4));
  }

  @Test
  void facadePreservesTheOriginalFailureAndNeverRetries() {
    var executor = new ResilientExecutor(1, Duration.ofSeconds(1), 1);
    var calls = new AtomicLong();
    var failure = new Exception("original");
    assertSame(
        failure,
        assertThrows(
            Exception.class,
            () ->
                executor.execute(
                    () -> {
                      calls.incrementAndGet();
                      throw failure;
                    },
                    e -> true)));
    assertEquals(1, calls.get());
    assertEquals(CircuitBreaker.State.OPEN, executor.state());
  }

  @Test
  void rejectsInvalidRuntimeConfiguration() {
    assertThrows(
        IllegalArgumentException.class, () -> new CircuitBreaker(0, Duration.ofSeconds(1)));
    assertThrows(IllegalArgumentException.class, () -> new CircuitBreaker(1, Duration.ZERO));
    assertThrows(IllegalArgumentException.class, () -> new Bulkhead(0));
  }
}
