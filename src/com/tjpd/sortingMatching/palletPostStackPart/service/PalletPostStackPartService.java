package com.tjpd.sortingMatching.palletPostStackPart.service;

import com.alibaba.fastjson.JSONArray;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPostStackPart.dao.PalletPostStackPartDao;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PalletPostStackPartService extends BaseService<PalletPostStackPart> {
    protected final static Logger log = LoggerFactory.getLogger(PalletPostStackPartService.class);
    private LogService logService = new LogService();

    @Autowired
    private PalletPostStackPartDao palletPostStackPartDao;

    @Override
    public BaseDao<PalletPostStackPart> getDao() {
        return palletPostStackPartDao;
    }

    public void deleteByPalletBasicId(String palletBasicId){
        palletPostStackPartDao.deleteByPalletBasicId(palletBasicId);
    }

    public PalletPostStackPart getPalletPostStackPartInfo(String pallet_basic_id, String part_model,int first_grid_row,int first_grid_column) {
        return palletPostStackPartDao.getPalletPostStackPartInfo(pallet_basic_id,part_model,first_grid_row,first_grid_column);
    }
    public List<PalletPostStackPart> getPalletPostStackPartInfos(String pallet_basic_id, String part_model, Integer partPositionNo) {
        if (partPositionNo==null||partPositionNo==0){
            return palletPostStackPartDao.getPalletPostStackPartInfos(pallet_basic_id,part_model);
        }else {
            //否则根据入参“工件位置号”和入参托盘基础信息实体中的ID从“托盘已码放工件信息表”中获取工件列表信息。
            return palletPostStackPartDao.getPalletPostStackPartInfos(pallet_basic_id,partPositionNo);
        }

    }
    public List<PalletPostStackPart> getPalletPostStackPartInfos(String pallet_basic_id,  Integer partPositionNo) {

            //否则根据入参“工件位置号”和入参托盘基础信息实体中的ID从“托盘已码放工件信息表”中获取工件列表信息。
            return palletPostStackPartDao.getPalletPostStackPartInfos(pallet_basic_id,partPositionNo);

    }

    public List<PalletPostStackPart> getPalletPostStackPartInfo(String pallet_basic_id,  Integer partPositionNo) {

        //否则根据入参“工件位置号”和入参托盘基础信息实体中的ID从“托盘已码放工件信息表”中获取工件列表信息。
        return palletPostStackPartDao.getPalletPostStackPartInfo(pallet_basic_id,partPositionNo);

    }
    public List<PalletPostStackPart> getPalletPostStackPartInfo2(String pallet_position_no,String part_model) {
        return palletPostStackPartDao.getPalletPostStackPartInfo2(pallet_position_no, part_model);
    }
    public List<PalletPostStackPart> findByPalletBasicId(String pallet_basic_id) {
        return palletPostStackPartDao.findByPalletBasicId(pallet_basic_id);
    }

    public List<Map<String, Object>> findByPalletNo(String pallet_no) {
        return palletPostStackPartDao.findByPalletNo(pallet_no);
    }

    public PalletPostStackPart findByPartPositionNo(int part_position_no,String pallet_basic_id) {
        return palletPostStackPartDao.findByPartPositionNo(part_position_no,pallet_basic_id);
    }

    public List<Map<String, Object>> getByPalletPositionIds(JSONArray palletPositionIdSet){
        return palletPostStackPartDao.selectByPalletPositionIds(palletPositionIdSet);
    }

    public List<Map<String, Object>> getPartFlowAndSizeTypesByPalletPositionIds(JSONArray palletPositionIdSet){
        return palletPostStackPartDao.selectPartFlowAndSizeTypesByPalletPositionIds(palletPositionIdSet);
    }

    public List<Map<String, Object>> findDataForMes(String palletBasicId) {
        return palletPostStackPartDao.findDataForMes(palletBasicId);
    }

    public List<Map<String, Object>> findDataFormHistoriesForMes(String palletBasicId) {
        return palletPostStackPartDao.findDataFormHistoriesForMes(palletBasicId);
    }

    //根据托盘位置编号通过“托盘已码放工件信息表”和“托盘基础信息表”联表查询获取已码放数量。
    public List<Map<String, Object>> findByPalletPositionNo(String pallet_position_no) {
        return palletPostStackPartDao.findByPalletPositionNo(pallet_position_no);
    }

    public double getSumHeightByPalletNoAndSubPalletNo(String palletNo,String subPalletNo){
        return  palletPostStackPartDao.getSumHeightByPalletNoAndSubPalletNo(palletNo,subPalletNo);
    }
    public double getSumPreHeightByPalletNoAndSubPalletNo(String palletNo,String subPalletNo){
        return  palletPostStackPartDao.getSumPreHeightByPalletNoAndSubPalletNo(palletNo,subPalletNo);
    }

    public void updatePreIsFullByPalletNoAndSubPalletNo(String palletNo,String subPalletNo,int isPreFull){
        palletPostStackPartDao.updatePreIsFullByPalletNoAndSubPalletNo(palletNo,subPalletNo,isPreFull);
    }

    public List<Map<String, Object>> getByPalletBasicIdAndPartModelAndSubPalletNo(String palletBasicId,String partModel,String subPalletNo) {
        return palletPostStackPartDao.getByPalletBasicIdAndPartModelAndSubPalletNo(palletBasicId,partModel,subPalletNo);
    }

    public double getSumHeightByPalletNo(String palletNo,String palletPositionNo) {
        return palletPostStackPartDao.getSumHeightByPalletNo(palletNo,palletPositionNo);
    }

    public double getSumHeightByPalletNoAndAreaNo(String pallet_no, String area_no) {
        Double sumHeight = 0.0;
        List<Map<String, Object>> sumHeightByPalletNoAndAreaNo = palletPostStackPartDao.getSumHeightByPalletNoAndAreaNo(pallet_no, area_no);
        if (sumHeightByPalletNoAndAreaNo !=null && sumHeightByPalletNoAndAreaNo.size()>0){
            sumHeight = StringUtils.getDoubleValue(sumHeightByPalletNoAndAreaNo.get(0).get("sumheight"));
        }
        return sumHeight;
    }

    public void updateIsFullByPalletNoAndSubPalletNo(String pallet_no, String subPalletPositionId) {
        palletPostStackPartDao.updateIsFullByPalletNoAndSubPalletNo(pallet_no,subPalletPositionId);
    }

    public List<Map<String, Object>> getAllParts(String palletNo) {
        return palletPostStackPartDao.getAllParts(palletNo);
    }

    public List<Map<String, Object>> getPreStackPartQty(String palletBasicId,String partModel) {
        return palletPostStackPartDao.getPreStackPartQty(palletBasicId,partModel);
    }

    public void updateByPallteNoAndPalletPositionNo(String pallet_no, Integer type) {
        palletPostStackPartDao.updateByPallteNoAndPalletPositionNo(pallet_no,type);
    }

    // public void updatePreIsFullByPalletNoAndSubPalletNo1(String pallet_no, String subPalletPositionNo, int is_pre_full) {
    //     palletPostStackPartDao.updatePreIsFullByPalletNoAndSubPalletNo1(pallet_no,subPalletPositionNo,is_pre_full);
    // }
    public List<Map<String, Object>> getPalletPart(String pallet_basic_id,String part_position_no){
        return palletPostStackPartDao.getPalletPart(pallet_basic_id,part_position_no);
    }

    public List<Map<String, Object>> getByPalletBasicId(String pallet_basic_id){
        return palletPostStackPartDao.getByPalletBasicId(pallet_basic_id);
    }

    public List<Map<String, Object>> geMaxAreaNoByPalletBasicId(String pallet_basic_id){
        return palletPostStackPartDao.geMaxAreaNoByPalletBasicId(pallet_basic_id);
    }

    public List<Map<String, Object>> findByPalletPositionids(String palletPositionIds) {
        return palletPostStackPartDao.findByPalletPositionids(palletPositionIds);
    }

    public List<Map<String, Object>> findPartModels(String partModels, String pallets) {
        return palletPostStackPartDao.findPartModels(partModels,pallets);
    }

    //获取托盘已占用区域集合
    public Set<String> getStackedByPalletId(String palletId) {
        Set<String> stackedData = new HashSet<String>();
        List<PalletPostStackPart> palletPostStackParts = findByPalletBasicId(palletId);
        for (PalletPostStackPart palletPostStackPart : palletPostStackParts){
            int r1 = 0;
            int r2 = 0;
            int c1 = 0;
            int c2 = 0;
            String areaNoRange = palletPostStackPart.getArea_no();
            String[] areas = areaNoRange.split("-");
            if (areas.length==2){
                String[] area1 = areas[0].split(",");
                r1 = Integer.parseInt(area1[0]);
                c1 = Integer.parseInt(area1[1]);
                String[] area2 = areas[1].split(",");
                r2 = Integer.parseInt(area2[0]);
                c2 = Integer.parseInt(area2[1]);
                for (int r=r1;r<=r2;r++){
                    for (int c=c1;c<=c2;c++){
                        // 存储“r1,c1-r2,c2(r1,r2,c1,c2从1开始记录)”的左上右下网格位置
                        stackedData.add(r+","+c);
                    }
                }
            }
        }
        return stackedData;
    }

    public List<PalletPostStackPart> getStackedPartsList(Station station3, List<String> partModels) {
        //通过“工位托盘关系表”、“托盘基础信息表”、“托盘已码放工件信息表”内连接查询“托盘已码放工件实体列表”。
        //联表条件：“工位托盘关系表”的“托盘位置编号”为“托盘基础信息表”的“托盘位置ID”，“托盘基础信息表”的ID为“托盘已码放工件信息表”的“托盘基础信息表ID”。
        //查询条件：“工位托盘关系表”的“三级工位ID”为入参“三级工位实体”的ID、“是否备用工位”为“0否”、“是否子托盘”为“0否”、“托盘位置状态”为“1已启用”，
        // “托盘基础信息表”的“就绪状态”为“1已就绪”，
        // “托盘已码放工件信息表”的“是否预码满”为“0否”、“放置工件型号”在“三级工位待抓取的工件列表”的“工件型号”中。
        //排序条件：按照“预码放工件高度”正序排序。
        String partModelsStr = StringUtils.parseToSqlUse(partModels);
        String sql = "SELECT " +
                "  ppsp.* " +
                "FROM " +
                "  station_pallet_relations spr " +
                "  INNER JOIN pallet_basic pb ON spr.pallet_position_id = pb.pallet_position_id " +
                "  INNER JOIN pallet_post_stack_part ppsp ON pb.id = ppsp.pallet_basic_id " +
                "WHERE " +
                "  spr.station_id = '" + station3.getId() + "' " +
                "  AND spr.is_standby_station = 0 " +
                "  AND spr.is_sub_pallet = 0 " +
                "  AND spr.pallet_state = 1 " +
                "  AND pb.status = 1 " +
                "  AND ppsp.is_pre_full = 0 " +
                "  AND ppsp.part_model IN (" + partModelsStr + ") " +
                "ORDER BY " +
                "  ppsp.pre_palletized_height ASC,ppsp.part_position_no ASC";

        return findBeanListBySql(PalletPostStackPart.class, sql);
    }

    public List<Map<String, Object>> getStackedPartsListByStation2Id(String station2Id) {
        String sql ="SELECT " +
                " ppsp.id,ppsp.pallet_basic_id  " +
                "FROM " +
                " stations s " +
                " INNER JOIN station_pallet_relations spr ON s.id = spr.station_id " +
                " INNER JOIN pallet_basic pb ON spr.pallet_position_id = pb.pallet_position_id " +
                " INNER JOIN pallet_post_stack_part ppsp ON pb.id = ppsp.pallet_basic_id  " +
                "WHERE " +
                " s.parent_id = '" + station2Id + "' and ppsp.pre_palletized_qty=0";
        return findListBySql(sql,null);
    }

    public Integer getPalletPalletizedQty(String palletNo, String subPalletNo) {
        return  palletPostStackPartDao.getPalletPalletizedQty(palletNo,subPalletNo);
    }
}
