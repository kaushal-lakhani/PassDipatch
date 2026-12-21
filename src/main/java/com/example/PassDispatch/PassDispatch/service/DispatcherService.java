package com.example.PassDispatch.PassDispatch.service;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.dispachter.request.CreateDispatcherDTO;
import com.example.PassDispatch.PassDispatch.dto.dispachter.response.GetDispatcherDTO;

public interface DispatcherService {
    ResponseListDTO getAllDispatcher(int pageNo, int offset);
    GetDispatcherDTO getDispatcher(Long id);
    GetDispatcherDTO createDispatcher(CreateDispatcherDTO createDispatcherDTO);
    boolean deleteDispatcher(Long id);
}
