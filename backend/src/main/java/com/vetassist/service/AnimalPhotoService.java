package com.vetassist.service;
import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.time.Instant;
import java.util.*;

@Service public class AnimalPhotoService {
 private final AnimalRepository animals;
 private final AnimalPhotoRepository photos;
 private final AppUserRepository users;
 private final CredentialFileScanner scanner;
 public AnimalPhotoService(AnimalRepository animals,AnimalPhotoRepository photos,AppUserRepository users,CredentialFileScanner scanner){
  this.animals=animals;this.photos=photos;this.users=users;this.scanner=scanner;
 }
 private AppUser farmer(){
  String email=SecurityContextHolder.getContext().getAuthentication().getName();
  AppUser u=users.findByEmail(email).orElseThrow();
  if(u.role!=UserRole.FARMER)throw new org.springframework.security.access.AccessDeniedException("Farmer required");
  return u;
 }
 @Transactional(readOnly=true) public Map<String,Object> availability(){
  return Map.of("uploadEnabled",scanner.configuredForUploads(),"animalIds",photos.idsForOwner(farmer().id));
 }
 private Animal owned(Long id){
  return animals.findByIdAndOwner_Id(id,farmer().id).orElseThrow(()->new NoSuchElementException("Animal not found"));
 }
 // Decode and re-encode raster images to remove metadata and reject oversized images.
 static byte[] sanitize(byte[] input){
  if(input==null||input.length==0||input.length>2_000_000)throw new IllegalArgumentException("Photo must be at most 2 MB");
  boolean png=input.length>=8&&(input[0]&255)==137&&input[1]==80&&input[2]==78&&input[3]==71;
  boolean jpeg=input.length>=3&&(input[0]&255)==255&&(input[1]&255)==216&&(input[2]&255)==255;
  if(!png&&!jpeg)throw new IllegalArgumentException("Only JPEG or PNG photos are accepted");
  try(ImageInputStream stream=ImageIO.createImageInputStream(new ByteArrayInputStream(input))){
   Iterator<ImageReader> readers=ImageIO.getImageReaders(stream);
   if(!readers.hasNext())throw new IllegalArgumentException("Invalid image");
   ImageReader reader=readers.next();
   try{
    reader.setInput(stream,true,true);int w=reader.getWidth(0),h=reader.getHeight(0);
    if(w<1||h<1||(long)w*h>12_000_000)throw new IllegalArgumentException("Photo dimensions are too large");
    BufferedImage original=reader.read(0);
    double scale=Math.min(1,1600.0/Math.max(w,h));
    BufferedImage clean=new BufferedImage(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),BufferedImage.TYPE_INT_RGB);
    Graphics2D g=clean.createGraphics();
    try{g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.drawImage(original,0,0,clean.getWidth(),clean.getHeight(),null);}finally{g.dispose();}
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    if(!ImageIO.write(clean,"png",out))throw new IllegalArgumentException("Photo could not be processed");
    return out.toByteArray();
   }finally{reader.dispose();}
  }catch(IOException|RuntimeException e){throw new IllegalArgumentException("Photo could not be processed",e);}
 }
 public static final class ScanningUnavailable extends RuntimeException {}
 @Transactional public void save(Long id,byte[] input){
  Animal animal=owned(id);
  try{scanner.scan(input);}catch(IllegalStateException unavailable){throw new ScanningUnavailable();}
  byte[] clean=sanitize(input);
  AnimalPhoto photo=photos.findById(id).orElseGet(AnimalPhoto::new);
  photo.animal=animal;photo.imageData=clean;photo.updatedAt=Instant.now();photos.save(photo);
 }
 @Transactional(readOnly=true) public byte[] get(Long id){owned(id);return photos.findById(id).orElseThrow(()->new NoSuchElementException("Photo not found")).imageData;}
 @Transactional public void delete(Long id){owned(id);photos.deleteById(id);}
}
