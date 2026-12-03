package com.vetassist.repository;
import com.vetassist.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface AppUserRepository extends JpaRepository<AppUser,Long> { Optional<AppUser> findByEmail(String email); boolean existsByEmail(String email); long countByRole(com.vetassist.entity.UserRole role);long countByRoleAndVerificationStatus(com.vetassist.entity.UserRole role,String status); java.util.List<AppUser> findAllByRoleAndActiveTrueAndVerificationStatusAndClinicLatitudeIsNotNullAndClinicLongitudeIsNotNull(com.vetassist.entity.UserRole role,String status); java.util.List<AppUser> findAllByRoleAndActiveTrueAndVerificationStatusAndContactSharingConsentedTrueAndClinicLatitudeIsNotNullAndClinicLongitudeIsNotNull(com.vetassist.entity.UserRole role,String status); }
