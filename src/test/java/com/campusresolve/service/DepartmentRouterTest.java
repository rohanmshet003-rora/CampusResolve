package com.campusresolve.service;

import com.campusresolve.model.ComplaintCategory;
import com.campusresolve.model.Department;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DepartmentRouterTest {
    private final DepartmentRouter router = new DepartmentRouter();

    @Test
    void routesComplaintsToAppropriateDepartment() {
        assertEquals(Department.IT_NETWORK,
                router.assignDepartment("Hostel Wi-Fi down", "Router keeps disconnecting", ComplaintCategory.WIFI));
        assertEquals(Department.ELECTRICAL,
                router.assignDepartment("Sparking switch", "Socket near lab bench is sparking", ComplaintCategory.CLASSROOM));
        assertEquals(Department.SANITATION,
                router.assignDepartment("Washroom drain clogged", "Water overflowing", ComplaintCategory.SANITATION));
        assertEquals(Department.ACADEMIC_FACILITIES,
                router.assignDepartment("Projector not working", "Smartboard display dim", ComplaintCategory.CLASSROOM));
        assertEquals(Department.CIVIL_INFRASTRUCTURE,
                router.assignDepartment("Cracked pavement", "Footpath near gate damaged", ComplaintCategory.INFRASTRUCTURE));
    }
}
