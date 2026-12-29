package com.vetassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.net.URI;
import java.util.*;

@Service
public class ClinicalReviewService {
    private final ClinicalReviewRepository records;
    private final AppUserRepository users;
    private final ObjectMapper json;
    @org.springframework.beans.factory.annotation.Autowired private RecommendationReviewService recommendations;
    public ClinicalReviewService(ClinicalReviewRepository records, AppUserRepository users, ObjectMapper json) {
        this.records=records; this.users=users; this.json=json;
    }
    private AppUser actor() {
        return users.findByEmail(SecurityContextHolder.getContext().getAuthentication().getName()).orElseThrow();
    }
    private AppUser vet() {
        AppUser u=actor();
        if(u.role!=UserRole.VETERINARIAN || !u.active || !"VERIFIED".equals(u.verificationStatus)
                || u.professionalLicense==null || u.professionalLicense.isBlank())
            throw new AccessDeniedException("Verified veterinarian with license required");
        return u;
    }
    private void staff() {
        AppUser u=actor();
        if(u.role==UserRole.ADMIN && u.active) return;
        vet();
    }
    public record Draft(String recordType,String topic,String species,String title,Map<String,Object> content) {}
    private String required(String value,int max) {
        if(value==null || value.isBlank() || value.length()>max) throw new IllegalArgumentException("Required field is missing or too long");
        return value.trim();
    }
    private void validate(Draft d) {
        if(d==null || d.recordType()==null || !Set.of("PROTOCOL","MEDICINE").contains(d.recordType())) throw new IllegalArgumentException("Invalid record type");
        required(d.topic(),80); required(d.species(),80); required(d.title(),200);
        if(d.content()==null) throw new IllegalArgumentException("Content required");
        Map<String,Object> c=d.content();
        if("PROTOCOL".equals(d.recordType())) {
            if(!Set.of("BREATHING","STANDING","COLLAPSE","BLEEDING","SEIZURE","POISONING","BLOAT","INJURY","WEAKNESS","ABNORMAL_BEHAVIOR","OUTBREAK","SUDDEN_DEATH").contains(d.topic().trim().toUpperCase(Locale.ROOT)))
                throw new IllegalArgumentException("Choose a supported emergency topic");
            RecommendationReviewService.validateProtocol(c);
            try { if(json.writeValueAsString(c).length()>80000) throw new IllegalArgumentException("Content too long"); }
            catch(com.fasterxml.jackson.core.JsonProcessingException e){throw new IllegalArgumentException("Invalid content");}
            return;
        }
        Object sources=c.get("sources");
        if(!(sources instanceof List<?> list) || list.isEmpty() || list.size()>10) throw new IllegalArgumentException("Source URLs required");
        for(Object source:list) {
            try { URI u=URI.create(required(Objects.toString(source,""),1000));
                if(!"https".equalsIgnoreCase(u.getScheme()) || u.getHost()==null) throw new IllegalArgumentException();
            } catch(Exception e) { throw new IllegalArgumentException("Use complete HTTPS source URLs"); }
        }
        List<String> fields="PROTOCOL".equals(d.recordType())
            ? List.of("instructionsEn","instructionsTe","contraindicationsEn","contraindicationsTe")
            : List.of("indications","contraindications","concentration","administrationRestrictions","milkWithdrawal","meatWithdrawal","labelReference");
        for(String f:fields) required(Objects.toString(c.get(f),""),4000);
        if("PROTOCOL".equals(d.recordType())) {
            String text=fields.stream().map(f->Objects.toString(c.get(f),"")).reduce("",(a,b)->a+" "+b).toLowerCase(Locale.ROOT);
            if(text.matches("(?s).*\\b(mg|mcg|ml|dosage|dose|antibiotic|injection|tablet)\\b.*")
                    || List.of("మోతాదు","ఇంజెక్షన్","యాంటీబయాటిక్").stream().anyMatch(text::contains))
                throw new IllegalArgumentException("Emergency protocols cannot include medicines or doses");
        }
        try { if(json.writeValueAsString(c).length()>30000) throw new IllegalArgumentException("Content too long"); }
        catch(com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalArgumentException("Invalid content"); }
    }
    private ClinicalReviewRecord make(Draft d, UUID series, int version, AppUser u) {
        validate(d);
        ClinicalReviewRecord r=new ClinicalReviewRecord();
        r.seriesId=series;r.version=version;r.recordType=d.recordType();r.topic=d.topic().toUpperCase(Locale.ROOT).trim();
        r.species=d.species().trim();r.title=d.title().trim();r.status="PENDING";r.submittedBy=u;r.submittedAt=Instant.now();
        try { r.contentJson=json.writeValueAsString(d.content()); } catch(Exception e) { throw new IllegalArgumentException("Invalid content"); }
        return records.save(r);
    }
    /** Review-only template. Reading it never creates or approves a record. */
    public Map<String,Object> bloatTemplate() {
        staff();
        try(var input=new org.springframework.core.io.ClassPathResource("clinical/bloat-cow-review.json").getInputStream()) {
            @SuppressWarnings("unchecked") Map<String,Object> template=json.readValue(input,Map.class);
            return template;
        } catch(java.io.IOException e) { throw new IllegalStateException("Review template unavailable",e); }
    }
    @Transactional public Map<String,Object> submit(Draft d) {
        staff();return view(make(d,UUID.randomUUID(),1,actor()));
    }
    @Transactional public Map<String,Object> correct(Long id,Draft d) {
        vet();
        validate(d);
        ClinicalReviewRecord r=records.lock(id).orElseThrow();
        if(!r.recordType.equals(d.recordType()) || !r.topic.equalsIgnoreCase(d.topic()) || !r.species.equalsIgnoreCase(d.species()))
            throw new IllegalArgumentException("A correction must retain type, topic and species");
        int version=records.findAllBySeriesIdOrderByVersionDesc(r.seriesId).getFirst().version+1;
        ClinicalReviewRecord corrected=make(d,r.seriesId,version,actor());
        corrected.correctedFrom=r;
        return view(records.save(corrected));
    }
    @Transactional public Map<String,Object> review(Long id,boolean approve,String note) {
        AppUser reviewer=vet();
        ClinicalReviewRecord r=records.lock(id).orElseThrow();
        if("PROTOCOL".equals(r.recordType)) throw new IllegalArgumentException("Use individual recommendation review and publication");
        if(!"PENDING".equals(r.status)) throw new IllegalArgumentException("Only pending versions can be reviewed");
        if(r.submittedBy.id.equals(reviewer.id)) throw new AccessDeniedException("A different veterinarian must review this version");
        required(note,1000);
        if(approve) {
            if(records.findAllBySeriesIdOrderByVersionDesc(r.seriesId).stream().anyMatch(v -> v.version > r.version && "APPROVED".equals(v.status)))
                throw new IllegalArgumentException("A newer version is already approved");
            for(ClinicalReviewRecord old:records.findAllBySeriesIdOrderByVersionDesc(r.seriesId)) {
                if("APPROVED".equals(old.status)) old.status="SUPERSEDED";
            }
        }
        r.status=approve?"APPROVED":"REJECTED";r.reviewedBy=reviewer;r.reviewedAt=Instant.now();
        r.reviewerLicense=reviewer.professionalLicense;r.reviewNote=note.trim();
        return view(records.save(r));
    }
    /** Legacy endpoint is reserved for medicine records. */
    @Transactional public Map<String,Object> decide(Long id,boolean approve,String note,String language) {
        return review(id,approve,note);
    }

