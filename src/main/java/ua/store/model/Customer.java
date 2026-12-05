package ua.store.model;

import ua.store.util.StoreUtils;

public record Customer(String email, String name, String phone) {

    public Customer {
        email = StoreUtils.normalizeEmail(email);
        name = StoreUtils.requireNotBlank(name, "Customer name");
        phone = StoreUtils.requireNotBlank(phone, "Customer phone");
    }
}
