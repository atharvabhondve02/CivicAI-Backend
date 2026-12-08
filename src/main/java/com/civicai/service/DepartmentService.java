
package com.civicai.service;

import org.springframework.stereotype.Service;

@Service
public class DepartmentService {

    public String assignDepartment(String category) {

        if (category == null || category.trim().isEmpty()) {
            return "Central Review";
        }

        String value = category.trim().toLowerCase();

        switch (value) {

            // SANITATION
            case "garbage":
            case "waste":
            case "waste management":
            case "garbage overflow":
            case "litter":
                return "Sanitation Department";

            // ROAD
            case "pothole":
            case "road damage":
            case "damaged road":
            case "broken road":
                return "Road Department";

            // ELECTRICAL
            case "streetlight":
            case "street light":
            case "broken streetlight":
            case "broken street light":
            case "electricity":
                return "Electrical Department";

            // WATER SUPPLY
            case "water leakage":
            case "water leak":
            case "water supply":
            case "water leakage from pipe":
                return "Water Supply Department";

            // DRAINAGE
            case "drainage":
            case "blocked drain":
            case "drain blockage":
                return "Drainage Department";

            default:
                return "Central Review";
        }
    }
}
