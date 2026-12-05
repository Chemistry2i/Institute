package com.server.TIMS.student.api;

import com.server.TIMS.student.application.StudentDigitalIdCardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.CacheControl;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/students/me/id-card")
public class StudentDigitalIdCardController {
    private final StudentDigitalIdCardService cards;

    public StudentDigitalIdCardController(StudentDigitalIdCardService cards) {
        this.cards = cards;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('student:self:read')")
    public ResponseEntity<StudentDigitalIdCardDtos.Response> current() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(cards.currentCard());
    }

    @GetMapping("/print")
    @PreAuthorize("hasAuthority('student:self:read')")
    public ResponseEntity<byte[]> printable() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=student-id-card.pdf")
            .body(cards.currentCardPdf());
    }

    @PostMapping("/lost-replacement")
    @PreAuthorize("hasAuthority('student:self:read')")
    public StudentDigitalIdCardDtos.Response reportLostAndReplace() {
        return cards.reportLostAndReplace();
    }
}
