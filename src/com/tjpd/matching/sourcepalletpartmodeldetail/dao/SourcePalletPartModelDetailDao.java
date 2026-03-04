package com.tjpd.matching.sourcepalletpartmodeldetail.dao;

import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.sourcepalletpartmodeldetail.domain.SourcePalletPartModelDetail;
import com.tjpd.platform.core.BaseDao;
import org.apache.commons.lang3.ArrayUtils;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Repository
public class SourcePalletPartModelDetailDao extends BaseDao<SourcePalletPartModelDetail> {

    public List findPartModels(String pallet_position_no, Map<String, Long> partModelMap) {
        ArrayList<Object> partModels = new ArrayList<>();
        for (Map.Entry<String, Long> entry : partModelMap.entrySet()) {
            String partModel = entry.getKey();
            Long num = entry.getValue();
            String sql = "select part_model,palletized_qty-"+num+" as palletized_qty"+"from source_pallet_part_model_detail " +
                    "where partModel = "+partModel+" and pallet_position_no = "+pallet_position_no;
            SourcePalletPartModelDetail sourcePalletPartModelDetail = super.find(sql);
            partModels.add(sourcePalletPartModelDetail);
        }
        return partModels;
    }

    public List findPartModels2(Map<String, Long> partModelMap) {
        ArrayList<Object> partModels = new ArrayList<>();
        for (Map.Entry<String, Long> entry : partModelMap.entrySet()) {
            String partModel = entry.getKey();
            String sql = "select * from source_pallet_part_model_detail " +
                    "where partModel = "+partModel + "group by partModel";
            SourcePalletPartModelDetail sourcePalletPartModelDetail = super.find(sql);
            partModels.add(sourcePalletPartModelDetail);
        }
        return partModels;
    }

    /**
     * 根据托盘编号查询来料托盘工件型号详情表
     * @param pallet_no
     */
    public List<SourcePalletPartModelDetail> findSourcePalletAccordingToPalletNo(String pallet_no){
        String sql = "select * from source_pallet_part_model_detail where pallet_no =:pallet_no ";
        Map<String, Object> params = new HashMap<>();
        params.put("pallet_no", pallet_no);
        return super.findAll(sql,params);
    }

    public void updQtyByModel(String part_model, Integer palletized_qty) {
        String sql = "update source_pallet_part_model_detail set palletized_qty = "+"'"+palletized_qty+"'"+" where part_model = "+"'"+part_model+"'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> findRelativeByPalletNo(String pallet_no) {
        String sql = "select part_model,graph_code_content,plain_code_content,last_palletized_qty" +
                " from source_pallet_part_model_detail where pallet_no =" + "'" + pallet_no + "'";
        return super.findBySql(sql);
    }

    public List<Map<String, Object>> getPalletPartModelList(String palletNo) {
        String sql = "SELECT " +
                "  spm.part_model, " +
                "  spm.graph_code_content, " +
                "  spm.plain_code_content, " +
                "  sp.part_length, " +
                "  sp.part_width, " +
                "  sp.part_thickness, " +
                "  sp.part_weight, " +
                "  sp.size_type_no, " +
                "  sp.core_x_base_part, " +
                "  sp.core_y_base_part,sp.image_path " +
                "FROM " +
                "source_pallet_part_model_detail spm  " +
                " LEFT JOIN " +
                "  standard_parts sp ON spm.part_model = sp.part_model " +
                "WHERE " +
                "  spm.pallet_no ='" + palletNo + "'";
        return findBySql(sql);
    }

    public List<Map<String, Object>> getPartModelCodingList(String palletNo) {
        String sql = "SELECT " +
                "  spm.part_model, " +
                "  spm.graph_code_content, " +
                "  spm.plain_code_content, " +
                "  spc.code_x_part, " +
                "  spc.code_y_part " +
                "FROM" +
                "  SOURCE_PALLET_PART_MODEL_DETAIL spm " +
                " LEFT JOIN " +
                "  STANDARD_PART_CODINGS spc ON spm.part_model = spc.standard_part_id " +
                "WHERE spm.pallet_no = '" + palletNo + "'";
        return findBySql(sql);
    }


