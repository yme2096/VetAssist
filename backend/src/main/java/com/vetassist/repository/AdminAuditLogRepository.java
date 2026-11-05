package com.vetassist.repository;import com.vetassist.entity.AdminAuditLog;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog,Long>{List<AdminAuditLog> findTop100ByOrderByCreatedAtDesc();}
