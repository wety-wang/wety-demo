package com.wety.demo.core.authorization;

import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.util.ClassUtil;
import com.wety.demo.core.annotation.LoginOnly;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * {@link LoginOnly} 注解与 {@link RequestMapping} 路径映射扫描器。
 *
 * @author wety
 */
@Component
public class RequestMappingLoginOnlyScanner {

    private static final Logger log = LoggerFactory.getLogger(RequestMappingLoginOnlyScanner.class);

    public void scanRequestMappingLoginOnlys(Package basePackage) {
        scanRequestMappingLoginOnlys(basePackage.getName());
    }

    public void scanRequestMappingLoginOnlys(String basePackage) {
        log.info("request-LoginOnly-mappings scan start...");
        Set<String> mappings = new HashSet<>();
        List<Class<?>> clazzList = ClassUtil.getAllClassByPackageName(basePackage);
        for (Class<?> clazz : clazzList) {
            mappings.addAll(extractClassLoginOnlyPaths(clazz));
        }
        log.info("request-LoginOnly-mappings scan finished. RequestMappingLoginOnlySet: {}", mappings);
        LoginOnlyCache.setRequestMappingLoginOnlySet(mappings);
    }

    private Set<String> extractClassLoginOnlyPaths(Class<?> clazz) {
        Set<String> paths = new HashSet<>();
        boolean classMarked = AnnotatedElementUtils.hasAnnotation(clazz, LoginOnly.class);

        String pathOnClass = "";
        RequestMapping classRequestMapping = AnnotatedElementUtils.findMergedAnnotation(clazz, RequestMapping.class);
        if (classRequestMapping != null) {
            pathOnClass = getPathOnRequestMapping(classRequestMapping, false);
        }

        Method[] methods = clazz.getMethods();
        for (Method method : methods) {
            boolean methodMarked = AnnotatedElementUtils.hasAnnotation(method, LoginOnly.class);
            if (!classMarked && !methodMarked) {
                continue;
            }
            RequestMapping methodMapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
            if (methodMapping == null) {
                if (methodMarked) {
                    throw new CustomException("标注了 @LoginOnly 但未指定 RequestMapping/GetMapping/PostMapping: " + method.getName());
                }
                continue;
            }
            String methodPath = getPathOnRequestMapping(methodMapping, true);
            if (methodPath == null) {
                throw new CustomException("RequestMapping 未指定 path 或 value: " + method.getName());
            }
            paths.add(normalizePath(pathOnClass + methodPath));
        }
        return paths;
    }

    private String getPathOnRequestMapping(RequestMapping requestMapping, boolean nullable) {
        String[] values = requestMapping.value();
        String[] paths = requestMapping.path();
        if (values.length > 0) {
            return values[0];
        } else if (paths.length > 0) {
            return paths[0];
        }
        if (nullable) {
            return null;
        }
        throw new CustomException("RequestMapping 未指定 path 或 value");
    }

    private String normalizePath(String path) {
        String normalized = path.replaceAll("/+", "/");
        if (normalized.length() > 1 && normalized.endsWith("/")) {
            return normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
