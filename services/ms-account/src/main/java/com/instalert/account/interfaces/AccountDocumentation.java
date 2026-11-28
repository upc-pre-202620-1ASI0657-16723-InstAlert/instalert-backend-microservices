package com.instalert.account.interfaces;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.*;
@RestController
public class AccountDocumentation {
 @GetMapping(value="/v3/api-docs",produces="application/json")
 public String specification() throws java.io.IOException {
  try(var input=new ClassPathResource("openapi.json").getInputStream()){return new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}
 }
}
