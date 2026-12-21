package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.dispachter.request.CreateDispatcherDTO;
import com.example.PassDispatch.PassDispatch.dto.dispachter.response.GetDispatcherDTO;
import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.exception.IdNotFoundException;
import com.example.PassDispatch.PassDispatch.repository.DispatcherRepository;
import com.example.PassDispatch.PassDispatch.service.DispatcherService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@Slf4j
public class DispatcherServiceImpl implements DispatcherService {

    private final DispatcherRepository dispatcherRepository;
    private final ObjectMapper objectMapper;

    public DispatcherServiceImpl(DispatcherRepository dispatcherRepository, ObjectMapper objectMapper) {
        this.dispatcherRepository = dispatcherRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public ResponseListDTO getAllDispatcher(int pageNo, int pageSize) {
        Page<Dispatcher> all = dispatcherRepository.findAll(PageRequest.of(pageNo, pageSize));
        log.atInfo().setMessage("Got page with config page {} offset {}").addArgument(pageNo).addArgument(pageSize).log();
        return new ResponseListDTO(all);
    }

    @Override
    public GetDispatcherDTO getDispatcher(Long id) {
        Optional<Dispatcher> dispatcher = dispatcherRepository.findById(id);
        if(dispatcher.isPresent()){
            return objectMapper.convertValue(dispatcher.get(), GetDispatcherDTO.class);
        }
        throw new IdNotFoundException(HttpStatus.NOT_FOUND, "Dispatcher with given ID not found", "Dispatcher with ID "+ id + " Not found");
    }

    @Override
    public GetDispatcherDTO createDispatcher(CreateDispatcherDTO createDispatcherDTO) {
        Dispatcher dispatcher = objectMapper.convertValue(createDispatcherDTO, Dispatcher.class);
        if (dispatcher.getAvgOrderCost() == null) {
            dispatcher.setAvgOrderCost(BigDecimal.ZERO);
        }
        dispatcherRepository.save(dispatcher);
        log.atInfo().setMessage("New dispatcher created with id {}").addArgument(dispatcher.getDispatcherId()).log();
        return objectMapper.convertValue(dispatcher, GetDispatcherDTO.class);
    }

    @Override
    public boolean deleteDispatcher(Long id) {
        Optional<Dispatcher> dispatcherToBeDeleted = dispatcherRepository.findById(id);
        if(dispatcherToBeDeleted.isPresent()){
            dispatcherRepository.delete(dispatcherToBeDeleted.get());
            log.atInfo().setMessage("Deleted dispatcher with id {}").addArgument(dispatcherToBeDeleted.get().getDispatcherId()).log();
            return true;
        }
        throw new IdNotFoundException(HttpStatus.NOT_FOUND, "Dispatcher with given ID not found!", "Dispatcher with ID "+ id +" not found");
    }
}
