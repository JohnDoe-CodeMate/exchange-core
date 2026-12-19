package exchange.core2.core.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderValidatorTest {

    @Test
    void acceptsPositivePriceAndQuantity() {
        assertDoesNotThrow(() -> OrderValidator.validate(100, 10));
    }

    @Test
    void rejectsZeroOrNegativePrice() {
        assertThrows(IllegalArgumentException.class, () -> OrderValidator.validate(0, 10));
        assertThrows(IllegalArgumentException.class, () -> OrderValidator.validate(-1, 10));
    }

    @Test
    void rejectsZeroOrNegativeQuantity() {
        assertThrows(IllegalArgumentException.class, () -> OrderValidator.validate(100, 0));
        assertThrows(IllegalArgumentException.class, () -> OrderValidator.validate(100, -1));
    }
}
