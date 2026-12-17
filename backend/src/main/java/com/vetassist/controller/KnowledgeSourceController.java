package com.vetassist.controller;
import com.vetassist.service.KnowledgeSourceService;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api") public class KnowledgeSourceController{
 private final KnowledgeSourceService service;public KnowledgeSourceController(KnowledgeSourceService service){this.service=service;}
 @PostMapping("/admin/knowledge-sources") public Map<String,Object> submit(@RequestBody SourceRequest r){return service.submit(r.title(),r.species(),r.topicTags(),r.sourceUrl(),r.content());}
 @PostMapping(value="/admin/knowledge-sources/document",consumes=org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE) public Map<String,Object> ingest(@RequestParam String title,@RequestParam(required=false) String species,@RequestParam String topicTags,@RequestParam String sourceUrl,@RequestPart org.springframework.web.multipart.MultipartFile file)throws java.io.IOException{if(file.getSize()>5_000_000)throw new IllegalArgumentException("Knowledge document must be 5 MB or smaller");String type=file.getContentType();byte[] bytes=file.getBytes();String filename=file.getOriginalFilename()==null?"document":file.getOriginalFilename();if(filename.toLowerCase(Locale.ROOT).endsWith(".pdf")&&(bytes.length<5||!new String(bytes,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")))throw new IllegalArgumentException("PDF signature is invalid");if(filename.toLowerCase(Locale.ROOT).endsWith(".txt")&&type!=null&&!type.toLowerCase(Locale.ROOT).startsWith("text/"))throw new IllegalArgumentException("Text file content type is invalid");return service.ingest(title,species,topicTags,sourceUrl,filename,type,bytes);}
 @GetMapping("/admin/knowledge-sources") public List<Map<String,Object>> list(){return service.adminList();}
 @GetMapping("/veterinarian/knowledge-sources/pending") public List<Map<String,Object>> pending(){return service.reviewQueue();}
 @GetMapping("/veterinarian/knowledge-sources/approved") public List<Map<String,Object>> approved(){return service.approved();}
 @PostMapping("/veterinarian/knowledge-sources/{id}/withdraw") public Map<String,Object> withdraw(@PathVariable Long id,@RequestBody ReviewRequest r){return service.withdraw(id,r.note());}
 @PostMapping("/veterinarian/knowledge-sources/{id}/review") public Map<String,Object> review(@PathVariable Long id,@RequestBody ReviewRequest r){return service.review(id,r.approve(),r.note());}
 public record SourceRequest(String title,String species,String topicTags,String sourceUrl,String content){}
 public record ReviewRequest(boolean approve,String note){}
}