    @Transactional public Map<String,Object> withdraw(Long id,String note) {
        AppUser reviewer=vet();required(note,1000);
        ClinicalReviewRecord r=records.lock(id).orElseThrow();
        if(!"APPROVED".equals(r.status)) throw new IllegalArgumentException("Only approved versions can be withdrawn");
        r.status="SUPERSEDED";r.withdrawnAt=Instant.now();r.withdrawnBy=reviewer;r.withdrawalNote=note.trim();
        return view(records.save(r));
    }
    /** Professional-only reference drafts. Never used by public retrieval or approval. */
    public List<Map<String,Object>> educationDrafts() {
        staff();
        try(var in=getClass().getResourceAsStream("/education-drafts.json")) {
            if(in==null) throw new IllegalStateException("Educational drafts unavailable");
            return json.readValue(in,new com.fasterxml.jackson.core.type.TypeReference<List<Map<String,Object>>>() {});
        } catch(java.io.IOException e) { throw new IllegalStateException("Educational drafts unavailable"); }
    }

    @Transactional(readOnly=true) public List<Map<String,Object>> list() {
        staff();return records.findAllByOrderBySubmittedAtDesc().stream().map(this::view).toList();
    }
    @SuppressWarnings("unchecked") private Map<String,Object> content(ClinicalReviewRecord r) {
        try { return json.readValue(r.contentJson,Map.class); } catch(Exception e) { throw new IllegalStateException("Invalid stored content"); }
    }
    private Map<String,Object> view(ClinicalReviewRecord r) {
        Map<String,Object> m=new LinkedHashMap<>();
        m.put("id",r.id);m.put("seriesId",r.seriesId);m.put("version",r.version);m.put("recordType",r.recordType);
        m.put("correctedFrom",r.correctedFrom==null?null:r.correctedFrom.id);
        m.put("topic",r.topic);m.put("species",r.species);m.put("title",r.title);m.put("status",r.status);
        if(r.withdrawnAt!=null) { m.put("status","WITHDRAWN");m.put("withdrawnAt",r.withdrawnAt);m.put("withdrawnBy",r.withdrawnBy.id);m.put("withdrawalNote",r.withdrawalNote); }
        m.put("content",content(r));m.put("reviewNote",r.reviewNote);m.put("reviewedAt",r.reviewedAt);
        m.put("reviewerLicense",r.reviewerLicense);m.put("submittedBy",r.submittedBy.id);
        Map<String,Object> languageReviews=new LinkedHashMap<>();
        if(r.reviewEnAt!=null) languageReviews.put("en",Map.of("reviewedAt",r.reviewEnAt,"reviewerId",r.reviewEnBy.id,"license",r.reviewEnLicense,"note",r.reviewEnNote));
        if(r.reviewTeAt!=null) languageReviews.put("te",Map.of("reviewedAt",r.reviewTeAt,"reviewerId",r.reviewTeBy.id,"license",r.reviewTeLicense,"note",r.reviewTeNote));
        m.put("languageReviews",languageReviews);
        m.put("recommendationReviews",recommendations==null?List.of():recommendations.decisions(r.id));
        return m;
    }
    /** Only individually approved, published recommendations are available to the public. */
    @Transactional(readOnly=true) public Map<String,Object> publicCatalog(java.time.Duration lease) {
        return recommendations.catalog(lease);
    }
    @Transactional(readOnly=true) public Map<String,Object> precautions(String topic,String species,String language) {
        return recommendations.precautions(topic,species,language);
    }
}
