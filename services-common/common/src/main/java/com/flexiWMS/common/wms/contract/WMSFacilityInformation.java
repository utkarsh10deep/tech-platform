package com.flexiwms.common.wms.contract;

import com.flexiwms.common.CommonConfig;

import java.util.HashMap;
import java.util.Map;

import static com.flexiwms.common.wms.contract.WMSHeaders.DISTRIBUTOR_ID;
import static com.flexiwms.common.wms.contract.WMSHeaders.FACILITY_COUNTRY_CODE;
import static com.flexiwms.common.wms.contract.WMSHeaders.SUBCENTER_ID;

public class WMSFacilityInformation {

    private static final Map<String, Object> facilityMetadata = initFacilityMetaData();

    private WMSFacilityInformation() {
    }

    private static Map<String, Object> initFacilityMetaData() {
        Map<String, Object> facilityMetadata = new HashMap<>();

        CommonConfig.Site.facilityCountryCode.get()
                .ifPresent(facilityCountryCode -> facilityMetadata.put(FACILITY_COUNTRY_CODE, facilityCountryCode));

        CommonConfig.Site.subcenterIdCode.get()
                .ifPresent(subCenterIdCode -> facilityMetadata.put(SUBCENTER_ID, subCenterIdCode));

        CommonConfig.Site.distributorIdCode.get()
                .ifPresent(distributorIdCode -> facilityMetadata.put(DISTRIBUTOR_ID, distributorIdCode));

        return facilityMetadata;
    }

    public static Map<String, Object> getFacilityMetadata() {
        return facilityMetadata;
    }
}
