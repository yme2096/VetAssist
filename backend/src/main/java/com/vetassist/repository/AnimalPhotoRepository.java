package com.vetassist.repository;
import com.vetassist.entity.AnimalPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AnimalPhotoRepository extends JpaRepository<AnimalPhoto,Long> {}
