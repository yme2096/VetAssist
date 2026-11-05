package com.vetassist.service;

import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.time.Instant;
import java.util.*;

@Service public class VetVerificationService {
 private final AppUserRepository users; private final VetCredentialRepository docs;private final GeocodingService geocoding;private final AdminAuditLogRepository audit;private final CredentialFileScanner scanner;
 public VetVerificationService(AppUserRepository users,VetCredentialRepository docs,GeocodingService geocoding,AdminAuditLogRepository audit,CredentialFileScanner scanner){this.users=users;this.docs=docs;this.geocoding=geocoding;this.audit=audit;this.scanner=scanner;}
 private AppUser current(){String email=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();return users.findByEmail(email).orElseThrow();}
 @Transactional public Map<String,Object> submit(String license,String address,MultipartFile file)throws IOException{
  AppUser vet=current();if(vet.role!=UserRole.VETERINARIAN)throw new org.springframework.security.access.AccessDeniedException("Veterinarian account required");
  if(license==null||license.isBlank()||address==null||address.isBlank())throw new IllegalArgumentException("License number and practice address are required");
  if(file==null||file.isEmpty()||file.getSize()>8*1024*1024)throw new IllegalArgumentException("Upload a credential document smaller than 8 MB");
  byte[] data=file.getBytes();scanner.scan(data);String name=Optional.ofNullable(file.getOriginalFilename()).orElse("credential").replaceAll("[^A-Za-z0-9._-]","_");String ext=name.toLowerCase(Locale.ROOT);String type;
  if(ext.endsWith(".pdf")&&data.length>=5&&new String(data,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-"))type="application/pdf";
  else if(ext.endsWith(".jpg")||ext.endsWith(".jpeg")){if(data.length<3||(data[0]&255)!=255||(data[1]&255)!=216||(data[2]&255)!=255)throw new IllegalArgumentException("Credential file contents do not match a JPEG image");type="image/jpeg";}
  else if(ext.endsWith(".png")){if(data.length<8||data[0]!=(byte)137||data[1]!=80||data[2]!=78||data[3]!=71)throw new IllegalArgumentException("Credential file contents do not match a PNG image");type="image/png";}
  else throw new IllegalArgumentException("Only PDF, JPEG, and PNG credential files are accepted");
  VetCredential doc=docs.findByVeterinarian_Id(vet.id).orElseGet(VetCredential::new);doc.veterinarian=vet;doc.documentName=name;doc.contentType=type;doc.documentData=data;doc.submittedAt=Instant.now();doc.reviewedAt=null;doc.reviewNote=null;docs.save(doc);
  vet.professionalLicense=license.trim();vet.practiceAddress=address.trim();vet.verificationStatus="PENDING";users.save(vet);return status(vet);
 }
 @Transactional(readOnly=true) public Map<String,Object> myStatus(){return status(current());}
 public List<Map<String,Object>> pending(){return users.findAll().stream().filter(u->u.role==UserRole.VETERINARIAN).map(u->{Map<String,Object> m=status(u);m.put("hasCredential",docs.findByVeterinarian_Id(u.id).isPresent());return m;}).toList();}
 @Transactional public Map<String,Object> decide(Long id,boolean approve,String note){AppUser actor=current();if(actor.role!=UserRole.ADMIN)throw new org.springframework.security.access.AccessDeniedException("Administrator required");AppUser vet=users.findById(id).orElseThrow(()->new NoSuchElementException("Veterinarian not found"));if(vet.role!=UserRole.VETERINARIAN)throw new IllegalArgumentException("User is not a veterinarian");if(docs.findByVeterinarian_Id(id).isEmpty())throw new IllegalArgumentException("No credential document was submitted");vet.verificationStatus=approve?"VERIFIED":"REJECTED";if(approve){GeocodingService.Coordinates coordinates=geocoding.geocode(vet.practiceAddress).orElse(null);vet.clinicLatitude=coordinates==null?null:coordinates.latitude();vet.clinicLongitude=coordinates==null?null:coordinates.longitude();}users.save(vet);VetCredential d=docs.findByVeterinarian_Id(id).orElseThrow();d.reviewedAt=Instant.now();d.reviewNote=note==null?null:note.substring(0,Math.min(note.length(),1000));docs.save(d);AdminAuditLog log=new AdminAuditLog();log.actor=actor;log.action=approve?"VETERINARIAN_VERIFIED":"VETERINARIAN_REJECTED";log.targetType="VETERINARIAN";log.targetId=id;log.details=d.reviewNote;audit.save(log);return status(vet);}
 public VetCredential document(Long id){return docs.findByVeterinarian_Id(id).orElseThrow(()->new NoSuchElementException("Credential not found"));}
 private Map<String,Object> status(AppUser u){Map<String,Object> m=new LinkedHashMap<>();m.put("id",u.id);m.put("fullName",u.fullName);m.put("email",u.email);m.put("phone",u.phone);m.put("verificationStatus",u.verificationStatus);m.put("professionalLicense",u.professionalLicense);m.put("practiceAddress",u.practiceAddress);return m;}
}
