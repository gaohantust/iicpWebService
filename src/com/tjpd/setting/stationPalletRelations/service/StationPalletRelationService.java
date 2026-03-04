package com.tjpd.setting.stationPalletRelations.service;


import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.stationPalletRelations.dao.StationPalletRelationDao;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StationPalletRelationService extends BaseService<StationPalletRelation> {

    @Autowired
    private StationPalletRelationDao stationPalletRelationDao;
    @Override
    public BaseDao<StationPalletRelation> getDao() {
        return stationPalletRelationDao;
    }
    /**
     * 托盘位置管理页面 获取码盘工位
     * @return
     */
    public List<Map<String, Object>> findStation(){
        return stationPalletRelationDao.findStation();
    }

    public void deleteByStationIdAndPalletPositionId(String stationId,List<String> palletPositionIdList){
        stationPalletRelationDao.deleteByStationIdAndPalletPositionId(stationId,palletPositionIdList);
    }

    public List<StationPalletRelation> findByPallePositionId(String pallet_position_id) {
        return stationPalletRelationDao.findByPallePositionId(pallet_position_id);
    }
    public List<StationPalletRelation> findByPallePositionIdWithoutSub(String pallet_position_id) {
        return stationPalletRelationDao.findByPallePositionIdWithoutSub(pallet_position_id);
    }
    public List<StationPalletRelation> findByPallePositionId(String pallet_position_id,int status) {
        return stationPalletRelationDao.findByPallePositionId(pallet_position_id,status);
    }

    public Map<String,Object> getStationPalletCount(){
        List<Map<String,Object>> maps =  stationPalletRelationDao.getStationPalletCount();
        LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
        for (Map<String, Object> map : maps) {
            String value = StringUtils.getStringValue(map.get("station_id"));
            hashMap.put(value,map.get("number"));
        }
        return hashMap;
    }

    /**
     *
     * @param pallet_position_id 托盘位置id
     * @param pallet_state 托盘位置状态
     * @param is_sub_pallet 是否子托盘
     * @return
     */
    public List<StationPalletRelation> findByStatusAndIsSubPallet(String pallet_position_id,int pallet_state,int is_sub_pallet) {
        return stationPalletRelationDao.findByStatusAndIsSubPallet(pallet_position_id,pallet_state,is_sub_pallet);
    }

    public List<StationPalletRelation> findByStatusAndIsSubPallet(int pallet_state,int is_sub_pallet) {
        return stationPalletRelationDao.findByStatusAndIsSubPallet(pallet_state,is_sub_pallet);
    }

    /**
     *根据入参托盘位置编号从“工位托盘关系表”中获取“是否子托盘”为0否，“是否备用工位”为0否的三级工位ID
     * @param pallet_position_no
     * @return
     */
    public List<Map<String, Object>> findStationByPallePositionId(String pallet_position_no) {
        return stationPalletRelationDao.findStationByPallePositionId(pallet_position_no);
    }

    /**
     * 从“工位托盘关系表”和“托盘基础信息表”联表查询
     * @param stationNo3List 工位托盘关系表 的三级工位idList
     * @param pallet_state  工位托盘关系表  的托盘位置状态
     * @param is_sub_pallet 工位托盘关系表  的是否子托盘
     * @param is_standby_station 工位托盘关系表  的是否备用工位
     * @param ready_status 托盘基础信息表 的（就绪）状态
     * @param part_type 托盘基础信息表 的放置工件尺寸类型
     *
     * @return List<Map<String, Object>>
     */
    public List<Map<String, Object>> getFormStationPalletRelationAndPalletBasic(List<String> stationNo3List,
            String pallet_state, String is_sub_pallet,String is_standby_station,String ready_status,String part_type,Integer coding_failed_demand,int codingStatus){
        return stationPalletRelationDao.getFormStationPalletRelationAndPalletBasic(stationNo3List,pallet_state,
                is_sub_pallet,is_standby_station,ready_status,part_type,coding_failed_demand,codingStatus);
    }

    public void updatePalletStateByPalletStationId(String palletStationId,int palletState){
        stationPalletRelationDao.updatePalletStateByPalletStationId(palletStationId,palletState);
    }

    public List<StationPalletRelation> findByStationNo(String robotStationNo) {
        return stationPalletRelationDao.findByStationNo(robotStationNo);
    }

    public StationPalletRelation findPalletByStationAndStatus(String station_no3) {
        return stationPalletRelationDao.findPalletByStationAndStatus(station_no3);
    }


    public List<Map<String, Object>> findSortNum(String subPalletPositionNo, String stationNo3) {
        return stationPalletRelationDao.findSortNum(subPalletPositionNo,stationNo3);
    }

    public List<Map<String, Object>> findPallet(String stationStr) {
        return stationPalletRelationDao.findPallet(stationStr);
    }

    public List<Map<String, Object>> findPalletByStation(String robotStationNo) {
        return stationPalletRelationDao.findPalletByStation(robotStationNo);
    }

    /**
     * @author maohaiyang
     * @date 2023/11/6
     * @param pallet_position_no
     * @return
     */
    public String getStation3sByPositionNo(String pallet_position_no) {
        return stationPalletRelationDao.getStation3sByPositionNo(pallet_position_no);
    }

    public List<Map<String, Object>> queryByCondition(String stationNo3, int is_sub_pallet) {
        return stationPalletRelationDao.queryByCondition(stationNo3,is_sub_pallet);
    }

    public List<String> queryList(String id, int pallet_state, int is_sub_pallet, int is_standby_station, String source_pallet_no, int source_pallet_status) {
        return stationPalletRelationDao.queryList(id,pallet_state,is_sub_pallet,is_standby_station,source_pallet_no,source_pallet_status);
    }

    public List<Map<String, Object>> getPalletPositionNosBy(String id, int status, int is_sub_pallet, int is_standby_station, int pallet_state) {
        return stationPalletRelationDao.getPalletPositionNosBy(id,status,is_sub_pallet,is_standby_station,pallet_state);
    }

    public List<Map<String, Object>> findByCondition(String stationNo) {
        return stationPalletRelationDao.findByCondition(stationNo);
    }

    public List<String> findStation3List(String pallet_position_id){
        List<String> list = new ArrayList<>();
        List<Map<String, Object>> station3List = stationPalletRelationDao.findStation3List(pallet_position_id);
        for (Map<String, Object> map : station3List) {
            String station_id = StringUtils.getStringValue(map.get("station_id"));
            list.add(station_id);
        }
        return list;
    }

    public List<Map<String, Object>> queryInfo(String stationNo3) {
        return stationPalletRelationDao.queryInfo(stationNo3);
    }

    public List<Map<String, Object>> getStation3List(String pallet_position_id) {
        return stationPalletRelationDao.getStation3List(pallet_position_id);
    }

    public List<Map<String, Object>> getPalletByStationNo(String stationNo) {
        return stationPalletRelationDao.getPalletByStationNo(stationNo);
    }

    public List<Map<String, Object>> getPalletTypeByStationNos(List<String> stationNoList){
        return stationPalletRelationDao.getPalletTypeByStationNos(stationNoList);
    }

    public String queryStrategyByStationNo(String stationNo) {
        return stationPalletRelationDao.queryStrategyByStationNo(stationNo);
    }

    public List<Map<String, Object>> queryPalletMes(String stationNo) {
        return stationPalletRelationDao.queryPalletMes(stationNo);
    }

    public List<Map<String, Object>> findPalletStrategy(String stationNo2) {
        return stationPalletRelationDao.findPalletStrategy(stationNo2);
    }
}
