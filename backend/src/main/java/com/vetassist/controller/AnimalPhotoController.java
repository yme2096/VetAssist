package com.vetassist.controller;
import com.vetassist.service.AnimalPhotoService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

@RestController @RequestMapping("/api/animals/{id}/photo")
@org.springframework.security.access.prepost.PreAuthorize("hasRole('FARMER')")
public class AnimalPhotoController {
 private final AnimalPhotoService service;
 public AnimalPhotoController(AnimalPhotoService service){this.service=service;}
 @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.NO_CONTENT)
 public void upload(@PathVariable Long id,@RequestPart("file") MultipartFile file)throws IOException{
  if(file.getSize()>2_000_000)throw new IllegalArgumentException("Photo must be at most 2 MB");
  service.save(id,file.getBytes());
 }
 @GetMapping public ResponseEntity<byte[]> get(@PathVariable Long id){
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG).body(service.get(id));
 }
 @DeleteMapping @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id){service.delete(id);}
}
