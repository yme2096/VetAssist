package com.vetassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URI;
import java.time.*;
import java.util.*;

/** Version-bound, independently recorded decisions. Published text is always copied verbatim. */
@Service
public class RecommendationReviewService {
    private final ClinicalReviewRepository protocols;
    private final ClinicalRecommendationReviewRepository reviews;
    private final AppUserRepository users;
    private final ObjectMapper json;

    public RecommendationReviewService(ClinicalReviewRepository protocols, ClinicalRecommendationReviewRepository reviews,
            AppUserRepository users, ObjectMapper json) {
        this.protocols=protocols;this.reviews=reviews;this.users=users;this.json=json;
    }

    private AppUser reviewer() {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth==null) throw new AccessDeniedException("Verified veterinarian required");
        AppUser u=users.findByEmail(auth.getName()).orElseThrow(()->new AccessDeniedException("Verified veterinarian required"));
        if(u.role!=UserRole.VETERINARIAN || !u.active || !"VERIFIED".equals(u.verificationStatus)
                || u.professionalLicense==null || u.professionalLicense.isBlank())
            throw new AccessDeniedException("Verified veterinarian with license required");
        return u;
    }
    private static String required(Object value,int max) {
        if(!(value instanceof String s) || s.isBlank() || s.length()>max)
            throw new IllegalArgumentException("Required recommendation field is missing or too long");
        return s;
    }
    @SuppressWarnings("unchecked")
    public static List<Map<String,Object>> validateProtocol(Map<String,Object> content) {
        if(content==null || !(content.get("recommendations") instanceof List<?> list) || list.isEmpty() || list.size()>12)
            throw new IllegalArgumentException("Add 1–12 individual recommendations");
        Set<String> keys=new HashSet<>();
        for(Object item:list) {
            if(!(item instanceof Map<?,?> rec)) throw new IllegalArgumentException("Invalid recommendation");
            String key=required(rec.get("key"),36);
            try { if(!UUID.fromString(key).toString().equals(key) || !keys.add(key)) throw new IllegalArgumentException(); }
            catch(IllegalArgumentException e){throw new IllegalArgumentException("Recommendation keys must be unique UUIDs");}
            required(rec.get("title"),160);
            if(rec.containsKey("category") && !Set.of("IMMEDIATE","AVOID","OBSERVE","WHEN_NO_VET","CONTACT_TRANSPORT").contains(rec.get("category")))
                throw new IllegalArgumentException("Choose a supported recommendation category");
            for(String field:List.of("instructionsEn","instructionsTe","contraindicationsEn","contraindicationsTe","restrictionsEn","restrictionsTe"))
                required(rec.get(field),4000);
            if(!(rec.get("sources") instanceof List<?> urls) || urls.isEmpty() || urls.size()>10)
                throw new IllegalArgumentException("Each recommendation needs source URLs");
            for(Object url:urls) {
                try { URI u=URI.create(required(url,1000));if(!"https".equalsIgnoreCase(u.getScheme()) || u.getHost()==null) throw new IllegalArgumentException(); }
                catch(Exception e){throw new IllegalArgumentException("Use complete HTTPS source URLs");}
            }
            // A conservative screening aid. Qualified review remains mandatory.
            String instructions=(rec.get("instructionsEn")+" "+rec.get("instructionsTe")).toLowerCase(Locale.ROOT);
            if(instructions.matches("(?s).*\\b(mg|mcg|ml|dosage|dose|medicine|medication|drug|antibiotic|injection|tablet|trocar|cannula|puncture|incision|rumenotomy|stomach tube)\\b.*")
                    || List.of("మోతాదు","ఇంజెక్షన్","యాంటీబయాటిక్").stream().anyMatch(instructions::contains))
                throw new IllegalArgumentException("Emergency instructions cannot prescribe medicines, doses or invasive procedures");
        }
        return (List<Map<String,Object>>)(List<?>)list;
    }
    private List<Map<String,Object>> items(ClinicalReviewRecord r) {
        try {
            @SuppressWarnings("unchecked") Map<String,Object> content=json.readValue(r.contentJson,Map.class);
            return validateProtocol(content);
        } catch(Exception e) { return List.of(); }
    }
    private ClinicalReviewRecord locked(Long id) {
        return protocols.lock(id).orElseThrow();
    }
    private boolean eligible(ClinicalReviewRecord r,AppUser vet) {
        // Corrections retain their original author. The reviewing vet may correct another author's draft.
        ClinicalReviewRecord original=r;
        while(original.correctedFrom!=null) original=original.correctedFrom;
        return original.submittedBy!=null && vet!=null && !Objects.equals(original.submittedBy.id,vet.id);
    }
    private void independent(ClinicalReviewRecord r,AppUser vet) {
        if(!eligible(r,vet))
            throw new AccessDeniedException("A veterinarian independent of the original draft must review this version");
        if(!"PROTOCOL".equals(r.recordType) || !"PENDING".equals(r.status))
            throw new IllegalArgumentException("Only pending protocols can be reviewed");
    }
    @Transactional public void decide(Long id,String key,String language,boolean approve,String note) {
        AppUser vet=reviewer();ClinicalReviewRecord r=locked(id);independent(r,vet);
        if(!Set.of("en","te").contains(Objects.toString(language,""))) throw new IllegalArgumentException("Select English or Telugu");
        required(note,1000);
        if(items(r).stream().noneMatch(x->key.equals(x.get("key")))) throw new IllegalArgumentException("Recommendation not found");
        if(reviews.findAllByProtocol_Id(id).stream().anyMatch(x->x.recommendationKey.equals(key)&&x.language.equals(language)))
            throw new IllegalArgumentException("This decision is already recorded. Create a corrected version to change it.");
        ClinicalRecommendationReview row=new ClinicalRecommendationReview();
        row.protocol=r;row.recommendationKey=key;row.language=language;row.decision=approve?"APPROVED":"REJECTED";
        row.reviewer=vet;row.reviewerLicense=vet.professionalLicense;row.reviewedAt=Instant.now();row.note=note.trim();
        reviews.save(row);
    }

    @Transactional public void publish(Long id,String note,boolean confirmed) {
        AppUser vet=reviewer();ClinicalReviewRecord r=locked(id);independent(r,vet);required(note,1000);
        if(!confirmed) throw new IllegalArgumentException("Confirm publication of the approved recommendations");
        var items=items(r);var decisions=reviews.findAllByProtocol_Id(id);
        if(items.isEmpty() || items.stream().anyMatch(i->!decided(decisions,(String)i.get("key"),"en")
                || !decided(decisions,(String)i.get("key"),"te")))
            throw new IllegalArgumentException("Record both language decisions for every recommendation first");
        if(items.stream().noneMatch(i->approved(decisions,(String)i.get("key"))))
            throw new IllegalArgumentException("No bilingual approved recommendations to publish");
        var versions=protocols.findAllBySeriesIdOrderByVersionDesc(r.seriesId);
        if(versions.stream().anyMatch(v->v.version>r.version && "APPROVED".equals(v.status)))
            throw new IllegalArgumentException("A newer version is already published");
        versions.stream().filter(v->"APPROVED".equals(v.status)).forEach(v->v.status="SUPERSEDED");
        r.status="APPROVED";r.reviewedBy=vet;r.reviewedAt=Instant.now();r.reviewerLicense=vet.professionalLicense;r.reviewNote=note.trim();
        protocols.save(r);
    }

    private boolean decided(List<ClinicalRecommendationReview> rows,String key,String lang) {
        return rows.stream().anyMatch(x->key.equals(x.recommendationKey)&&lang.equals(x.language)
            && x.reviewer!=null && x.reviewerLicense!=null && !x.reviewerLicense.isBlank() && x.reviewedAt!=null);
    }
    private boolean approved(List<ClinicalRecommendationReview> rows,String key) {
        return List.of("en","te").stream().allMatch(lang->rows.stream().anyMatch(x->key.equals(x.recommendationKey)
            && lang.equals(x.language) && "APPROVED".equals(x.decision) && x.reviewer!=null
            && x.reviewerLicense!=null && !x.reviewerLicense.isBlank() && x.reviewedAt!=null
            && eligible(x.protocol,x.reviewer)));
    }

    @Transactional(readOnly=true) public List<Map<String,Object>> decisions(Long id) {
        if(id==null) return List.of();
        return reviews.findAllByProtocol_Id(id).stream().map(r->{
            Map<String,Object> m=new LinkedHashMap<>();
            m.put("key",r.recommendationKey);m.put("language",r.language);m.put("decision",r.decision);
            m.put("reviewerId",r.reviewer.id);m.put("license",r.reviewerLicense);m.put("reviewedAt",r.reviewedAt);m.put("note",r.note);
            return m;
        }).toList();
    }

    private List<Map<String,Object>> published(ClinicalReviewRecord r,String language) {
        if(!"PROTOCOL".equals(r.recordType) || !"APPROVED".equals(r.status) || r.withdrawnAt!=null
                || r.reviewedBy==null || r.reviewedAt==null || r.reviewerLicense==null || r.reviewerLicense.isBlank()
                || !eligible(r,r.reviewedBy)) return List.of();
        var decisions=reviews.findAllByProtocol_Id(r.id);
        List<Map<String,Object>> out=new ArrayList<>();
        for(var item:items(r)) {
            String key=(String)item.get("key");
            if(!approved(decisions,key)) continue;
            String suffix="te".equals(language)?"Te":"En";
            Instant reviewedAt=decisions.stream().filter(d->key.equals(d.recommendationKey)&&"APPROVED".equals(d.decision))
                .map(d->d.reviewedAt).max(Comparator.naturalOrder()).orElseThrow();
            Map<String,Object> m=new LinkedHashMap<>();
            m.put("id",r.id+":"+key);m.put("version",r.version);m.put("topic",r.topic);m.put("species",r.species);
            m.put("category",item.getOrDefault("category","IMMEDIATE"));
            m.put("language",language);m.put("title","te".equals(language)?"జాగ్రత్త":"Precaution");m.put("reviewedAt",reviewedAt);
            m.put("instructions",item.get("instructions"+suffix));m.put("contraindications",item.get("contraindications"+suffix));
            m.put("restrictions",item.get("restrictions"+suffix));m.put("sources",item.get("sources"));out.add(m);
        }
        return out;
    }

    @Transactional(readOnly=true) public Map<String,Object> catalog(Duration lease) {
        Instant now=Instant.now();List<Map<String,Object>> entries=new ArrayList<>();
        for(var r:protocols.findAllByRecordTypeAndStatus("PROTOCOL","APPROVED"))
            for(String lang:List.of("en","te")) entries.addAll(published(r,lang));
        return Map.of("issuedAt",now,"expiresAt",now.plus(lease),"entries",entries);
    }

    @Transactional(readOnly=true) public Map<String,Object> precautions(String topic,String species,String language) {
        String lang="te".equalsIgnoreCase(language)?"te":"en";
        List<Map<String,Object>> items=new ArrayList<>();List<String> text=new ArrayList<>();List<Map<String,String>> sources=new ArrayList<>();
        for(var r:protocols.findAllByRecordTypeAndStatusAndTopic("PROTOCOL","APPROVED",topic)) {
            if(!r.species.equalsIgnoreCase(species)) continue;
            for(var item:published(r,lang)) {
                items.add(item);
                text.add((String)item.get("instructions"));text.add((String)item.get("contraindications"));text.add((String)item.get("restrictions"));
                for(Object url:(List<?>)item.get("sources"))
                    sources.add(Map.of("title",item.get("title")+" (v"+r.version+", reviewed "+item.get("reviewedAt")+")","sourceUrl",url.toString()));
            }
        }
        return Map.of("recommendations",items,"precautions",text,"sources",sources.stream().distinct().toList());
    }
}