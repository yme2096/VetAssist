package com.vetassist.controller;

import com.vetassist.entity.*;
import com.vetassist.repository.AppUserRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class) class VetControllerTest {
 @Mock AppUserRepository users; VetController controller;
 @BeforeEach void setup(){controller=new VetController(users,50);}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 @Test void publicDirectoryQueriesOnlyVerifiedActiveConsentedDoctors(){when(users.findAllByRoleAndActiveTrueAndVerificationStatusAndContactSharingConsentedTrueAndClinicLatitudeIsNotNullAndClinicLongitudeIsNotNull(UserRole.VETERINARIAN,"VERIFIED")).thenReturn(List.of(vet(true)));var results=controller.nearby(17.385,78.4867,50.0);assertEquals(1,results.size());assertEquals("+911234567890",results.get(0).get("phone"));verify(users).findAllByRoleAndActiveTrueAndVerificationStatusAndContactSharingConsentedTrueAndClinicLatitudeIsNotNullAndClinicLongitudeIsNotNull(UserRole.VETERINARIAN,"VERIFIED");verify(users,never()).findAll();}
 @Test void discoveryDoesNotExposeProfileContactForNonConsentingClinics(){when(users.findAllByRoleAndActiveTrueAndVerificationStatusAndContactSharingConsentedTrueAndClinicLatitudeIsNotNullAndClinicLongitudeIsNotNull(UserRole.VETERINARIAN,"VERIFIED")).thenReturn(List.of());assertTrue(controller.nearby(0,0,50.0).isEmpty());}
 @Test void vetCanRevokePublicContactSharing(){AppUser doctor=vet(true);SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("vet@example.test","",List.of()));when(users.findByEmail("vet@example.test")).thenReturn(Optional.of(doctor));when(users.save(any())).thenAnswer(i->i.getArgument(0));var result=controller.updateProfile(new VetController.ProfileUpdate("+911234567890","Clinic","Road",false,17.0,78.0));assertEquals(false,result.get("contactSharingConsented"));assertFalse(doctor.contactSharingConsented);assertNotNull(doctor.contactSharingUpdatedAt);}
 @Test void consentRequiresPhoneAndClinicAddress(){AppUser doctor=vet(true);doctor.phone=null;SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("vet@example.test","",List.of()));when(users.findByEmail("vet@example.test")).thenReturn(Optional.of(doctor));assertThrows(IllegalArgumentException.class,()->controller.updateProfile(new VetController.ProfileUpdate(null,null,null,true,null,null)));}
 @Test void rejectsOutOfRangeSearchCoordinates(){assertThrows(IllegalArgumentException.class,()->controller.nearby(91,0,25.0));}
 private static AppUser vet(boolean consent){AppUser v=new AppUser();v.id=4L;v.fullName="Dr Vet";v.email="vet@example.test";v.role=UserRole.VETERINARIAN;v.active=true;v.verificationStatus="VERIFIED";v.contactSharingConsented=consent;v.phone="+911234567890";v.practiceAddress="Clinic Road";v.clinicLatitude=17.385;v.clinicLongitude=78.4867;return v;}
}
