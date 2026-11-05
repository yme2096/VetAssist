package com.vetassist.controller;
import com.vetassist.service.KnowledgeSourceService;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api") public class KnowledgeSourceController{
 private final KnowledgeSourceService service;public KnowledgeSourceController(KnowledgeSourceService service){this.service=service;}
 @PostMapping("/admin/knowledge-sources") public Map<String,Object> submit(@RequestBody SourceRequest r){return service.submit(r.title(),r.species(),r.topicTags(),r.sourceUrl(),r.content());}
 @GetMapping("/admin/knowledge-sources") public List<Map<String,Object>> list(){return service.adminList();}
 @GetMapping("/veterinarian/knowledge-sources/pending") public List<Map<String,Object>> pending(){return service.reviewQueue();}
 @PostMapping("/veterinarian/knowledge-sources/{id}/review") public Map<String,Object> review(@PathVariable Long id,@RequestBody ReviewRequest r){return service.review(id,r.approve(),r.note());}
 public record SourceRequest(String title,String species,String topicTags,String sourceUrl,String content){}
 public record ReviewRequest(boolean approve,String note){}
}
