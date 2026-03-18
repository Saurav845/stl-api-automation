package com.sportstech.api.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DeviceInfoDumpRequest {
    private String deviceUDID;
    private String deviceName;
    private String deviceModelName;
    private String deviceSerialNumber;
}
