package com.vetassist.repository;
import com.vetassist.entity.AnimalPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AnimalPhotoRepository extends JpaRepository<AnimalPhoto,Long> {
 @org.springframework.data.jpa.repository.Query("select p.id from AnimalPhoto p where p.animal.owner.id=:owner")
 java.util.List<Long> idsForOwner(@org.springframework.data.repository.query.Param("owner") Long owner);
}
