package com.instalert.chassis;

import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/** Process-local circuit breaker. A half-open circuit permits exactly one probe. */
public final class CircuitBreaker {
  public enum State {
    CLOSED,
    OPEN,
    HALF_OPEN
  }

  public static final class OpenCircuitException extends RuntimeException {
    public OpenCircuitException() {
      super("Dependency circuit is open");
    }
  }

  private record Permit(long generation, boolean probe) {}

  private final int threshold;
  private final long cooldown;
  private final LongSupplier ticker;
  private State state = State.CLOSED;
  private int failures;
  private long openedAt, generation;
  private boolean probing;

  public CircuitBreaker(int threshold, Duration cooldown) {
    this(threshold, cooldown, System::nanoTime);
  }

  public CircuitBreaker(int threshold, Duration cooldown, LongSupplier ticker) {
    if (threshold < 1 || cooldown.isZero() || cooldown.isNegative())
      throw new IllegalArgumentException("Invalid circuit configuration");
    this.threshold = threshold;
    this.cooldown = cooldown.toNanos();
    this.ticker = ticker;
  }

  public synchronized State state() {
    return state;
  }

  private synchronized Permit enter() {
    if (state == State.OPEN) {
      if (ticker.getAsLong() - openedAt < cooldown) throw new OpenCircuitException();
      state = State.HALF_OPEN;
      generation++;
    }
    if (state == State.HALF_OPEN) {
      if (probing) throw new OpenCircuitException();
      probing = true;
    }
    return new Permit(generation, state == State.HALF_OPEN);
  }

  private synchronized void finish(Permit permit, boolean failed) {
    if (permit.generation() != generation) return;
    if (permit.probe()) {
      probing = false;
      if (failed) {
        state = State.OPEN;
        openedAt = ticker.getAsLong();
      } else {
        state = State.CLOSED;
        failures = 0;
      }
      generation++;
    } else if (state == State.CLOSED) {
      failures = failed ? failures + 1 : 0;
      if (failures >= threshold) {
        state = State.OPEN;
        openedAt = ticker.getAsLong();
        generation++;
      }
    }
  }

  public <T> T execute(Callable<T> action, Predicate<Exception> transientFailure) throws Exception {
    Permit permit = enter();
    try {
      T result = action.call();
      finish(permit, false);
      return result;
    } catch (Exception error) {
      finish(permit, transientFailure.test(error));
      throw error;
    }
  }
}
