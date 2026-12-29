package com.vetassist.controller;
import com.vetassist.service.ClinicalReviewService;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/clinical-review")
public class ClinicalReviewController {
    private final ClinicalReviewService service;
    public ClinicalReviewController(ClinicalReviewService service) { this.service=service; }
    @GetMapping("/education-drafts") public List<Map<String,Object>> educationDrafts() { return service.educationDrafts(); }
    @GetMapping("/bloat-template") public Map<String,Object> bloatTemplate() { return service.bloatTemplate(); }
    @GetMapping public List<Map<String,Object>> list() { return service.list(); }
    @PostMapping public Map<String,Object> submit(@RequestBody ClinicalReviewService.Draft draft) { return service.submit(draft); }
    @PostMapping("/{id}/corrections") public Map<String,Object> correct(@PathVariable Long id,@RequestBody ClinicalReviewService.Draft draft) { return service.correct(id,draft); }
    public record Decision(boolean approve,String note,String language) {}
    @PostMapping("/{id}/withdraw") public Map<String,Object> withdraw(@PathVariable Long id,@RequestBody Decision d) { return service.withdraw(id,d.note()); }
    @PostMapping("/{id}/review") public Map<String,Object> review(@PathVariable Long id,@RequestBody Decision d) { return service.decide(id,d.approve(),d.note(),d.language()); }
}
