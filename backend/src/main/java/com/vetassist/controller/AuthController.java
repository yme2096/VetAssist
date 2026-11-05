package com.vetassist.controller;
import com.vetassist.dto.*;import com.vetassist.entity.UserRole;import com.vetassist.repository.AppUserRepository;import com.vetassist.service.AuthService;
import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.security.core.Authentication;import org.springframework.web.bind.annotation.*;import java.util.Map;
@RestController @RequestMapping("/api/auth") public class AuthController {
 private final AuthService auth;private final AppUserRepository users;public AuthController(AuthService a,AppUserRepository u){auth=a;users=u;}
 @PostMapping("/register/farmer") public ResponseEntity<?> farmer(@Valid @RequestBody RegisterRequest r){try{return ResponseEntity.status(201).body(auth.register(r,UserRole.FARMER));}catch(IllegalArgumentException e){return ResponseEntity.status(409).body(Map.of("message",e.getMessage()));}}
 @PostMapping("/register/veterinarian") public ResponseEntity<?> veterinarian(@Valid @RequestBody RegisterRequest r){try{return ResponseEntity.status(201).body(auth.register(r,UserRole.VETERINARIAN));}catch(IllegalArgumentException e){return ResponseEntity.status(409).body(Map.of("message",e.getMessage()));}}
 @PostMapping("/login") public ResponseEntity<?> login(@Valid @RequestBody LoginRequest r){try{return ResponseEntity.ok(auth.login(r));}catch(IllegalArgumentException e){return ResponseEntity.status(401).body(Map.of("message",e.getMessage()));}}
 @PostMapping("/refresh") public ResponseEntity<?> refresh(@RequestBody Map<String,String> r){try{return ResponseEntity.ok(auth.refresh(r.get("refreshToken")));}catch(IllegalArgumentException e){return ResponseEntity.status(401).body(Map.of("message","Refresh session is invalid or expired"));}}
 @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT) public void logout(@RequestBody(required=false) Map<String,String> r){auth.logout(r==null?null:r.get("refreshToken"));}
 @GetMapping("/me") public AuthResponse.UserInfo me(Authentication a){var u=users.findByEmail(a.getName()).orElseThrow();return new AuthResponse.UserInfo(u.id,u.fullName,u.email,u.phone,u.role);}
}
