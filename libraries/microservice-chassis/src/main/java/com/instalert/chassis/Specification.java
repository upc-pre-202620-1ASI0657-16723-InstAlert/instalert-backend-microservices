package com.instalert.chassis;

import java.util.Objects;

/** Specification; AND/OR nodes form a Composite without framework dependencies. */
@FunctionalInterface
public interface Specification<T> {
  boolean isSatisfiedBy(T candidate);

  default Specification<T> and(Specification<T> other) {
    return new And<>(this, Objects.requireNonNull(other));
  }

  default Specification<T> or(Specification<T> other) {
    return new Or<>(this, Objects.requireNonNull(other));
  }

  record And<T>(Specification<T> left, Specification<T> right) implements Specification<T> {
    public boolean isSatisfiedBy(T value) {
      return left.isSatisfiedBy(value) && right.isSatisfiedBy(value);
    }
  }

  record Or<T>(Specification<T> left, Specification<T> right) implements Specification<T> {
    public boolean isSatisfiedBy(T value) {
      return left.isSatisfiedBy(value) || right.isSatisfiedBy(value);
    }
  }
}
