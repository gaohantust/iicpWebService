package com.tjpd.platform.system.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.system.dao.DictionaryDao;
import com.tjpd.platform.system.domain.Dictionary;
import com.tjpd.platform.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DictionaryService extends BaseService<Dictionary> {
    @Autowired
    private DictionaryDao dictionaryDao;

    @Override
    public BaseDao<Dictionary> getDao() {
        return dictionaryDao;
    }

    public List<Map<String, Object>> findNext(String id) {
        return dictionaryDao.findNext(id);
    }

    @Override
    public void validate(Dictionary dic) {
        dic.validateModel();
        List<Map<String, Object>> list;
        if (dic.getParent() == null) {
            list = findNext(null);
        } else {
            if (dic.getParent().getCode().equals(dic.getCode()))
                throw new BusinessException("code", "字典编码与父字典编码重复，请重新输入！");
            list = findNext(dic.getParent().getId());
        }
        for (Map<String, Object> row : list) {
            if (row.get("id").equals(dic.getId()))
                continue;
            if (dic.getParent() == null) {
                if (dic.getCode().equals(row.get("code"))) {
                    throw new BusinessException("code", "主字典编码重复，请重新输入！");
                }
            } else {
                if (dic.getParent().getId().equals(row.get("parent")) && dic.getCode().equals(row.get("code"))) {
                    throw new BusinessException("code", "子字典编码重复，请重新输入！");
                }
            }
        }
    }

    public List<Map<String, String>> findByParentCode(String code) {
        Map<String, String> map = DictionaryCacheService.getMapByGroup(code);
        List<Map<String, String>> list = new ArrayList<Map<String, String>>();
        Map<String, String> rowMap;
        for (String key : map.keySet()) {
            rowMap = new HashMap<String, String>();
            rowMap.put("code", key);
            rowMap.put("name", map.get(key));
            list.add(rowMap);
        }
        return list;
    }

    public List<Map<String, String>> findByCodeSub(String code) {
        Map<String, String> map = DictionaryCacheService.getMapByGroup(code);
        List<Map<String, String>> list = new ArrayList<Map<String, String>>();
        Map<String, String> rowMap;
        for (String key : map.keySet()) {
            rowMap = new HashMap<String, String>();
            rowMap.put("code", key);
            rowMap.put("name", map.get(key));
            rowMap.put("value", "");
            list.add(rowMap);
        }
        return list;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void save(Dictionary entity) {
        super.save(entity);
        flush();
        DictionaryCacheService.loadDicMap();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void delete(String id) {
        super.delete(id);
        flush();
        DictionaryCacheService.loadDicMap();
    }

    /**
     * 获取删除数据字典是否有子信息
     *
     * @param dicid
     * @return
     * @author hexj
     * @date 2019年10月14日
     */
    public String getSubDic(String dicid) {
        return dictionaryDao.getSubDic(dicid);
    }

    public List<Map<String, Object>> findDicByCodeAndParent(String code, String parent){
        return dictionaryDao.findDicByCodeAndParent(code,parent);
    }
    /**
     * 根据夫编码和子表code获取数据字典内容
     * @param code
     * @param parent
     * @return
     */
    public List<Map<String, Object>> findDicSub(String code, String parent){
        return dictionaryDao.findDicSub(code,parent);
    }

    /**
     * 数据字典的替换
     * @param code
     * @param value
     */
    public String replace(String code,String value){
        List<Map<String, Object>> dicSub = dictionaryDao.replace(code, value);
        String name = "";
        for (int i = 0; i < dicSub.size(); i++) {
            name = StringUtils.getStringValue(dicSub.get(i).get("name"));
        }
        return name;
    }

    public String enabled(Map d) {
        Dictionary dictionary = findByID(StringUtils.getStringValue(d.get("id")));
        dictionary.setValid("Y".equals(StringUtils.getStringValue(d.get("valid"))));
        return "";
    }
}
