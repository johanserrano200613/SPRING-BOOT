package com.campus.CampusTechHub.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.campus.CampusTechHub.dto.EnrollmentResponse;
import com.campus.CampusTechHub.dto.UserResponse;
import com.campus.CampusTechHub.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@Tag(name = "Inscripciones")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/workshops/{workshopId}/enroll")
    @Operation(summary = "Inscribirse", description = "Reserva un cupo para el usuario autenticado. Requiere USER.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Recurso creado"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente"),
            @ApiResponse(responseCode = "404", description = "Recurso no encontrado"),
            @ApiResponse(responseCode = "409", description = "Conflicto de negocio")
    })
    public ResponseEntity<EnrollmentResponse> enroll(
            @PathVariable Long workshopId,
            Principal principal
    ) {
        EnrollmentResponse response = enrollmentService.enroll(
                workshopId,
                principal.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/workshops/{workshopId}/enroll")
    @Operation(summary = "Cancelar inscripción", description = "Libera el cupo del usuario autenticado. Requiere USER.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Inscripción cancelada"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente"),
            @ApiResponse(responseCode = "404", description = "Recurso no encontrado"),
            @ApiResponse(responseCode = "409", description = "Conflicto de negocio")
    })
    public ResponseEntity<Void> cancel(
            @PathVariable Long workshopId,
            Principal principal
    ) {
        enrollmentService.cancel(workshopId, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/enrollments/my")
    @Operation(summary = "Consultar mis inscripciones", description = "Devuelve las inscripciones de la cuenta autenticada. Requiere USER.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operación completada"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente")
    })
    public ResponseEntity<List<EnrollmentResponse>> findMyEnrollments(
            Principal principal
    ) {
        return ResponseEntity.ok(
                enrollmentService.findMyEnrollments(principal.getName())
        );
    }
    @GetMapping("/workshops/{workshopId}/ratings")
    @Operation(summary = "Consultar asistentes", description = "Devuelve las personas inscritas en el taller. Requiere USER.")
    @ApiResponses({

            @ApiResponse(responseCode = "404", description = "Taller finalizado")
            @ApiResponse(responseCode = "409", description = "Confligt")
    })
    @GetMapping("/workshops/{workshopId}/enrollments")
    @Operation(summary = "Consultar asistentes", description = "Devuelve las personas inscritas en el taller. Requiere ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operación completada"),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida"),
            @ApiResponse(responseCode = "403", description = "Permiso insuficiente"),
            @ApiResponse(responseCode = "404", description = "Recurso no encontrado")
    })
    public ResponseEntity<List<UserResponse>> findAttendees(
            @PathVariable Long workshopId
    ) {
        return ResponseEntity.ok(
                enrollmentService.findAttendees(workshopId)
        );
    }
}

