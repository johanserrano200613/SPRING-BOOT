package com.campus.CampusTechHub.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.campus.CampusTechHub.dto.WorkShopRequest;
import com.campus.CampusTechHub.dto.WorkShopResponse;
import com.campus.CampusTechHub.dto.WorkShopStatusRequest;
import com.campus.CampusTechHub.entity.WorkShopStatus;
import com.campus.CampusTechHub.service.WorkShopService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Talleres")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/workshops")
public class WorkShopController {

    private final WorkShopService workShopService;

    public WorkShopController(WorkShopService workShopService) {
        this.workShopService = workShopService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un taller", description = "Devuelve sus datos y los cupos disponibles.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operación completada"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente"),
            @ApiResponse(responseCode = "404", description = "Recurso no encontrado")
    })
    public ResponseEntity<WorkShopResponse> getById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(workShopService.getById(id));
    }
    @GetMapping
    @Operation(summary = "Listar talleres", description = "Admite filtros opcionales por estado y categoría.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operación completada"),
            @ApiResponse(responseCode = "400", description = "Petición inválida"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente")
    })
    public ResponseEntity<List<WorkShopResponse>> findAll(
            @RequestParam(required = false) WorkShopStatus status,
            @RequestParam(required = false) String category
    ) {
        return ResponseEntity.ok(workShopService.findAll(status, category));
    }

    @PostMapping
    @Operation(summary = "Crear un taller", description = "Publica un taller programado y devuelve su ubicación. Requiere ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Recurso creado"),
            @ApiResponse(responseCode = "400", description = "Petición inválida"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente")
    })
    public ResponseEntity<WorkShopResponse> create(
            @Valid @RequestBody WorkShopRequest request
    ) {
        WorkShopResponse response = workShopService.create(request);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un taller", description = "Actualiza los datos del taller. Requiere ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operación completada"),
            @ApiResponse(responseCode = "400", description = "Petición inválida"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente"),
            @ApiResponse(responseCode = "404", description = "Recurso no encontrado"),
            @ApiResponse(responseCode = "409", description = "Conflicto de negocio")
    })
    public ResponseEntity<WorkShopResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody WorkShopRequest request
    ) {
        return ResponseEntity.ok(workShopService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cambiar estado", description = "Modifica el estado operativo. Requiere ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operación completada"),
            @ApiResponse(responseCode = "400", description = "Petición inválida"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente"),
            @ApiResponse(responseCode = "404", description = "Recurso no encontrado"),
            @ApiResponse(responseCode = "409", description = "El taller ya está cancelado o finalizado")
    })

    public ResponseEntity<WorkShopResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody WorkShopStatusRequest request
    ) {
        return ResponseEntity.ok(
                workShopService.updateStatus(id, request.status())
        );
    }
}
