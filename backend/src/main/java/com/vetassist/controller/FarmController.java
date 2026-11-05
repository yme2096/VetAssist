package com.vetassist.controller;
import com.vetassist.dto.*;import com.vetassist.service.FarmService;import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/farms") @PreAuthorize("hasRole('FARMER')")
public class FarmController {
 private final FarmService service;public FarmController(FarmService s){service=s;}
 @GetMapping public ResponseEntity<FarmResponse> get(){return service.get().map(f->ResponseEntity.ok(FarmResponse.from(f))).orElseGet(()->ResponseEntity.notFound().build());}
 @PutMapping public FarmResponse save(@Valid @RequestBody FarmRequest request){return FarmResponse.from(service.save(request));}
}
