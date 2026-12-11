package com.example.booking.dattourtuychinh;

import com.example.booking.dattourtuychinh.dto.DatTourTuyChinhRequest;
import com.example.booking.dattourtuychinh.dto.DatTourTuyChinhResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dat-tour-tuy-chinh")
public class YeuCauDatTourTuyChinhController {

    private final YeuCauDatTourTuyChinhService service;

    public YeuCauDatTourTuyChinhController(YeuCauDatTourTuyChinhService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<DatTourTuyChinhResponse> guiYeuCau(@RequestBody DatTourTuyChinhRequest req) {
        var res = service.guiYeuCau(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }
}
