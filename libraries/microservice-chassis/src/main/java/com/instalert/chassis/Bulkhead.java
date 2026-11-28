package com.instalert.chassis;

import java.util.concurrent.Callable;
import java.util.concurrent.Semaphore;

/** Bounds concurrent dependency calls without blocking a request thread in a queue. */
public final class Bulkhead {
  public static final class FullException extends RuntimeException {
    public FullException() {
      super("Dependency concurrency limit reached");
    }
  }

  private final Semaphore slots;

  public Bulkhead(int maximum) {
    if (maximum < 1) throw new IllegalArgumentException("Positive concurrency required");
    slots = new Semaphore(maximum);
  }

  public <T> T execute(Callable<T> action) throws Exception {
    if (!slots.tryAcquire()) throw new FullException();
    try {
      return action.call();
    } finally {
      slots.release();
    }
  }
}
