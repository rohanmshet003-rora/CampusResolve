package com.campusresolve.firebase;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts between plain Java maps/primitives and Firestore REST API typed JSON Value objects.
 */
public final class FirestoreValueMapper {
    private FirestoreValueMapper() {
    }

    public static JsonObject toFirestoreDocument(Map<String, Object> fields) {
        JsonObject doc = new JsonObject();
        JsonObject fieldsObj = new JsonObject();
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            fieldsObj.add(entry.getKey(), toValue(entry.getValue()));
        }
        doc.add("fields", fieldsObj);
        return doc;
    }

    public static JsonObject toValue(Object val) {
        JsonObject wrapper = new JsonObject();
        if (val == null) {
            wrapper.add("nullValue", JsonNull.INSTANCE);
        } else if (val instanceof Boolean b) {
            wrapper.addProperty("booleanValue", b);
        } else if (val instanceof Integer i) {
            wrapper.addProperty("integerValue", String.valueOf(i));
        } else if (val instanceof Long l) {
            wrapper.addProperty("integerValue", String.valueOf(l));
        } else if (val instanceof Double d) {
            wrapper.addProperty("doubleValue", d);
        } else if (val instanceof List<?> list) {
            JsonObject arrayVal = new JsonObject();
            JsonArray values = new JsonArray();
            for (Object item : list) {
                values.add(toValue(item));
            }
            arrayVal.add("values", values);
            wrapper.add("arrayValue", arrayVal);
        } else {
            wrapper.addProperty("stringValue", val.toString());
        }
        return wrapper;
    }

    public static Map<String, Object> fromFirestoreDocument(JsonObject doc) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (doc == null) {
            return map;
        }
        if (doc.has("name")) {
            String fullName = doc.get("name").getAsString();
            int idx = fullName.lastIndexOf('/');
            map.put("_docId", idx >= 0 ? fullName.substring(idx + 1) : fullName);
        }
        if (!doc.has("fields") || !doc.get("fields").isJsonObject()) {
            return map;
        }
        JsonObject fields = doc.getAsJsonObject("fields");
        for (String key : fields.keySet()) {
            map.put(key, fromValue(fields.getAsJsonObject(key)));
        }
        return map;
    }

    public static Object fromValue(JsonObject valObj) {
        if (valObj == null || valObj.has("nullValue")) {
            return null;
        }
        if (valObj.has("stringValue")) {
            return valObj.get("stringValue").getAsString();
        }
        if (valObj.has("integerValue")) {
            return Long.parseLong(valObj.get("integerValue").getAsString());
        }
        if (valObj.has("doubleValue")) {
            return valObj.get("doubleValue").getAsDouble();
        }
        if (valObj.has("booleanValue")) {
            return valObj.get("booleanValue").getAsBoolean();
        }
        if (valObj.has("timestampValue")) {
            return valObj.get("timestampValue").getAsString();
        }
        if (valObj.has("arrayValue")) {
            JsonObject arrObj = valObj.getAsJsonObject("arrayValue");
            List<Object> list = new ArrayList<>();
            if (arrObj.has("values")) {
                for (JsonElement el : arrObj.getAsJsonArray("values")) {
                    list.add(fromValue(el.getAsJsonObject()));
                }
            }
            return list;
        }
        return null;
    }
}
