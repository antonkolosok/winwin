package com.winwin.dataapi.service;

import java.util.Locale;

import org.springframework.stereotype.Service;

@Service
public class TransformService {
    public String uppercase(String text) {
        return text.toUpperCase(Locale.ROOT);
    }
}
