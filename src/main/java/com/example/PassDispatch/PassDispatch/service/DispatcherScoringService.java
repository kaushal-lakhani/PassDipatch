package com.example.PassDispatch.PassDispatch.service;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;

import java.util.List;

public interface DispatcherScoringService {
    Dispatcher selectBestDispatcher(List<Dispatcher> candidates);
}
