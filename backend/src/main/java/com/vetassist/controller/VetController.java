package com.vetassist.controller;

import com.vetassist.entity.*;
import com.vetassist.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;

@RestController @RequestMapping("/api/vets") public class VetController {
 private final AppUserRepository users; private final double defaultRadiusKm;
 public VetController(AppUserRepository users,@Value("${vetassist.maps-radius-km:50}") double defaultRadiusKm){this.users=users;this.defaultRadiusKm=defaultRadiusKm;}

 @GetMapping("/verified") public List<Map<String,Object>> verified(){
  return users.findAllByRoleAndActiveTrueAndVerificationStatusAndContactSharingConsentedTrueAndClinicLatitudeIsNotNullAndClinicLongitudeIsNotNull(UserRole.VETERINARIAN,"VERIFIED").stream().filter(v->v.phone!=null&&!v.phone.isBlank()&&v.practiceAddress!=null&&!v.practiceAddress.isBlank()).map(v->{Map<String,Object> m=publicProfile(v);m.put("locationAvailable",true);return m;}).toList();
 }
 @GetMapping("/nearby") public List<Map<String,Object>> nearby(@RequestParam double lat,@RequestParam double lng,@RequestParam(required=false) Double radiusKm){
  validateCoordinates(lat,lng);double radius=radiusKm==null?defaultRadiusKm:radiusKm;if(!Double.isFinite(radius)||radius<1||radius>250)throw new IllegalArgumentException("Search radius must be between 1 and 250 km");
  return users.findAllByRoleAndActiveTrueAndVerificationStatusAndContactSharingConsentedTrueAndClinicLatitudeIsNotNullAndClinicLongitudeIsNotNull(UserRole.VETERINARIAN,"VERIFIED").stream().filter(v->v.phone!=null&&!v.phone.isBlank()&&v.practiceAddress!=null&&!v.practiceAddress.isBlank()).map(v->new VetDistance(v,distanceKm(lat,lng,v.clinicLatitude,v.clinicLongitude))).filter(x->x.distance()<=radius).sorted(Comparator.comparingDouble(VetDistance::distance)).map(x->{Map<String,Object> m=publicProfile(x.vet());m.put("latitude",x.vet().clinicLatitude);m.put("longitude",x.vet().clinicLongitude);m.put("distanceKm",Math.round(x.distance()*10.0)/10.0);m.put("distanceType","STRAIGHT_LINE");m.put("mapsUrl","https://www.google.com/maps/dir/?api=1&destination="+x.vet().clinicLatitude+","+x.vet().clinicLongitude);return m;}).toList();
 }
 @GetMapping("/profile") @PreAuthorize("hasRole('VETERINARIAN')") public Map<String,Object> profile(){return ownProfile(current());}
 @PutMapping("/profile") @PreAuthorize("hasRole('VETERINARIAN')") public Map<String,Object> updateProfile(@RequestBody ProfileUpdate body){
  if(body==null)throw new IllegalArgumentException("Profile details are required");AppUser vet=current();
  String phone=trim(body.phone()),address=trim(body.practiceAddress()),clinic=trim(body.clinicName());
  if(phone!=null&&phone.length()>30)throw new IllegalArgumentException("Phone number must be 30 characters or fewer");
  if(address!=null&&address.length()>120)throw new IllegalArgumentException("Clinic address must be 120 characters or fewer");
  if(clinic!=null&&clinic.length()>160)throw new IllegalArgumentException("Clinic name must be 160 characters or fewer");
  if(Boolean.TRUE.equals(body.contactSharingConsented())&&(phone==null||phone.isBlank()||address==null||address.isBlank()))throw new IllegalArgumentException("A phone number and clinic address are required before sharing contact details");
  if(body.latitude()!=null||body.longitude()!=null){if(body.latitude()==null||body.longitude()==null)throw new IllegalArgumentException("Enter both latitude and longitude");validateCoordinates(body.latitude(),body.longitude());vet.clinicLatitude=body.latitude();vet.clinicLongitude=body.longitude();}
  vet.phone=phone;vet.practiceAddress=address;vet.clinicName=clinic;vet.contactSharingConsented=Boolean.TRUE.equals(body.contactSharingConsented());vet.contactSharingUpdatedAt=Instant.now();users.save(vet);return ownProfile(vet);
 }
 private AppUser current(){String email=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();return users.findByEmail(email).orElseThrow(()->new NoSuchElementException("User not found"));}
 private Map<String,Object> ownProfile(AppUser v){Map<String,Object> m=new LinkedHashMap<>();m.put("clinicName",v.clinicName);m.put("phone",v.phone);m.put("practiceAddress",v.practiceAddress);m.put("latitude",v.clinicLatitude);m.put("longitude",v.clinicLongitude);m.put("contactSharingConsented",v.contactSharingConsented);m.put("verificationStatus",v.verificationStatus);return m;}
 private Map<String,Object> publicProfile(AppUser v){Map<String,Object> m=new LinkedHashMap<>();m.put("name",v.fullName);m.put("clinicName",v.clinicName);m.put("address",v.practiceAddress);m.put("phone",v.phone);m.put("verified",true);m.put("availableForConsultations",v.availableForConsultations);return m;}
 private static String trim(String s){return s==null||s.isBlank()?null:s.trim();}
 private static void validateCoordinates(double lat,double lng){if(!Double.isFinite(lat)||lat < -90||lat>90||!Double.isFinite(lng)||lng < -180||lng>180)throw new IllegalArgumentException("Valid latitude and longitude are required");}
 private record VetDistance(AppUser vet,double distance){}
 public record ProfileUpdate(String phone,String clinicName,String practiceAddress,Boolean contactSharingConsented,Double latitude,Double longitude){}
 public static double distanceKm(double lat1,double lon1,double lat2,double lon2){double r=6371.0088,dLat=Math.toRadians(lat2-lat1),dLon=Math.toRadians(lon2-lon1);double a=Math.sin(dLat/2)*Math.sin(dLat/2)+Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))*Math.sin(dLon/2)*Math.sin(dLon/2);return 2*r*Math.atan2(Math.sqrt(a),Math.sqrt(1-a));}
}
