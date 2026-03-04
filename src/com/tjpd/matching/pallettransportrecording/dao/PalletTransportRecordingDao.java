package com.tjpd.matching.pallettransportrecording.dao;

import com.tjpd.matching.pallettransportrecording.domain.PalletTransportRecording;
import com.tjpd.platform.core.BaseDao;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

/**
 * @author hanyubao
 */
@Repository
public class PalletTransportRecordingDao extends BaseDao<PalletTransportRecording> {

    public PalletTransportRecording findCcsPalletNo(String ccs_pallet_no){
        String jpql = "from PalletTransportRecording where ccs_pallet_no=:ccs_pallet_no";
        HashMap<String, Object> map = new HashMap<>();
        map.put("ccs_pallet_no",ccs_pallet_no);
        return find(jpql, map);
    }

    public PalletTransportRecording findPalletNo(String pallet_no){
        String jpql = "from PalletTransportRecording where pallet_no=:pallet_no";
        HashMap<String, Object> map = new HashMap<>();
        map.put("pallet_no",pallet_no);
        return find(jpql, map);
    }

    public List<PalletTransportRecording> findByStationNo2(String stationNo2){
        String jpql = "from PalletTransportRecording where pallet_purpose=:pallet_purpose " +
                "and status in (:statusList) and to_station_no2=:to_station_no2 order by entity_createdate";

        Integer[] statusArray = {1,2,7};
        HashMap<String, Object> paramMap = new HashMap<>();
        paramMap.put("pallet_purpose",2);
        paramMap.put("statusList", Arrays.asList(statusArray));
        paramMap.put("to_station_no2",stationNo2);

        return findAll(jpql, paramMap);
    }
}
