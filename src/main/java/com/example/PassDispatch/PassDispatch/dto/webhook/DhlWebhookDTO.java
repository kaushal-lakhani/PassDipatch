package com.example.PassDispatch.PassDispatch.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DhlWebhookDTO {
    private String eventId;
    private String eventType;
    private String apiVersion;
    private String occurredAt;
    private Shipment shipment;

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Shipment {
        private String shipmentTrackingId;
        private String orderReference;
        private String serviceCode;
        private Status status;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Status {
        private String statusCode;
        private String description;
        private String timestamp;
        private Location location;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Location {
        private String facilityCode;
        private String city;
        private String countryCode;
    }
}
