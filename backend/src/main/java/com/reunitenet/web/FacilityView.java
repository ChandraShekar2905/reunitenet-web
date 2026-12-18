package com.reunitenet.web;

import com.reunitenet.persistence.FacilityEntity;
import com.reunitenet.service.FacilityService.FacilityWithCount;

/** One map pin. survivors is the live count of registered survivors at the facility. */
public record FacilityView(String facilityId, String name, String type, String city, String state,
                           String regionId, String regionName, Double latitude, Double longitude,
                           Integer capacity, long survivors) {

    static FacilityView of(FacilityWithCount fc) {
        FacilityEntity f = fc.facility();
        return new FacilityView(f.getFacilityId(), f.getName(), f.getType(), f.getCity(), f.getState(),
                f.getRegion().getRegionId(), f.getRegion().getName(), f.getLatitude(), f.getLongitude(),
                f.getCapacity(), fc.survivors());
    }
}
