package com.example.PassDispatch.PassDispatch.controller;

import com.example.PassDispatch.PassDispatch.dto.ResourceUpdateDTO;
import com.example.PassDispatch.PassDispatch.dto.dispachter.request.CreateDispatcherDTO;
import com.example.PassDispatch.PassDispatch.dto.dispachter.response.GetDispatcherDTO;
import com.example.PassDispatch.PassDispatch.service.DispatcherService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/dispatcher")
@Slf4j
public class DispatcherController {
    private final DispatcherService dispatcherService;

    public DispatcherController(DispatcherService dispatcherService) {
        this.dispatcherService = dispatcherService;
    }

    @GetMapping
    public ResponseEntity<?> getAllDispatcher(@RequestParam(defaultValue = "0") int pageNo, @RequestParam(defaultValue = "5") int pageSize){
        log.atInfo().setMessage("Request received at getAllDispatcher").log();
        return ResponseEntity.status(HttpStatus.OK).body(dispatcherService.getAllDispatcher(pageNo, pageSize));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResourceUpdateDTO> getDispatcher(@PathVariable Long id){
        log.atInfo().setMessage("Request received to get one Dispatcher with ID {}").addArgument(id).log();
        GetDispatcherDTO getDispatcherDTO = dispatcherService.getDispatcher(id);
        return ResponseEntity.status(HttpStatus.OK).body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Dispatcher Found", getDispatcherDTO));
    }

    @PostMapping
    public ResponseEntity<ResourceUpdateDTO> createDispatcher(@Valid @RequestBody CreateDispatcherDTO createDispatcherDTO){
        log.atInfo().setMessage("Request received at createDispatcher").log();
        GetDispatcherDTO getDispatcherDTO = dispatcherService.createDispatcher(createDispatcherDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ResourceUpdateDTO(HttpStatus.CREATED.value(), "New Dispatcher Created", getDispatcherDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResourceUpdateDTO> deleteDispatcher(@PathVariable Long id){
        dispatcherService.deleteDispatcher(id);
        log.atInfo().setMessage("Request received at deleteDispatcher").log();
        return ResponseEntity.status(HttpStatus.GONE).body(new ResourceUpdateDTO(HttpStatus.GONE.value(),"Dispatcher Deleted.",new Object()));
    }
}
