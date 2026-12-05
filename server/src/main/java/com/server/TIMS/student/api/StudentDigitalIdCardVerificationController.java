package com.server.TIMS.student.api;

import com.server.TIMS.student.application.StudentDigitalIdCardService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/students/id-cards")
public class StudentDigitalIdCardVerificationController {
    private final StudentDigitalIdCardService cards;

    public StudentDigitalIdCardVerificationController(StudentDigitalIdCardService cards) {
        this.cards = cards;
    }

    @GetMapping("/verify/{verificationCode}")
    public ResponseEntity<StudentDigitalIdCardDtos.VerificationResponse> verify(
        @PathVariable String verificationCode) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(cards.verify(verificationCode));
    }
}
