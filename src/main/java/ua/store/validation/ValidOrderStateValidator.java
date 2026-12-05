package ua.store.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.store.model.Order;
import ua.store.model.OrderStatus;

public class ValidOrderStateValidator implements ConstraintValidator<ValidOrderState, Order> {

    @Override
    public boolean isValid(Order order, ConstraintValidatorContext context) {
        if (order == null || order.getStatus() == null) {
            return true;
        }
        OrderStatus status = order.getStatus();
        if (status == OrderStatus.PAID || status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED) {
            return order.getTotalAmount() > 0;
        }
        return true;
    }
}
