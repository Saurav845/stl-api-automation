package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.DeviceInfoDumpRequest;
import io.restassured.response.Response;
import static io.restassured.RestAssured.given;

public class EquipmentClient extends BaseClient {
    private final String baseUrl;

    public EquipmentClient() {
        super();
        this.baseUrl = ConfigLoader.getInstance().getProperty("equipment.mgmt.base.url");
        if (this.baseUrl == null) {
            throw new RuntimeException("Property 'equipment.mgmt.base.url' not found in config");
        }
    }

    public Response dumpDeviceInfo(DeviceInfoDumpRequest request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/mobile/equipment/subcategory/device-info-dump");
    }
}
