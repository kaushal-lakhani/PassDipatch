package com.example.PassDispatch.PassDispatch.integration.dispatcher.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CancelDispatchResponse {
    private boolean cancelled;
    private String message;
}
