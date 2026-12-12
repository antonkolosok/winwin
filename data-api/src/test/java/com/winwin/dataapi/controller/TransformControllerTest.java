package com.winwin.dataapi.controller;

import com.winwin.dataapi.dto.TransformRequest;
import com.winwin.dataapi.service.TransformService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TransformControllerTest {
    @Test
    void exposesTheServiceResultForTheExactInput() {
        var service = mock(TransformService.class);
        var controller = new TransformController(service);
        var request = new TransformRequest();
        request.setText("  Straße  ");
        when(service.uppercase("  Straße  ")).thenReturn("service result");

        assertThat(controller.transform(request).getResult()).isEqualTo("service result");
    }
}
