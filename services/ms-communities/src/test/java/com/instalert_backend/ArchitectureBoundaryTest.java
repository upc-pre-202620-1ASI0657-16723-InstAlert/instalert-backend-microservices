package com.instalert_backend;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import org.junit.jupiter.api.Test;

class ArchitectureBoundaryTest {
  @Test
  void domainDoesNotDependOnFrameworkOrTransport() throws Exception {
    try (var paths =
        Files.walk(Path.of("src/main/java/com/instalert_backend/communities/domain"))) {
      for (var p : paths.filter(x -> x.toString().endsWith(".java")).toList()) {
        String code = Files.readString(p);
        for (String forbidden :
            new String[] {
              "import org.springframework",
              "import jakarta.persistence",
              "import java.sql",
              "import org.springframework.web"
            }) assertFalse(code.contains(forbidden), p + " violates domain boundary: " + forbidden);
      }
    }
  }

  @Test
  void restControllersDoNotOwnSql() throws Exception {
    try (var paths =
        Files.walk(Path.of("src/main/java/com/instalert_backend/communities/interfaces/rest"))) {
      for (var p : paths.filter(x -> x.toString().endsWith("Controller.java")).toList())
        assertFalse(Files.readString(p).contains("JdbcTemplate"), p + " must delegate persistence");
    }
  }
}
