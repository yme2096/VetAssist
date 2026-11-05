package com.vetassist.service;
import com.vetassist.dto.FarmRequest;import com.vetassist.entity.*;import com.vetassist.repository.*;import org.springframework.stereotype.Service;import java.util.Optional;
@Service public class FarmService {
 private final FarmRepository farms;private final AppUserRepository users;
 public FarmService(FarmRepository f,AppUserRepository u){farms=f;users=u;}
 private AppUser current(){String email=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();return users.findByEmail(email).orElseThrow();}
 public Optional<Farm> get(){return farms.findByOwner_Id(current().id);}
 public Farm save(FarmRequest r){AppUser owner=current();Farm f=farms.findByOwner_Id(owner.id).orElseGet(()->{Farm created=new Farm();created.owner=owner;return created;});f.name=r.name().trim();f.village=r.village();f.district=r.district();f.state=r.state();f.latitude=r.latitude();f.longitude=r.longitude();f.farmSizeAcres=r.farmSizeAcres();return farms.save(f);}
}
