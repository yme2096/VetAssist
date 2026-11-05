package com.vetassist.repository;import com.vetassist.entity.UserNotification;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface UserNotificationRepository extends JpaRepository<UserNotification,Long>{List<UserNotification> findAllByUser_IdOrderByCreatedAtDesc(Long userId);boolean existsByUser_IdAndCareRecord_Id(Long userId,Long careRecordId);}
