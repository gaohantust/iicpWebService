package com.tjpd.sortingMatching.palletBasic.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.dao.PalletPositionDao;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletType.dao.PalletTypeDao;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasic.dao.PalletBasicDao;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPostStackPart.dao.PalletPostStackPartDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletBasicService extends BaseService<PalletBasic> {

    @Autowired
    private PalletBasicDao palletBasicDao;//托盘基础信息表
    @Autowired
    private StationPalletRelationService stationPalletRelationService;//工位托盘关系表
    @Autowired
    private PalletPositionDao palletPositionDao;
    @Autowired
    private PalletTypeDao palletTypeDao;
    @Autowired
    private PalletPostStackPartDao palletPostStackPartDao;
    @Autowired
    private IicpLock iicpLock;


    @Override
    public BaseDao<PalletBasic> getDao() {
        return palletBasicDao;
    }

    // 高并发情况下托盘基础信息表的保存方法
    // 注意:需要先通过redis_locks_palletGetSingleData_pre+palletId加锁，再调用该保存方法，之后删除锁
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void saveInConcurrent(PalletBasic palletBasic) {
        super.save(palletBasic);
    }

   /* @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void saveInConcurrentBak(PalletBasic palletBasic) {
        if(!palletBasic.isNew()){
            try{
                iicpLock.palletLock(Global.redis_locks_palletSaveMethod_pre+palletBasic.getId());
                String sql = "select version from pallet_basic where id = '"+palletBasic.getId()+"' ";
                List<Map<String, Object>> mapList =  findListBySql(sql, null);
                if(!mapList.isEmpty()){
                    palletBasic.setVersion(StringUtils.getIntegerValue(mapList.get(0).get("version")));
                }
                super.save(palletBasic);
            }finally {
                iicpLock.unPalletLock(Global.redis_locks_palletSaveMethod_pre+palletBasic.getId());
            }
        }else{
            super.save(palletBasic);
        }
    }*/


    /**
     * 托盘位置管理页面 获取码盘工位
     *
     * @return
     */
    public List<Map<String, Object>> findStation() {
        return stationPalletRelationService.findStation();
    }

    public List<Map<String, Object>> findPalletInformation(String station_id,String palletPositionNo) {
        int stationLevel = -1;
        if (!"all".equals(station_id) && StringUtils.isNotEmpty(station_id)) {
            Station station = getStationByNo(station_id);
            stationLevel = station.getStationLevel();
        }
        if ("all".equals(palletPositionNo)){
            palletPositionNo = "";
        }
        List<Map<String, Object>> palletInformation = palletBasicDao.findPalletInformation(station_id,stationLevel,palletPositionNo);
       /* List<Map<String, Object>> mapList = new ArrayList<>();
        ArrayList<String> arrayList = new ArrayList<>();
        palletInformation.forEach(map -> {
            String parent_position_id = StringUtils.getStringValue(map.get("parent_position_id"));
            if (!StringUtils.isEmpty(parent_position_id)) {
                // 子托盘对应的它的父托盘id 为空说明他是父托盘 不为空说明是子托盘 子托盘一定显示
                arrayList.add(parent_position_id);
            }
        });
        palletInformation.forEach(map -> {
            String pallet_parent_id = StringUtils.getStringValue(map.get("pallet_parent_id"));//托盘id
            String parent_position_id = StringUtils.getStringValue(map.get("parent_position_id"));//
            if (!StringUtils.isEmpty(parent_position_id)) {
                // 子托盘对应的它的父托盘id 为空说明他是父托盘 不为空说明是子托盘 子托盘一定显示
                map.put("is_parent_pallet", 0);
                mapList.add(map);
                arrayList.add(parent_position_id);
            } else {
                if (!arrayList.contains(pallet_parent_id)) {
                    map.put("is_parent_pallet", 1);
                    mapList.add(map);
                }
            }

        });*/

       if (!palletInformation.isEmpty()) {
           for (Map<String, Object> map : palletInformation) {
               String pallet_position_no = StringUtils.getStringValue(map.get("pallet_position_no"));
               PalletPosition palletPosition = palletPositionDao.findByID(pallet_position_no);
               if (palletPosition!= null){
                   int is_mixed = palletPosition.getIs_mixed();
                   String pallet_type_id = palletPosition.getPallet_type_id();
                   PalletType palletType = palletTypeDao.findByID(pallet_type_id);
                   Integer is_virtual = palletType.getIs_virtual();
                   int palletStrategy = palletPosition.getPallet_strategy();
                   //如果当前托盘时混码盘且是实际盘，已码放高度=各子托盘已码放高度和的最大值，预码放高度=各子托盘预码放高度和的最大值
                   if (is_mixed == 1 && is_virtual == 0 && palletStrategy != 13 && palletStrategy != 14){
                   //    首先判断托盘是否就绪
                       PalletBasic palletBasic = findByField("pallet_position_id", pallet_position_no);
                       if (palletBasic != null){
                           String palletBasicId = palletBasic.getId();
                       //    查询每个子托盘的预码放高度最大值和已码放高度和最大值
                           List<Map<String, Object>> heights= palletPostStackPartDao.findMaxHeight(palletBasicId);
                           double max_post_height =0.0;
                           double max_pre_height =0.0;
                           if (!heights.isEmpty()){
                               for (Map<String, Object> height : heights) {
                                   Double palletized_height = StringUtils.getDoubleValue(height.get("palletized_height"));
                                   Double pre_palletized_height = StringUtils.getDoubleValue(height.get("pre_palletized_height"));
                                   if (max_post_height<palletized_height){
                                       max_post_height = palletized_height;
                                   }
                                   if (max_pre_height<pre_palletized_height){
                                       max_pre_height = pre_palletized_height;
                                   }
                               }
                               map.put("max_post_height",max_post_height);
                               map.put("max_pre_height",max_pre_height);

                           }

                       }
                   }
               }
           }
       }

        return palletInformation;
    }

    /* 入参： ke_away_pallet_position_id 拉走托盘位置ID,
     *       part_model 需拉回托盘的工件型号（页面按钮调用时此参数为空）,
     *       take_away_pallet_destination 拉走托盘目的地。
     * */
    public Map<String, Object> findByPalletPositionId(String palletPositionId) {
        List<Map<String, Object>> byPalletPositionId = palletBasicDao.findByPalletPositionId(palletPositionId);
        if (!byPalletPositionId.isEmpty()) {
            return byPalletPositionId.get(0);
        }
        return new HashMap<String, Object>();
    }

    public void updateStatus(String pallet_position_id, int status) {
        palletBasicDao.updateStatus(pallet_position_id, status);
    }

    public void updateStatusByPalletNo(String pallet_no, int status,String ccs_pallet_no) {
        palletBasicDao.updateStatusByPalletNo(pallet_no, status,ccs_pallet_no);
    }

    public List<Map<String, Object>> findStatus(String station_no3, Integer status) {
        return palletBasicDao.findStatus(station_no3,status);
    }

    public void updateIsFull(String pallet_no, int isFull) {
        palletBasicDao.updateIsFull(pallet_no,isFull);
    }

    public List<Map<String, Object>> findByPalletNo(String pallet_no) {
        return palletBasicDao.findByPalletNo(pallet_no);
    }

    public PalletBasic findByPalletAndStatus(String pallet_no,int status){
        return palletBasicDao.findByPalletAndStatus(pallet_no,status);
    }

    /**
     * 获取放置工件方式
     * @param put_in_air 是否凌空放置
     * @param sucker_fixed_height 端拾器固定释放高度
     * @param sucker_max_height 端拾器动态最大释放高度
     * @return
     */
    public int getStackPartWay(int put_in_air, double sucker_fixed_height, double sucker_max_height) {
        int stackPartWay = 0;
        //①　如果是否凌空放置为1凌空放置。
        if (put_in_air==1){
            //如果端拾器固定释放高度有值且端拾器动态最大释放高度为空时。那么放置工件方式为1（凌空固定高度放置工件）。
            if (sucker_fixed_height!=0.0&&sucker_max_height==0.0){
                stackPartWay = 1;
            }
            if (sucker_fixed_height==0.0&&sucker_max_height!=0.0){
                //如果端拾器动态最大释放高度有值且端拾器固定释放高度为空时。那么放置工件方式为2凌空计算最小高度放置工件。
                stackPartWay = 2;
            }

        }

        //②　如果是否凌空放置为0不是凌空放置。那么放置方式为3（按当前垛高度放置工件）。
        if (put_in_air == 0){
            stackPartWay = 3;
        }
        //③　返回放置方式。
        return stackPartWay;
    }

    /**
     * 获取工件型号未满垛&已满垛&相同工件流向&空托盘有序列表
     * 获取上述方法中相关托盘信息
     * @param palletBasic
     * @param enabledStackStation3
     * @return
     */
    public List<Map<String, Object>> getPartModelAndFourOrderedPalletListInfo(PalletBasic palletBasic, List<Station> enabledStackStation3,int isMixed) {

        return palletBasicDao.getPartModelAndFourOrderedPalletListInfo(palletBasic,enabledStackStation3,isMixed);
    }

    // 根据托盘位置编号从 工位托盘关系表，托盘基础信息表  查询工位信息
    public List<Map<String, Object>> findStationId(String pallet_position_id) {
        return palletBasicDao.findStationId(pallet_position_id);
    }

    /**
     * 根据托盘基础信息表ID更新“托盘基础信息表”中未占用网格占比为调用“在托盘中取消工件占用网格”方法的返回值未占用网格占比
     * @param pallet_basic_id
     * @param emptyGridRate
     */
    public void updateEmptyGridRate(String pallet_basic_id, double emptyGridRate) {
        palletBasicDao.updateEmptyGridRate(pallet_basic_id,emptyGridRate);
    }

    /**
     * 根据托盘编号删除托盘基础信息表
     * @param pallet_no
     */
    public void deleteByPalletNo(String pallet_no) {
        palletBasicDao.deleteByPalletNo(pallet_no);
    }

    /**
     * 查找三级工位下的所有子托盘
     * @param stationNo3
     * @return
     */
    public List<Map<String, Object>> findSonPallet(String stationNo3) {
        return palletBasicDao.findSonPallet(stationNo3);
    }

    public void updateSonPalletStatus(String palletBasicId, int status) {
        palletBasicDao.updateSonPalletStatus(palletBasicId,status);
    }

    public List<Map<String, Object>> findSonPalletByPallet(String palletPositionNo,String sql) {
        return palletBasicDao.findSonPalletByPallet(palletPositionNo,sql);
    }


    public void deletePallBasicByParentPositionId(String parent_position_id) {
        palletBasicDao.deletePallBasicByParentPositionId(parent_position_id);

    }

    public void updatePalletPositionId(String before_pallet_position_id, String pallet_position_id) {
        palletBasicDao.updatePalletPositionId(before_pallet_position_id,pallet_position_id);
    }

    /**
     * @author maohaiyang
     * @param palletPositionNo
     * @return
     */
    public PalletBasic getByPalletPositionId(String palletPositionNo) {
        return palletBasicDao.getByPalletPositionId(palletPositionNo);
    }

    public List<Map<String, Object>> queryByLinkedTable(List<String> palletPositionNosList) {
        return palletBasicDao.queryByLinkedTable(palletPositionNosList);
    }

    public PalletBasic updateByPositionNo(String css_pallet_no, int statusParam, String pallet_position_no, int statusData,String pallet_no) {
        return palletBasicDao.updateByPositionNo(css_pallet_no,statusParam,pallet_position_no,statusData,pallet_no);
    }

    public void deleteByPalletPositionId(String palletPositionId) {
        palletBasicDao.deleteByPalletPositionId(palletPositionId);
    }

    public List<Map<String, Object>> queryByStationNos(List<String> stationNoList,Integer palletUsage){
        return palletBasicDao.queryByStationNos(stationNoList,palletUsage);
    }

    public void updatePtyByPalletNo(String pallet_no, Integer type) {
        palletBasicDao.updatePtyByPalletNo(pallet_no,type);
    }

    public List<Map<String, Object>> findPalletListByStation(String stationNo) {
        return palletBasicDao.findPalletListByStation(stationNo);
    }

    public List<Map<String, Object>> findAvailableStation(Integer pallet_strategy, String part_model, String part_flow, String montageStation) {
        return palletBasicDao.findAvailableStation(pallet_strategy,part_model,part_flow,montageStation);
    }

    public List<Map<String, Object>> findPartTypeByStation(String sortingStationNo3) {
        return palletBasicDao.findPartTypeByStation(sortingStationNo3);
    }

    public List<Map<String, Object>> getPalletBasicByStationNo3(String stationNo3) {
        return palletBasicDao.getPalletBasicByStationNo3(stationNo3);
    }

    public List<Map<String, Object>> findPartFlow(String pallets) {
        return palletBasicDao.findPartFlow(pallets);
    }

    public List<PalletBasic> getByStationNo3(String stationNo3) {
        return palletBasicDao.getByStationNo3(stationNo3);
    }

    public List<PalletBasic> getByStationNo2(String stationNo2) {
        return palletBasicDao.getByStationNo2(stationNo2);
    }

    public List<PalletBasic> findPalletBasicBeanList(String stationNo) {
        return palletBasicDao.findPalletBasicBeanList(stationNo);
    }
}
