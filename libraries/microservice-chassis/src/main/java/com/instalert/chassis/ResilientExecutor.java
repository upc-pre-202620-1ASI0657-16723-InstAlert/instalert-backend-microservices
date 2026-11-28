package com.instalert.chassis;

import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.function.Predicate;

/** Facade composing Circuit Breaker and Bulkhead; it never fabricates fallback data. */
public final class ResilientExecutor {
  private final CircuitBreaker circuit;
  private final Bulkhead bulkhead;

  public ResilientExecutor(int failures, Duration cooldown, int concurrency) {
    circuit = new CircuitBreaker(failures, cooldown);
    bulkhead = new Bulkhead(concurrency);
  }

  public <T> T execute(Callable<T> call, Predicate<Exception> transientFailure) throws Exception {
    return bulkhead.execute(() -> circuit.execute(call, transientFailure));
  }

  public CircuitBreaker.State state() {
    return circuit.state();
  }
}
