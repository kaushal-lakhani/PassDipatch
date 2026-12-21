package com.example.PassDispatch.PassDispatch.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResourceUpdateDTO {
    private int status;
    private String message;
    private Object resource;
}
