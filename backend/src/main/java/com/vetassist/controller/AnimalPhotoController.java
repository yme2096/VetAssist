package com.vetassist.controller;
import com.vetassist.service.AnimalPhotoService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

@RestController @RequestMapping("/api/animals")
@org.springframework.security.access.prepost.PreAuthorize("hasRole('FARMER')")
public class AnimalPhotoController {
 private final AnimalPhotoService service;
 public AnimalPhotoController(AnimalPhotoService service){this.service=service;}
 @GetMapping("/photo-availability") public java.util.Map<String,Object> availability(){return service.availability();}
 @ExceptionHandler(AnimalPhotoService.ScanningUnavailable.class)
 public ResponseEntity<java.util.Map<String,String>> unavailable(){
  return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(java.util.Map.of("message","Photo scanning is unavailable. The file was not stored."));
 }
 @PostMapping(path="/{id}/photo",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.NO_CONTENT)
 public void upload(@PathVariable Long id,@RequestPart("file") MultipartFile file)throws IOException{
  if(file.getSize()>2_000_000)throw new IllegalArgumentException("Photo must be at most 2 MB");
  service.save(id,file.getBytes());
 }
 @GetMapping("/{id}/photo") public ResponseEntity<byte[]> get(@PathVariable Long id){
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG).body(service.get(id));
 }
 @DeleteMapping("/{id}/photo") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id){service.delete(id);}
}
