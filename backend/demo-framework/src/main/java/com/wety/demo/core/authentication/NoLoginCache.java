package com.wety.demo.core.authentication;

import java.util.Collections;
import java.util.List;

/**
 * 免登录接口路径缓存。
 *
 * @author wety
 */
public class NoLoginCache {

    private static volatile List<String> requestMappingNoLoginList = Collections.emptyList();

    private NoLoginCache() {
    }

    public static List<String> getRequestMappingNoLoginList() {
        return requestMappingNoLoginList;
    }

    public static void setRequestMappingNoLoginList(List<String> requestMappingNoLoginList) {
        if (requestMappingNoLoginList == null) {
            NoLoginCache.requestMappingNoLoginList = Collections.emptyList();
            return;
        }
        NoLoginCache.requestMappingNoLoginList = List.copyOf(requestMappingNoLoginList);
    }

    public static boolean contains(String path) {
        return path != null && requestMappingNoLoginList.contains(path);
    }
}
