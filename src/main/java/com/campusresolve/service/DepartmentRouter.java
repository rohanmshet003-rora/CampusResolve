package com.campusresolve.service;

import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.Department;

import java.util.List;
import java.util.Locale;

/**
 * Automatically routes complaints to the responsible campus department
 * using category mappings and keyword inspection.
 */
public class DepartmentRouter {
    private static final List<String> IT_KEYWORDS = List.of(
            "wifi", "wi-fi", "internet", "network", "router", "ethernet", "bandwidth"
    );
    private static final List<String> ELECTRICAL_KEYWORDS = List.of(
            "spark", "switchboard", "short circuit", "power", "socket", "wire", "wiring",
            "fan", "air conditioner", "light", "bulb", "breaker", "voltage"
    );
    private static final List<String> SANITATION_KEYWORDS = List.of(
            "washroom", "toilet", "drain", "sewage", "smell", "garbage", "dustbin",
            "cleaning", "mosquito", "hygiene", "water overflow"
    );
    private static final List<String> ACADEMIC_KEYWORDS = List.of(
            "projector", "whiteboard", "smartboard", "podium", "bench", "desk", "speaker", "mic"
    );

    public Department assignDepartment(String title, String description, ComplaintCategory category) {
        String text = ((title == null ? "" : title) + " "
                + (description == null ? "" : description)).toLowerCase(Locale.ROOT);

        if (IT_KEYWORDS.stream().anyMatch(text::contains)) {
            return Department.IT_NETWORK;
        }
        if (ELECTRICAL_KEYWORDS.stream().anyMatch(text::contains)) {
            return Department.ELECTRICAL;
        }
        if (SANITATION_KEYWORDS.stream().anyMatch(text::contains)) {
            return Department.SANITATION;
        }
        if (ACADEMIC_KEYWORDS.stream().anyMatch(text::contains)) {
            return Department.ACADEMIC_FACILITIES;
        }

        if (category == null) {
            return Department.CIVIL_INFRASTRUCTURE;
        }
        return switch (category) {
            case WIFI -> Department.IT_NETWORK;
            case ELECTRICITY -> Department.ELECTRICAL;
            case SANITATION -> Department.SANITATION;
            case CLASSROOM -> Department.ACADEMIC_FACILITIES;
            case INFRASTRUCTURE -> Department.CIVIL_INFRASTRUCTURE;
        };
    }
}
