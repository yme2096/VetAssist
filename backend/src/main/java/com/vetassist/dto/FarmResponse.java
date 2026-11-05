package com.vetassist.dto;
import com.vetassist.entity.Farm;import java.time.Instant;
public record FarmResponse(Long id,String name,String village,String district,String state,Double latitude,Double longitude,Double farmSizeAcres,Instant createdAt){public static FarmResponse from(Farm f){return new FarmResponse(f.id,f.name,f.village,f.district,f.state,f.latitude,f.longitude,f.farmSizeAcres,f.createdAt);}}
