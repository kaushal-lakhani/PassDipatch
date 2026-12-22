package com.example.PassDispatch.PassDispatch.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BlueDartWebhookDTO {
    @JsonProperty("webhook_type")
    private String webhookType;

    @JsonProperty("transmission_id")
    private String transmissionId;

    @JsonProperty("generated_epoch")
    private Long generatedEpoch;

    private Waybill waybill;

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Waybill {
        @JsonProperty("awb_no")
        private String awbNo;

        @JsonProperty("client_ref_no")
        private String clientRefNo;

        @JsonProperty("product_code")
        private String productCode;

        @JsonProperty("current_state")
        private String currentState;

        private String remarks;

        @JsonProperty("delivered_to")
        private String deliveredTo;

        private List<Scan> scans;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Scan {
        @JsonProperty("scan_code")
        private String scanCode;

        @JsonProperty("scan_type")
        private String scanType;

        @JsonProperty("hub_name")
        private String hubName;

        @JsonProperty("scan_time")
        private String scanTime;
    }
}
