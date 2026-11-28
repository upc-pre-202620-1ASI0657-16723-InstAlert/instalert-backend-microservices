package com.instalert_backend.incidents.domain.model.valueobjects;

import static com.instalert.chassis.ApplicationFailure.Kind.INVALID;

import com.instalert.chassis.ApplicationFailure;
import java.nio.charset.StandardCharsets;
import java.util.*;

public record EvidenceContent(String name, String type, byte[] bytes) {
  public EvidenceContent {
    bytes = bytes.clone();
  }

  @Override
  public byte[] bytes() {
    return bytes.clone();
  }

  public static EvidenceContent validate(String filename, String declared, byte[] bytes) {
    ApplicationFailure.require(
        bytes != null && bytes.length > 0 && bytes.length <= 5 * 1024 * 1024,
        INVALID,
        "File must be at most 5 MB");
    String type;
    if (bytes.length >= 8
        && Arrays.equals(
            Arrays.copyOf(bytes, 8), new byte[] {(byte) 137, 80, 78, 71, 13, 10, 26, 10}))
      type = "image/png";
    else if (bytes.length >= 3
        && bytes[0] == (byte) 255
        && bytes[1] == (byte) 216
        && bytes[2] == (byte) 255) type = "image/jpeg";
    else if (bytes.length >= 5
        && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-"))
      type = "application/pdf";
    else throw new ApplicationFailure(INVALID, "Only PNG, JPEG and PDF content is accepted");
    ApplicationFailure.require(
        type.equals(declared), INVALID, "Content does not match declared type");
    String name = Objects.requireNonNullElse(filename, "evidence").replaceAll("[\\r\\n\\\\/]", "_");
    if (name.length() > 180) name = name.substring(name.length() - 180);
    return new EvidenceContent(name, type, bytes);
  }
}