    public List<Map<String, Object>> getCodingListByPartModel(String part_model) {
        String sql = "SELECT " +
                "    sppmd.part_model," +
                "    sppmd.graph_code_content," +
                "    sppmd.plain_code_content," +
                "    spc.code_x_part," +
                "    spc.code_y_part " +
                "FROM " +
                "    SOURCE_PALLET_PART_MODEL_DETAIL sppmd " +
                "    INNER JOIN STANDARD_PART_CODINGS spc ON sppmd.part_model = spc.standard_part_id " +
                "WHERE " +
                "    sppmd.part_model = '" + part_model + "'";
        return findBySql(sql);
    }

    public List<Map<String, Object>> getPartModelAndTotal(String source_pallet_no) {
        String sql = "select part_model,last_palletized_qty from source_pallet_part_model_detail where pallet_no = '" + source_pallet_no + "'";
        return super.findBySql(sql);
    }

    public void updateLastPalletizedQty(String source_pallet_no, String part_model, int newLastCount) {
        String sql = "update source_pallet_part_model_detail set last_palletized_qty = " + newLastCount + " " +
                "where pallet_no = '" + source_pallet_no + "' and part_model = '" + part_model + "'";
        execteSql(sql,null);
    }

    public List<Map<String, Object>> queryByPalletNo(List<String> sourcePalletNoList) {
        StringBuilder sourcePalletNos = new StringBuilder("('");
        for (String sourcePalletNo : sourcePalletNoList) {
            sourcePalletNos.append(sourcePalletNo+"','");
        }
        String sourcePalletNo = sourcePalletNos.substring(0, sourcePalletNos.length() - 3) + "')";
        String sql = "select pallet_no,sum(last_palletized_qty) as qty from source_pallet_part_model_detail where pallet_no in "+sourcePalletNo +" group by pallet_no";
        List<Map<String, Object>> mapList = super.findBySql(sql);
        return mapList;
    }

    public SourcePalletPartModelDetail getSourcePalletPartModelDetail(String source_pallet_no, String part_model) {
        String jpql = "from source_pallet_part_model_detail where pallet_no =:source_pallet_no and part_model =:part_model";
        HashMap<String, Object> params = new HashMap<>();
        params.put("source_pallet_no", source_pallet_no);
        params.put("part_model", part_model);
        return super.find(jpql);
    }

    public void updateCode(String pallet_no, String part_model, String plain_code_content, String graph_code_content) {
        String jpql = "from SourcePalletPartModelDetail where part_model=:part_model and pallet_no=:pallet_no";
        HashMap<String, Object> params = new HashMap<>();
        params.put("part_model", part_model);
        params.put("pallet_no", pallet_no);
        SourcePalletPartModelDetail sourcePalletPartModelDetail = super.find(jpql, params);

        String plainCodeContentData = sourcePalletPartModelDetail.getPlain_code_content();
        String graphCodeContentData = sourcePalletPartModelDetail.getGraph_code_content();
        String[] palin = plainCodeContentData.split(",");
        for (int i = 0; i < palin.length; i++) {
            if (palin[i].equals(plain_code_content)) {
                String[] remove = ArrayUtils.remove(palin, i);
                plainCodeContentData = String.join(",", remove);
                break;
            }
        }
        String[] graph = graphCodeContentData.split(",");
        for (int i = 0; i < graph.length; i++) {
            if (graph[i].equals(graph_code_content)) {
                String[] remove = ArrayUtils.remove(graph, i);
                graphCodeContentData = String.join(",", remove);
                break;
            }
        }
        String sql = "update source_pallet_part_model_detail set plain_code_content='" + plainCodeContentData + "',graph_code_content='" + graphCodeContentData + "'" +
                " where part_model='" + part_model + "' and pallet_no='" + pallet_no + "'";
        super.execteSql(sql, null);
    }

    public void deleteCode(String pallet_no){
        String sql = "delete from source_pallet_part_model_detail where pallet_no = '"+pallet_no+"'";
        execteSql(sql,null);
    }
    public SourcePalletPartModelDetail queryByPalletNoAndPartModel(String source_pallet_no,String part_model){
        String jpql = "from SourcePalletPartModelDetail where pallet_no=:source_pallet_no and part_model=:part_model";
        HashMap<String, Object> map = new HashMap<>();
        map.put("source_pallet_no",source_pallet_no);
        map.put("part_model",part_model);
        SourcePalletPartModelDetail sourcePalletPartModelDetail = super.find(jpql, map);
        return sourcePalletPartModelDetail;
    }
}
