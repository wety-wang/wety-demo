package com.wety.demo.common.sensitive;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;

import java.io.IOException;
import java.util.Objects;

/**
 * Jackson 字符串字段脱敏序列化器。
 *
 * @author wety
 */
public class SensitiveJsonSerializer extends JsonSerializer<String> implements ContextualSerializer {

    private final SensitiveType sensitiveType;

    public SensitiveJsonSerializer() {
        this.sensitiveType = null;
    }

    public SensitiveJsonSerializer(SensitiveType sensitiveType) {
        this.sensitiveType = sensitiveType;
    }

    @Override
    public void serialize(String value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (value == null || sensitiveType == null || SensitiveContext.isSkipMasking()) {
            gen.writeString(value);
            return;
        }
        gen.writeString(SensitiveDataMasker.mask(value, sensitiveType));
    }

    @Override
    public JsonSerializer<?> createContextual(SerializerProvider prov, BeanProperty property)
            throws JsonMappingException {
        if (property != null && Objects.equals(property.getType().getRawClass(), String.class)) {
            Sensitive sensitive = property.getAnnotation(Sensitive.class);
            if (sensitive == null) {
                sensitive = property.getContextAnnotation(Sensitive.class);
            }
            if (sensitive != null) {
                return new SensitiveJsonSerializer(sensitive.type());
            }
        }
        return prov.findValueSerializer(property != null ? property.getType() : prov.constructType(String.class), property);
    }
}
