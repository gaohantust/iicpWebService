package com.tjpd.platform.system.service;

import com.tjpd.platform.system.domain.Dictionary;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author CST-TONGLZ
 * @ClassName: DicUtil
 * @Description:字典缓存服务
 * @date 2015-10-16 下午4:38:28
 */
@Component
public class DictionaryCacheService {
    private static DictionaryService dictionaryService;
    private static Map<String, Map<String, String>> dicMap = null;
    private static Map<String, Dictionary> runMap = new HashMap<String, Dictionary>();

    @Autowired
    public void setSysLogService(DictionaryService dictionaryService) {
        DictionaryCacheService.dictionaryService = dictionaryService;
    }

    /**
     * @param
     * @return void
     * @throws
     * @Title: loadDicMap
     * @Description:刷新缓存
     * @author CST-TONGLZ
     */
    public static synchronized void loadDicMap() {
        dicMap = new HashMap<String, Map<String, String>>();
        List<Dictionary> list = dictionaryService.findAll("from Dictionary where valid = 'Y' order by sort_no");
        for (Dictionary dictionary : list) {
            if (dictionary.getParent() != null)
                continue;
            runMap.put(dictionary.getId(), dictionary);
            String code = dictionary.getCode();
            dicMap.put(code, new LinkedHashMap<String, String>());
            //描述字典
            dicMap.put(code + "_desc", new LinkedHashMap<String, String>());
        }
        for (Dictionary dictionary : list) {
            if (dictionary.getParent() == null)
                continue;
            String pid = dictionary.getParent().getId();
            Dictionary parentDictionary = runMap.get(pid);
            if (parentDictionary == null)
                continue;
            String group = parentDictionary.getCode();
            String code = dictionary.getCode();
            String name = dictionary.getName();
            String describe = dictionary.getDic_describe();
            if (!dicMap.containsKey(group))
                continue;
            dicMap.get(group).put(code, name);
            //放入描述
            dicMap.get(group + "_desc").put(code, describe);
        }
        runMap.clear();
    }

    /**
     * @param
     * @return String
     * @throws
     * @Title: getDicName
     * @Description:获取名称
     * @author CST-TONGLZ
     */
    public static String getDicName(String group, String code) {
        if (dicMap == null)
            loadDicMap();
        if (dicMap.containsKey(group)) {
            Map<String, String> map = dicMap.get(group);
            if (map.containsKey(code))
                return map.get(code);
        }
        return "";
    }

    /**
     * @throws
     * @Title: getDicDescribe
     * @Description:获取字典的描述信息
     */
    public static String getDicDesc(String group, String code) {
        if (dicMap == null)
            loadDicMap();
        if (dicMap.containsKey(group + "_desc")) {
            Map<String, String> map = dicMap.get(group + "_desc");
            if (map.containsKey(code))
                return map.get(code);
        }
        return "";
    }

    public static Map<String, String> getMapByGroup(String group) {
        if (dicMap == null)
            loadDicMap();
        if (dicMap.containsKey(group))
            return dicMap.get(group);
        return new HashMap<String, String>();
    }
}
