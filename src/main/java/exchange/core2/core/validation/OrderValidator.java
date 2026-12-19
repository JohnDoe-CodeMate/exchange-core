package exchange.core2.core.validation;

public final class OrderValidator {

    private OrderValidator() {
    }

    public static void validate(long price, long quantity) {
        if (price <= 0) {
            throw new IllegalArgumentException("Order price must be positive");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Order quantity must be positive");
        }
    }
}
