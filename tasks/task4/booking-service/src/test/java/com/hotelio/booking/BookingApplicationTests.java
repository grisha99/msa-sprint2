package com.hotelio.booking;

import com.hotelio.booking.controller.HealthAndFeatureController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class BookingApplicationTests {
    
    @Test
    void testPingDefault() {
        HealthAndFeatureController controller = new HealthAndFeatureController(false);
        Assertions.assertEquals("pong", controller.ping());
    }
    
    void testPingWithFeautureX() {
        HealthAndFeatureController controller = new HealthAndFeatureController(true);
        Assertions.assertEquals("pong (Feature X enabled)", controller.ping());
    }
}
