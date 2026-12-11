package com.example.booking.tygia;

import com.example.booking.tygia.dto.TyGiaResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ty-gia")
public class TyGiaController {

    private final TyGiaService tyGiaService;

    public TyGiaController(TyGiaService tyGiaService) {
        this.tyGiaService = tyGiaService;
    }

    @GetMapping
    public TyGiaResponse layTyGia() {
        return new TyGiaResponse(
                tyGiaService.layTyGia(),
                tyGiaService.layThoiDiemCapNhat(),
                tyGiaService.dangDungMacDinh()
        );
    }
}
