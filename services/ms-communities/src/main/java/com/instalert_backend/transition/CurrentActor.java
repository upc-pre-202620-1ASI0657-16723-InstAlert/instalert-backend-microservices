package com.instalert_backend.transition;

import com.instalert.chassis.Actor;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Adapter: the application receives an immutable actor, not a SecurityContext. */
@Component
public class CurrentActor {
  public Actor get() {
    var p = ReferenceAuthorization.current();
    return new Actor(p.accountId(), p.referenceId(), Set.copyOf(p.roles()));
  }
}
