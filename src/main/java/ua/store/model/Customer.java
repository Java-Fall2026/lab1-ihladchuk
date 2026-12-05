package ua.store.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record Customer(
        @NotBlank(message = "Email клієнта не може бути порожнім")
        @Email(message = "Некоректний формат email клієнта")
        String email,

        @NotBlank(message = "Ім'я клієнта не може бути порожнім")
        @Size(min = 2, max = 100, message = "Ім'я клієнта повинно містити від 2 до 100 символів")
        String name,

        @NotBlank(message = "Телефон клієнта не може бути порожнім")
        @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Телефон повинен містити від 10 до 15 цифр")
        String phone) {

    public Customer {
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        name = name == null ? null : name.trim();
        phone = phone == null ? null : phone.trim();
    }
}
