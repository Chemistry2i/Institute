package com.server.TIMS.learning.api;

import com.server.TIMS.learning.application.LtiInboundLaunchService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/learning/lti")
public class LtiInboundController {
    private final LtiInboundLaunchService service;

    public LtiInboundController(LtiInboundLaunchService service) { this.service = service; }

    @PostMapping(value = "/launch", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public Map<String, Object> launch(@RequestParam("id_token") String idToken,
                                      @RequestParam(value = "state", required = false) String state) {
        return service.verifyLaunch(idToken, state);
    }
}
