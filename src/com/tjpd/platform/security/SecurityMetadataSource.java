package com.tjpd.platform.security;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.tjpd.platform.system.domain.Authority;
import com.tjpd.platform.system.service.AuthorityService;
import com.tjpd.platform.util.StringUtils;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: SecurityMetadataSource
 * @Description: TODO 安全资源加载器
 * @date 2017年8月15日 上午10:53:47
 */
@Component
public class SecurityMetadataSource {

    private static AuthorityService authorityService;
    private static Map<String, Authority> urlMap;

    @Autowired
    public SecurityMetadataSource(AuthorityService authorityService) {
        SecurityMetadataSource.authorityService = authorityService;
        loadAuth();
    }

    public static synchronized void loadAuth() {
        List<Authority> authorities = authorityService.findAll();
        urlMap = new HashMap<String, Authority>();
        for (Authority auth : authorities) {
            if (StringUtils.isEmpty(auth.getUrl()))
                continue;
            urlMap.put(auth.getUrl(), auth);
        }
    }

    public static Authority checkUrl(String url) {
        if (StringUtils.isEmpty(url))
            return null;
        for (Map.Entry<String, Authority> row : urlMap.entrySet()) {
            if (url.contains(row.getKey()))
                return row.getValue();
        }
        return null;
    }
}
