package com.campus.CampusTechHub.dto;


import com.campus.CampusTechHub.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserRequest(

        @NotBlank(message = "El nombre debe ser obligatorio")
        @Size(max = 100, message = "el nombre no bede de tener mas de 100 caracteres")
        String name,

        @NotBlank(message = "El email debe ser obligatorio")
        @Size(max = 100, message = "El email no debe tener mas de 100 caracteres")
        @Email(message = "El correo no tiene formato valido")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
        String password,

        @NotNull(message = "El rol es obligatorio")
        Role role
) {

    public UserRequest {
        email = email == null ? null : email.strip();
    }

}
