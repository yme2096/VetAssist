package com.vetassist.controller;
import com.vetassist.service.PrescriptionService;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/animals") @org.springframework.security.access.prepost.PreAuthorize("hasRole('FARMER')") public class AnimalMedicalHistoryController{
 private final PrescriptionService prescriptions;public AnimalMedicalHistoryController(PrescriptionService prescriptions){this.prescriptions=prescriptions;}
 @GetMapping("/{animalId}/medical-history") public List<Map<String,Object>> history(@PathVariable Long animalId){return prescriptions.animalHistory(animalId);}
}
