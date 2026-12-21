package com.wety.demo.core.authorization;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 仅需登录即可访问的接口路径缓存。
 *
 * @author wety
 */
public class LoginOnlyCache {

    private static volatile Set<String> requestMappingLoginOnlySet = Collections.emptySet();

    private LoginOnlyCache() {
    }

    public static Set<String> getRequestMappingLoginOnlySet() {
        return requestMappingLoginOnlySet;
    }

    public static void setRequestMappingLoginOnlySet(Collection<String> paths) {
        if (paths == null || paths.isEmpty()) {
            requestMappingLoginOnlySet = Collections.emptySet();
            return;
        }
        requestMappingLoginOnlySet = Collections.unmodifiableSet(new HashSet<>(paths));
    }

    public static boolean contains(String path) {
        return path != null && requestMappingLoginOnlySet.contains(path);
    }
}
